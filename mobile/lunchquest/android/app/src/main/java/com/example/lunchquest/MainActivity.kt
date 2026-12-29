package com.example.lunchquest

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.ViewTreeObserver
import android.view.Window
import android.view.animation.PathInterpolator
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.Image
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlinx.coroutines.suspendCancellableCoroutine

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "Lunchquest"

        /** Guards the one-per-process BEAM start; see onCreate. */
        private val beamStarted = AtomicBoolean(false)

        // Process-wide, not per instance: an activity recreated by the system
        // (config change, or destroyed while in the background) has to know
        // what the previous instance already reported.
        /** onStop reported did_enter_background; the next onStart is a return. */
        private var backgrounded = false

        /** onPause was a configuration change; the new instance's onResume is silent. */
        private var recreating = false

        /** Between onResume and onPause. NotificationReceiver reports an arrival
         *  to the BEAM only then, as iOS does for one arriving in the foreground. */
        @Volatile var foreground = false

        init { System.loadLibrary("lunchquest") }
    }

    external fun nativeSetActivity(activity: Activity)
    external fun nativeStartBeam()
    external fun nativeNotifyOrientation(orient: String)
    external fun nativeNotifyConnectivity(
        online: Boolean,
        transport: String,
        expensive: Boolean,
        validated: Boolean,
    )
    external fun nativeNotifyAppLifecycle(event: String)

    // ── App lifecycle → Mob.Device :app ───────────────────────────────────
    // The iOS UIApplication notifications, from this activity's callbacks.
    // A configuration change (rotation, when not handled via configChanges)
    // pauses, stops and recreates the activity without the app leaving the
    // screen, so it reports nothing.
    private fun notifyAppLifecycle(event: String) {
        try {
            nativeNotifyAppLifecycle(event)
        } catch (_: Throwable) {
        }
    }

    // The fold and the hinge angle (MOB-635); see MobFold.kt. Made in onCreate:
    // its sensor lookup needs the activity's context.
    private var mobFold: MobFold? = null

    override fun onStart() {
        super.onStart()
        mobFold?.onStart()
        if (backgrounded) {
            backgrounded = false
            notifyAppLifecycle("will_enter_foreground")
        }
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        if (recreating) recreating = false else notifyAppLifecycle("did_become_active")
    }

    override fun onPause() {
        foreground = false
        if (isChangingConfigurations) recreating = true else notifyAppLifecycle("will_resign_active")
        super.onPause()
    }

    override fun onStop() {
        mobFold?.onStop()
        if (!isChangingConfigurations) {
            backgrounded = true
            notifyAppLifecycle("did_enter_background")
        }
        super.onStop()
    }

    // ── Network connectivity ──────────────────────────────────────────────
    // A ConnectivityManager.NetworkCallback drives Mob.Device.network_state/0
    // and the :network subscription. registerDefaultNetworkCallback fires an
    // initial onCapabilitiesChanged, so the BEAM-side cache is seeded at start.
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun registerNetworkCallback() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                pushConnectivity(caps)
            }

            override fun onLost(network: Network) {
                // Don't blindly report offline: on a wifi->cellular handoff the
                // lost default's onLost can arrive after the new default has
                // settled, which would leave us stuck offline. Re-check the
                // current active network before concluding there's no path.
                val active = connectivityManager?.activeNetwork
                val caps = active?.let { connectivityManager?.getNetworkCapabilities(it) }
                pushConnectivity(caps)
            }
        }
        networkCallback = callback
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (_: Throwable) {
        }
    }

    private fun pushConnectivity(caps: NetworkCapabilities?) {
        if (caps == null) {
            notifyConnectivitySafe(false, "none", false, false)
            return
        }
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "wired"
            else -> "other"
        }
        val expensive = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        // Android actively probes for real internet reachability — false on a
        // captive portal / before validation. iOS has no equivalent (:unavailable).
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        notifyConnectivitySafe(true, transport, expensive, validated)
    }

    private fun notifyConnectivitySafe(
        online: Boolean,
        transport: String,
        expensive: Boolean,
        validated: Boolean,
    ) {
        try {
            nativeNotifyConnectivity(online, transport, expensive, validated)
        } catch (_: Throwable) {
        }
    }

    // ── File picker launcher ──────────────────────────────────────────────
    private val filePickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            MobBridge.handleFilesResult(uris)
        }

    fun launchFilePicker() {
        filePickerLauncher.launch(arrayOf("*/*"))
    }

    // ── Permission result ─────────────────────────────────────────────────
    // Forwarded as-is: MobBridge's permission queue matches the request code
    // to the request in flight and ignores any other code.
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        MobBridge.onPermissionResult(requestCode, permissions, grantResults)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge-to-edge: lets the content draw behind the (transparent) status
        // and navigation bars instead of being letterboxed by opaque system
        // bars. Must be called BEFORE super.onCreate() per AndroidX docs.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Android 12+ splash: it shows the same icon on the same background as
        // the boot screen under it (values-v31/styles.xml), so it goes at once.
        // Its default exit fades it out over the app, which dims the icon for
        // a moment.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }

        MobBridge.init(this)

        registerNetworkCallback()

        mobFold = MobFold(this).also { it.start() }

        // Register activated plugins' Kotlin bridge classes (generated by
        // mob_dev at build time). Each register() caches its own jclass +
        // method IDs natively so the plugin's NIF can call into it; the
        // Activity is then handed to any bridge implementing
        // io.mob.plugin.MobActivityAware. Must run before the BEAM starts.
        io.mob.plugin.MobPluginBootstrap.registerAll(this)

        // A release (non-debuggable) build runs with MOB_RELEASE=1: Mob.Dist
        // starts no EPMD or distribution listener, and the test harness isn't
        // bound. mob's launcher sets this too (MOB-510); setting it here as well
        // keeps a release build off the network even when deps/mob predates that.
        // Written once: on a re-create the BEAM may be reading the environment.
        if ((applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0 &&
            android.system.Os.getenv("MOB_RELEASE") != "1"
        ) {
            android.system.Os.setenv("MOB_RELEASE", "1", true)
        }

        // Forward launcher-supplied env vars into the BEAM process. Set BEFORE
        // nativeStartBeam below so the BEAM (and Mob.Dist in particular) sees
        // them when it reads getenv()/System.get_env/1.
        //
        //   mob_node_suffix — appended to the configured node name
        //                     (`<app>_android` → `<app>_android_<suffix>`).
        //                     Lets multiple Android phones running the same
        //                     app coexist in Mac's shared EPMD.
        //   mob_dist_port   — Erlang dist listen port (default 9100).
        intent?.extras?.getString("mob_node_suffix")?.takeIf { it.isNotEmpty() }?.let { suffix ->
            android.system.Os.setenv("MOB_NODE_SUFFIX", suffix, true)
            Log.i(TAG, "onCreate: MOB_NODE_SUFFIX=$suffix")
        }

        intent?.extras?.getInt("mob_dist_port", -1)?.takeIf { it > 0 }?.let { port ->
            android.system.Os.setenv("MOB_DIST_PORT", port.toString(), true)
            Log.i(TAG, "onCreate: MOB_DIST_PORT=$port")
        }

        // A notification tap or deep link that launched this activity. Not when
        // it is re-created from saved state or relaunched from Recents: both
        // replay the original intent, which would deliver the same tap or link
        // again now that mob delivers to a running BEAM instead of holding it
        // for the next boot.
        if (savedInstanceState == null &&
            (intent.flags and android.content.Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0
        ) {
            deliverNotificationTap(intent)
            deliverLink(intent)
        }

        // The BEAM outlives the Activity, and so do MobBridge's registries of
        // LazyListState / ScrollState / element frames — but those holders belong
        // to the composition that created them. A relaunched Activity composing
        // against a disposed one's state corrupts the SlotTable's gap accounting,
        // and the crash surfaces later, in the NEXT dispose, as an
        // ArrayIndexOutOfBoundsException out of SlotWriter.close with a negative
        // source position — nowhere near the reuse that caused it.
        //
        // Clearing on create rather than destroy is deliberate: a process that
        // dies mid-dispose never reaches its own onDestroy, and the next Activity
        // would inherit the wreckage anyway.
        MobBridge.releaseCompositionState()

        setContent {
            val state by MobBridge.rootState
            val themeColors by MobBridge.themeColors
            // Until the first theme arrives, the window background follows the
            // system's light/dark setting like the boot screen over it
            // (styles.xml); from then on it is the theme's background, so the
            // frame or two of bare window on resume matches the app instead of
            // flashing (common_fixes.md, "screen wipe").
            val windowBackground = themeColors?.let { (it["background"] ?: 0xFF1C1B1F).toInt() }
            LaunchedEffect(windowBackground) {
                windowBackground?.let { window.setBackgroundDrawable(ColorDrawable(it)) }
            }

            // The bars' icons follow the shown screen's `system_bars`
            // (MOB-604), which Mob.Renderer resolves on every frame: light
            // content over a dark screen, dark over a light one, whatever the
            // phone's own light/dark setting. Null until a frame carries it
            // (an older renderer), which leaves onCreate's enableEdgeToEdge().
            val systemBars = state.node?.props?.get("system_bars") as? String
            LaunchedEffect(systemBars) {
                systemBars?.let { applySystemBars(it == "light_content") }
            }

            BackHandler(enabled = state.node != null) { MobBridge.nativeHandleBack() }

            // Every widget below can see which BEAM render it is looking at,
            // which is how a field tells "Elixir changed my value" apart from
            // "I recomposed because the user typed". See RootState.epoch.
            CompositionLocalProvider(LocalRenderEpoch provides state.epoch) {
                MobTheme(themeColors) {
                    MobNavHost(state)
                }
            }
        }

        // If the project ships embedded Python (mix mob.enable pythonx), the
        // APK contains assets/python/{stdlib,lib-dynload}/. Extract those to
        // filesDir on first launch and tell the BEAM where they landed via
        // env vars consumed by <App>.PythonPaths. Idempotent — re-launches
        // skip extraction once the marker file is present.
        extractPythonAssetsIfNeeded()

        nativeSetActivity(this)

        // The BEAM can only be started ONCE per process: a second erl_start in
        // the same address space aborts with "Failed to initialize thread
        // library: Invalid argument (22)" and takes the process with it
        // (SIGABRT on beam-main).
        //
        // onCreate can run more than once. `configChanges` covers rotation, but
        // not a restart after the process is killed, not "Don't keep
        // activities", and not an instrumented test — which is where this was
        // found: relaunching MainActivity per test killed the app on the second
        // one. The BEAM outlives the Activity by design, so re-attaching to the
        // running one (nativeSetActivity above) is the correct behaviour, not
        // merely the safe one.
        if (beamStarted.compareAndSet(false, true)) {
            Log.i(TAG, "onCreate — handing off to BEAM")
            Thread({ nativeStartBeam() }, "beam-main").start()
        } else {
            Log.i(TAG, "onCreate — BEAM already running, re-attaching")
        }
    }

    private fun extractPythonAssetsIfNeeded() {
        val pythonRoot = File(filesDir, "python")
        val marker = File(pythonRoot, ".extracted")

        // libpython3.13.so is auto-extracted by the APK installer to the
        // app's nativeLibraryDir — point Pythonx.init/4 at it.
        val libPython = File(applicationInfo.nativeLibraryDir, "libpython3.13.so")

        if (libPython.exists()) {
            android.system.Os.setenv("MOB_PYTHON_DL", libPython.absolutePath, true)
        }

        // Skip extraction if no assets ship Python (project doesn't use Pythonx)
        // or if extraction has already happened.
        val assetList = try { assets.list("python") ?: emptyArray() } catch (_: Throwable) { emptyArray() }
        if (assetList.isEmpty() || marker.exists()) {
            if (pythonRoot.exists()) {
                android.system.Os.setenv("MOB_PYTHON_HOME", pythonRoot.absolutePath, true)
            }
            return
        }

        Log.i(TAG, "extractPythonAssets: extracting assets/python → ${pythonRoot.absolutePath}")
        copyAssetTree("python", pythonRoot)
        flattenLibDynload(pythonRoot)
        marker.createNewFile()
        android.system.Os.setenv("MOB_PYTHON_HOME", pythonRoot.absolutePath, true)
        Log.i(TAG, "extractPythonAssets: done")
    }

    // Chaquopy ships lib-dynload/<abi>/*.so per architecture; CPython expects
    // them flat in lib-dynload/. Move the device's primary-abi `.so` files
    // up one level and discard the rest.
    private fun flattenLibDynload(pythonRoot: File) {
        val libDynload = File(pythonRoot, "lib/python3.13/lib-dynload")
        if (!libDynload.isDirectory) return

        val deviceAbi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: return
        val abiDir = File(libDynload, deviceAbi)
        if (!abiDir.isDirectory) return

        abiDir.listFiles()?.forEach { src ->
            val dst = File(libDynload, src.name)
            if (!dst.exists()) src.renameTo(dst)
        }
        // Drop the other-abi dirs to free space.
        libDynload.listFiles { f -> f.isDirectory }?.forEach { it.deleteRecursively() }
    }

    private fun copyAssetTree(srcPath: String, destDir: File) {
        val children = assets.list(srcPath) ?: emptyArray()

        if (children.isEmpty()) {
            // Leaf: copy the file
            destDir.parentFile?.mkdirs()
            assets.open(srcPath).use { input ->
                destDir.outputStream().use { output -> input.copyTo(output) }
            }
            return
        }

        destDir.mkdirs()
        for (child in children) {
            copyAssetTree("$srcPath/$child", File(destDir, child))
        }
    }

    // A notification tapped, or a link opened, while this (singleTop, or
    // singleTask for deep links) activity already exists.
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deliverNotificationTap(intent)
        deliverLink(intent)
    }

    // Hands NotificationReceiver's tap payload to mob, which delivers it as
    // {:notification, %{presentation: :tap}} to the process registered through
    // mob_notify, else to the screen showing. Before the BEAM is up (a cold
    // launch) mob keeps it until the root screen has mounted.
    private fun deliverNotificationTap(intent: android.content.Intent?) {
        intent?.extras?.getString("mob_notification_json")?.let { json ->
            MobBridge.nativeDeliverNotification(io.mob.plugin.MobNotifyHub.notifyPid, json)
        }
    }

    // Transparent bars either way: the screen paints what is behind them (its
    // root Column or Row background, else the theme's). darkScrim is only for
    // devices that can't draw dark icons (status bar below API 23, navigation
    // bar below 26), where it keeps light icons readable on a light screen.
    private fun applySystemBars(lightContent: Boolean) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style =
            if (lightContent) SystemBarStyle.dark(transparent)
            else SystemBarStyle.light(transparent, android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b))
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    // Hands a deep link (a VIEW intent for one of mob.exs's url_schemes) to mob,
    // which delivers it as {:link, %{url: url, source: ...}} once: on a cold
    // launch it holds the URL until the root screen has mounted. content: and
    // file: URIs are documents shared into the app, Mob.Files'
    // take_opened_document territory, not links. Any app can send a VIEW
    // intent, so the URL is untrusted input for whatever handles {:link, ...}.
    private fun deliverLink(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        // Schemes are case-insensitive, and an intent addressed straight to this
        // exported activity skips the intent-filter's matching.
        val scheme = uri.scheme
        if ("content".equals(scheme, ignoreCase = true) ||
            "file".equals(scheme, ignoreCase = true)
        ) {
            return
        }
        MobBridge.nativeDeliverLink(uri.toString())
    }

    // Manifest declares `android:configChanges` including `uiMode`, so a
    // dark/light toggle delivers here instead of recreating the activity.
    // Forward to MobBridge so Mob.Device :appearance subscribers can react
    // (e.g. re-resolve Mob.Theme.Adaptive without an app restart).
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val nightMode = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val scheme = if (nightMode == Configuration.UI_MODE_NIGHT_YES) "dark" else "light"
        MobBridge.notifyColorSchemeChanged(scheme)

        mobFold?.onConfigurationChanged()

        // Forward the new orientation to the BEAM so Mob.Device.orientation/0 and
        // the :display subscription reflect a rotation (mob_send_orientation_changed).
        // Activity.getDisplay() is API 30; minSdk is 28.
        val rotation = if (android.os.Build.VERSION.SDK_INT >= 30) {
            display?.rotation
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.rotation
        }
        val orient = when (rotation) {
            android.view.Surface.ROTATION_90 -> "landscape_left"
            android.view.Surface.ROTATION_270 -> "landscape_right"
            android.view.Surface.ROTATION_180 -> "portrait_upside_down"
            else -> "portrait"
        }
        // The report also carries the size class, which makes every live screen
        // re-read its safe_area (mob_new #155). API 30+ reads the window metrics,
        // already in the new shape here. Before that MobBridge.systemSafeInsets
        // reads rootWindowInsets, which still hold the old orientation's insets
        // until the next traversal dispatches the new ones: reported now, the
        // visible screen kept the previous orientation's cutout. So below API 30
        // the report waits for that traversal's layout.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            notifyOrientation(orient)
            return
        }
        val decor = window.decorView
        decor.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                decor.viewTreeObserver.removeOnGlobalLayoutListener(this)
                notifyOrientation(orient)
            }
        })
        decor.requestLayout()
    }

    private fun notifyOrientation(orient: String) {
        try {
            nativeNotifyOrientation(orient)
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        // Only when the user or the app is closing it: a system-initiated
        // destroy (config change, reclaiming a backgrounded activity) isn't
        // the app terminating.
        if (isFinishing) notifyAppLifecycle("will_terminate")
        super.onDestroy()
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            try {
                cm.unregisterNetworkCallback(cb)
            } catch (_: Throwable) {
            }
        }
    }
}

// Material 3 chrome (NavigationBar, Button, …) pulls its colours from
// `MaterialTheme.colorScheme`. We want those to match the BEAM-side
// `Mob.Theme` so the system widgets don't clash with mob's own primitives.
// `themeColors` updates via `:mob_nif.set_theme/1` whenever
// `Mob.Theme.set(...)` runs.
//
// There's a brief window at launch — Compose evaluates setContent before the
// BEAM finishes `mount/3` and pushes the first theme — so the null branch
// falls back to Material's stock dark scheme, which usually reads as a fine
// placeholder until the real palette arrives.
//
// MaterialTheme does not set `LocalContentColor`; only a Surface does, and the
// root is a plain Box painted with `background`. Left alone it stays Compose's
// default black, which is what a `Text` or `Icon` with no colour of its own
// draws in: invisible on a dark theme (MOB-120). The content colour is the
// theme's `on_surface`, the token mob's renderer gives styled text, and the
// counterpart of iOS's adaptive `Color.primary` fallback.
@Composable
internal fun MobTheme(themeColors: Map<String, Long>?, content: @Composable () -> Unit) {
    val colorScheme = themeColors?.let { tc ->
        darkColorScheme(
            primary          = colorFromMap(tc, "primary",          0xFF6750A4),
            onPrimary        = colorFromMap(tc, "on_primary",       0xFFFFFFFF),
            secondary        = colorFromMap(tc, "secondary",        0xFF625B71),
            onSecondary      = colorFromMap(tc, "on_secondary",     0xFFFFFFFF),
            background       = colorFromMap(tc, "background",       0xFF1C1B1F),
            onBackground     = colorFromMap(tc, "on_background",    0xFFE6E1E5),
            surface          = colorFromMap(tc, "surface",          0xFF1C1B1F),
            onSurface        = colorFromMap(tc, "on_surface",       0xFFE6E1E5),
            // Mob's `surface_raised` / `muted` map onto Material 3's
            // surfaceVariant / onSurfaceVariant — same role.
            surfaceVariant   = colorFromMap(tc, "surface_raised",   0xFF49454F),
            onSurfaceVariant = colorFromMap(tc, "muted",            0xFFCAC4D0),
            outline          = colorFromMap(tc, "border",           0xFF938F99),
            error            = colorFromMap(tc, "error",            0xFFF2B8B5),
            onError          = colorFromMap(tc, "on_error",         0xFFFFFFFF),
        )
    } ?: darkColorScheme()

    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
    }
}

// Pulls an ARGB long out of the BEAM-pushed theme map, falling back to a
// Material 3 stock dark value when the key isn't present (e.g. a custom theme
// that doesn't define every Material 3 slot).
private fun colorFromMap(map: Map<String, Long>, key: String, fallback: Long): Color =
    Color(map[key] ?: fallback)

// ── Identity-preserving screen presentation (MOB-146) ──────────────────────
//
// Navigation used to render through `AnimatedContent(contentKey = { navKey })`.
// AnimatedContent wraps each content in `key(contentKey)`, so a changing key
// disposes the outgoing composition and builds the incoming one from nothing —
// structurally the same thing `.id(currentNavVersion)` did on iOS before
// MOB-129. Measured on a 1600-node screen, physical moto g power: a push cost
// 818ms against a 221ms steady-state re-render.
//
// So navigation no longer changes identity. One mount point sits at a fixed
// structural position — that position IS its identity, and no key is used — and
// a navigation simply replaces the tree inside it. Compose then diffs the new
// tree against the one already mounted, which is what a re-render of the same
// screen has always done; the difference between a "navigation" and a
// "re-render" stops being a difference in kind and becomes a difference in how
// many nodes changed.
//
// A navigation animates two things: the live incoming tree, and a PICTURE of
// the outgoing screen. When a navigation lands, the screen still on display is
// copied out of the window (PixelCopy) before the incoming tree is composed;
// that copy then animates out while the incoming tree animates in, so the
// outgoing screen stays visible for the whole transition, as every platform
// convention has it. The cost is one window copy per navigation. No second
// tree is mounted or recomposed, which is what made two slots too expensive
// (below). A picture is what the platform itself animates for Activity
// transitions: the window's surface, not its views.
//
// The motion is a slide over, see NavMotion.
//
// **Why one mount point and not two.** iOS uses two slots and keeps the
// outgoing tree parked, which buys depth-1 retention: popping back diffs
// against the screen still sitting in the other slot. That does not transfer.
// Measured here, a parked Compose subtree recomposes on every render of the
// active screen — 6 recompositions of the parked node across 6 re-renders —
// which took a steady-state re-render from 151ms to 273ms. Re-renders are far
// more frequent than navigations, so retention cost more than it saved. One
// slot keeps the whole win of identity preservation and none of that. See
// mob's decisions/2026-09-04-two-slot-screen-presentation.md for the iOS
// original.
@Composable
private fun MobNavHost(state: RootState) {
    val window = (LocalContext.current as? Activity)?.window
    var hostBounds by remember { mutableStateOf<Rect?>(null) }
    val slot = remember { MobScreenSlot() }
    // Plain state, not an Animatable: Animatable.snapTo takes a mutex and can
    // suspend while an interrupted transition is cancelled, which would let a
    // frame through between the snap and the swap below.
    var progress by remember { mutableFloatStateOf(0f) }
    var outgoing by remember { mutableStateOf<OutgoingScreen?>(null) }

    // The navigation the composed tree belongs to. It trails state.navKey
    // while the outgoing screen is being copied: until the copy is taken, the
    // tree on screen must stay exactly as it is, so the composition keeps the
    // last committed ShownScreen — the same instance, which NavScreen skips.
    var shownNavKey by remember { mutableIntStateOf(state.navKey) }
    val committed = remember { ShownRef() }
    val held = committed.value
    val copying = state.navKey != shownNavKey && held?.node != null
    val shown = if (copying) held!! else remember(state) { ShownScreen(state.node, state.navKey, state.epoch) }
    SideEffect { committed.value = shown }

    // Keyed on navKey, NOT on `state`.
    //
    // `LaunchedEffect` cancels its coroutine when the key changes, and `state`
    // is a new RootState on every render. Keying on it meant any re-render
    // arriving during a transition — a timer, an async mount, a subscription —
    // cancelled the animation and left it frozen wherever it had reached; the
    // app rendered BLANK while the BEAM went on reporting the correct screen.
    // Reproduced on device by sending one re-render 100ms after a navigation.
    //
    // navKey changes only on a real navigation, so an ordinary re-render
    // cannot cancel the transition, and a second navigation correctly
    // interrupts it: the copy it takes is of whatever is on screen then,
    // mid-transition blend included.
    LaunchedEffect(state.navKey) {
        if (state.navKey == shownNavKey) return@LaunchedEffect
        // Nothing was held: the incoming tree composed straight away (the first
        // screen after boot replaces no tree), so there is nothing to copy or
        // animate. Its build has already been drawn, so no Mob.RenderStats
        // sample can bracket it any more; it records none.
        if (committed.value?.navKey == state.navKey) {
            shownNavKey = state.navKey
            return@LaunchedEffect
        }
        val transition = state.transition
        val bounds = hostBounds
        val picture =
            if (transition in NavMotion.ANIMATED && window != null && bounds != null) {
                copyWindow(window, bounds)
            } else {
                null
            }
        // All three land in the same frame, with no suspension between them:
        // the incoming tree is composed under a copy that still covers it
        // completely.
        progress = 0f
        outgoing = picture?.let { OutgoingScreen(it, transition) }
        shownNavKey = state.navKey
        // The frame that builds the incoming tree is the next one: that is the
        // one Mob.RenderStats times for a navigation, not the held frame.
        MobBridge.navigationComposing(state.navKey)
        if (picture != null) {
            // Start the clock only once the incoming tree has been drawn. The
            // frame that composes it is the expensive one (a whole screen
            // built), and an animation started before it spends its first
            // ~150ms inside that frame: on a moto g power 2021 the outgoing
            // screen vanished in one jump. The copy covers everything
            // meanwhile, so the wait is invisible. Fragment and Activity
            // transitions postpone to pre-draw for the same reason.
            // One frame builds the incoming tree; the next starts after it
            // has been drawn.
            withFrameNanos { }
            withFrameNanos { }
            animate(0f, 1f, animationSpec = tween(NavMotion.DURATION_MS, easing = NavMotion.emphasized)) { value, _ ->
                progress = value
            }
            outgoing = null
        }
    }

    // A copy is only drawn at the size it was taken at. A rotation or a
    // window resize mid-transition would otherwise stretch it across the new
    // bounds; the incoming screen is shown as it is instead, under the
    // platform's own rotation animation.
    val out = outgoing?.takeIf { o ->
        hostBounds?.let { it.width.roundToInt() == o.picture.width && it.height.roundToInt() == o.picture.height } == true
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Painted, not inherited: wherever neither screen draws (a reset's
            // cross-fade, a screen without its own background) the window
            // background would show, which until the first theme arrives is
            // the system's white or black (styles.xml).
            .background(MaterialTheme.colorScheme.background)
            // Clips drawing AND hit-testing to the container.
            .clipToBounds()
            .onGloballyPositioned { hostBounds = it.boundsInWindow() }
    ) {
        // `graphicsLayer`, not `offset`/`alpha` modifiers: the animated values
        // are read in the draw phase only, so a frame of the transition neither
        // recomposes nor re-places the 1600 mounted nodes of a dense screen.
        val widthPx = hostBounds?.width ?: 0f
        // The window's active fold, for the screen root and <Arrangement> to
        // keep clear of (MOB-636), in the slot's coordinates: the slot's
        // content is placed inside the transition's graphicsLayer, so a root
        // measured against it is where it rests, wherever the slide has it.
        val density = LocalDensity.current.density
        val division by MobBridge.activeDivision
        val screenFold = remember(division, hostBounds, density) {
            division?.let { d ->
                MobScreenFold(mobSlotDivision(d, density, hostBounds?.left ?: 0f, hostBounds?.top ?: 0f), slot)
            }
        }
        // Opaque, so the screen on top hides the one below wherever it covers.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { if (out != null) NavMotion.enter(this, out.transition, progress, widthPx) }
                .background(MaterialTheme.colorScheme.background)
                .onPlaced { slot.coordinates = it }
                // Out of the accessibility tree while it is moving: on a pop or
                // a reset it sits under the copy, where nothing can be seen.
                .then(if (out != null) Modifier.clearAndSetSemantics {} else Modifier)
        ) {
            CompositionLocalProvider(LocalMobScreenFold provides screenFold) {
                NavScreen(shown)
            }
        }
        if (out != null) {
            Image(
                bitmap = out.picture,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                // A push covers the outgoing screen; a pop or a reset uncovers
                // the incoming one.
                modifier = Modifier.fillMaxSize()
                    .zIndex(if (out.transition == "push") -1f else 1f)
                    .graphicsLayer { NavMotion.exit(this, out.transition, progress, widthPx) },
            )
            // Nothing takes input while a transition runs: on a pop or a reset
            // the copy covers the live incoming screen, and a tap must not
            // reach a control nobody can see. UINavigationController ignores
            // touches during its transitions as well. Hit testing stops at the
            // top-most sibling with pointer input, so this shields both.
            Box(
                Modifier.matchParentSize().zIndex(2f).pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            )
        }
    }
}

// Rendered straight from the RootState it came from, exactly as the
// AnimatedContent version was. Skippable on purpose: while the outgoing
// screen is copied, MobNavHost passes the same instance and the mounted tree
// is not recomposed at all.
@Composable
private fun NavScreen(shown: ShownScreen) {
    shown.node?.let { node ->
        // navKey IS the epoch, and needs to be nothing more.
        //
        // The frame-registry gate has each tracked node remember the
        // generation current when it first composed, and refuses writes
        // stamped older than the current one. Nodes Compose reuses across a
        // navigation keep the generation they captured for the PREVIOUS
        // screen, which setRootJson has just superseded, and their frame
        // writes would be refused for ever. element_frames would quietly lose
        // those ids and tap_id would stop finding them, with nothing raised.
        //
        // navKey moves on exactly the right events — every non-"none"
        // transition and nothing else — so re-keying the trackers on it
        // re-captures the generation on navigation and leaves a same-screen
        // re-render alone. Providing it through a CompositionLocal is what
        // keeps trackers from reading the root state directly, which would
        // resubscribe every tagged node to every root update. While a copy is
        // being taken this is still the OUTGOING navKey, so the held tree's
        // remembered lists and scroll positions stay put.
        //
        // The render epoch is the held screen's own for the same reason. It is
        // provided at the root from the CURRENT RootState, which already
        // carries the navigation's epoch while the outgoing tree is held: a
        // slider records the epoch it has seen against its value, so seeing
        // the new epoch with the old value made it ignore the incoming
        // screen's value once that screen reused its slot.
        //
        // A Scroll, Column or Row root's background also fills the bars'
        // strips, as on iOS, so a dark screen gets dark bars (MOB-604).
        val behindBars = rootBarBackground(node)
        val rootModifier = if (behindBars != null) Modifier.fillMaxSize().background(behindBars) else Modifier.fillMaxSize()
        CompositionLocalProvider(
            MobBridge.LocalSlotEpoch provides shown.navKey,
            LocalRenderEpoch provides shown.epoch,
        ) {
            RenderScreenRoot(node, modifier = rootModifier.safeDrawingPadding())
        }
    }
    // Nothing rendered yet: show what the boot is doing, and why it stopped if
    // it failed (mob_set_startup_error), instead of a blank screen.
    if (shown.node == null) StartupStatus()
}

// A plain class, so equality is identity: a new instance per RootState, the
// same one while a copy is being taken.
@Immutable
private class ShownScreen(val node: MobNode?, val navKey: Int, val epoch: Int)

// The ShownScreen of the last APPLIED composition; written from SideEffect,
// so a discarded composition never leaves its choice behind.
private class ShownRef { var value: ShownScreen? = null }

private class OutgoingScreen(val picture: ImageBitmap, val transition: String)

// Copies what the window currently shows inside `bounds`, SurfaceViews
// included. Null if the window has no surface to copy from, there is no memory
// for the copy, or the copy fails: the navigation then shows the incoming
// screen without a transition.
private suspend fun copyWindow(window: Window, bounds: Rect): ImageBitmap? {
    val src = android.graphics.Rect(
        bounds.left.roundToInt(), bounds.top.roundToInt(),
        bounds.right.roundToInt(), bounds.bottom.roundToInt(),
    )
    if (src.isEmpty) return null
    val started = System.nanoTime()
    val windowCopy = pixelCopy(src.width(), src.height()) { bitmap, listener, handler ->
        PixelCopy.request(window, src, bitmap, listener, handler)
    } ?: return null

    // A SurfaceView (a gpu_view, a camera preview, video) has a surface of its
    // own that the system composites under a transparent hole in the window:
    // alone, the window copy would carry that hole through the whole
    // transition. Each visible one is laid under the window copy where it is,
    // as MobBridge.screenshotOf does (MOB-422), here without blocking the main
    // thread.
    val surfaces = ArrayList<Pair<android.view.SurfaceView, IntArray>>()
    MobBridge.collectSurfaceViews(window.decorView, surfaces)
    val picture = if (surfaces.isEmpty()) windowCopy else underlay(windowCopy, surfaces, src) ?: windowCopy
    Log.d("MobNav", "window copy ${src.width()}x${src.height()}, ${surfaces.size} surface(s), in ${(System.nanoTime() - started) / 1000}us")
    return picture.asImageBitmap()
}

private suspend fun underlay(
    windowCopy: Bitmap,
    surfaces: List<Pair<android.view.SurfaceView, IntArray>>,
    src: android.graphics.Rect,
): Bitmap? {
    val out = try {
        Bitmap.createBitmap(windowCopy.width, windowCopy.height, Bitmap.Config.ARGB_8888)
    } catch (e: OutOfMemoryError) {
        return null
    }
    val canvas = android.graphics.Canvas(out)
    canvas.drawColor(android.graphics.Color.BLACK)
    for ((view, frame) in surfaces) {
        val copy = pixelCopy(frame[2], frame[3]) { bitmap, listener, handler ->
            PixelCopy.request(view, bitmap, listener, handler)
        } ?: continue
        canvas.drawBitmap(copy, (frame[0] - src.left).toFloat(), (frame[1] - src.top).toFloat(), null)
    }
    canvas.drawBitmap(windowCopy, 0f, 0f, null)
    return out
}

private suspend fun pixelCopy(
    width: Int,
    height: Int,
    request: (Bitmap, PixelCopy.OnPixelCopyFinishedListener, Handler) -> Unit,
): Bitmap? {
    // A full-window bitmap per navigation; failing to get one costs the
    // transition, not the app.
    val bitmap = try {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    } catch (e: OutOfMemoryError) {
        return null
    }
    return suspendCancellableCoroutine { cont ->
        try {
            request(bitmap, { result ->
                if (cont.isActive) cont.resume(if (result == PixelCopy.SUCCESS) bitmap else null)
            }, Handler(Looper.getMainLooper()))
        } catch (e: IllegalArgumentException) {
            // No backing surface yet (before the first frame), or a surface
            // that went away since it was listed.
            if (cont.isActive) cont.resume(null)
        }
    }
}

// Slide over. A push slides the incoming screen in from the right, over the
// outgoing one, while the outgoing one shifts a quarter of the width left (the
// parallax UINavigationController uses); a pop reverses it, the outgoing copy
// sliding off to the right to uncover the incoming screen. Nothing changes
// opacity. Material's shared axis was tried first and dropped: it fades the
// outgoing screen out before the incoming one fades in, so for a few frames
// both are nearly transparent and a dark header flashed to the background
// colour and back (moto e, moto g power 2021). A reset, which has no
// direction, cross-fades the copy away over the incoming screen, opaque
// beneath it, so nothing dips to the background either. 400ms on Material 3's
// md.sys.motion.easing.emphasized, whose path is copied below.
private object NavMotion {
    const val DURATION_MS = 400
    val ANIMATED = setOf("push", "pop", "reset")
    private const val PARALLAX = 0.25f

    val emphasized: Easing = PathInterpolator(Path().apply {
        moveTo(0f, 0f)
        cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
        cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
    }).let { interpolator -> Easing { interpolator.getInterpolation(it) } }

    fun exit(layer: GraphicsLayerScope, transition: String, p: Float, width: Float) {
        when (transition) {
            "push" -> layer.translationX = -width * PARALLAX * p
            "pop" -> layer.translationX = width * p
            else -> layer.alpha = 1f - p
        }
    }

    fun enter(layer: GraphicsLayerScope, transition: String, p: Float, width: Float) {
        when (transition) {
            "push" -> layer.translationX = width * (1f - p)
            "pop" -> layer.translationX = -width * PARALLAX * (1f - p)
        }
    }
}

// The boot screen, iOS MobRootView's startup ZStack: the app's own launcher
// icon with three pulsing dots under it while the BEAM starts, the error once
// boot fails. It shows the app the user tapped, nothing of Mob's. Composed
// before Mob.Theme.set runs, so it follows the system's light/dark setting.
// The window background (drawable/mob_window_background.xml) shows the same
// icon from the moment the window appears, so the icon sits at the window's
// centre here too, outside the safe-area padding, and only the dots arrive.
// The startup phase stays readable as the screen's content description.
@Composable
private fun StartupStatus() {
    val phase by MobBridge.startupPhase
    val error by MobBridge.startupError
    val dark = isSystemInDarkTheme()

    Box(
        modifier = Modifier.fillMaxSize().background(if (dark) Color.Black else Color.White),
        contentAlignment = Alignment.Center,
    ) {
        val failure = error
        if (failure != null) {
            Column(
                modifier = Modifier.safeDrawingPadding().padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Startup Error",
                    color = if (dark) Color.White else Color.Black,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    failure,
                    color = if (dark) Color(0xFFF2B8B5) else Color(0xFFB3261E),
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize().semantics(mergeDescendants = true) { contentDescription = phase },
                contentAlignment = Alignment.Center,
            ) {
                LauncherIcon(96.dp)
                // Half the icon, a 28dp gap, half a dot below the centre.
                LoadingDots(Modifier.offset(y = 48.dp + 28.dp + 4.dp))
            }
        }
    }
}

// The app's launcher icon, drawn by the platform: an adaptive icon comes out
// in the device's mask shape, as on the home screen.
@Composable
private fun LauncherIcon(size: Dp) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val icon = remember(px) {
        val drawable = context.packageManager.getApplicationIcon(context.applicationInfo)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, px, px)
        drawable.draw(android.graphics.Canvas(bitmap))
        bitmap.asImageBitmap()
    }
    Image(icon, contentDescription = null, modifier = Modifier.size(size))
}

// Three dots brightening in turn, left to right, once every 1.2 s; the same
// wave as iOS MobLoadingDots. The phase is read in the draw layer only, so
// the animation never recomposes.
@Composable
private fun LoadingDots(modifier: Modifier = Modifier) {
    val wave by rememberInfiniteTransition(label = "boot")
        .animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
            label = "dots",
        )
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { i ->
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        alpha = 0.25f + 0.75f * (0.5f + 0.5f * cos(2f * PI.toFloat() * (wave - i / 3f)))
                    }
                    .background(Color(0xFF8E8E93), CircleShape)
            )
        }
    }
}
