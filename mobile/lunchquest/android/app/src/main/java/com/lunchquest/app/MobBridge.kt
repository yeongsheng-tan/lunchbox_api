package com.lunchquest.app

import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.opengl.GLES30
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.TextureView
import android.view.inputmethod.InputMethodManager
import android.speech.tts.TextToSpeech
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import android.util.Log
import android.media.AudioManager
import java.util.UUID
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.nio.ByteOrder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import android.view.PixelCopy
import android.view.WindowInsets
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.currentCompositeKeyHash
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.hardware.usb.UsbRequest
import android.os.Build
import android.view.HapticFeedbackConstants
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONArray
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets as ComposeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import org.json.JSONObject
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner

/**
 * Bridge between the BEAM and Jetpack Compose.
 *
 * The BEAM calls setRootJson(json) (via mob_nif's set_root/1) whenever the
 * screen re-renders. MutableState triggers recomposition automatically —
 * no main-thread dispatch needed for state writes.
 *
 * Tap events: Compose onClick calls nativeSendTap(handle), which routes
 * to mob_send_tap() in mob_nif.zig and sends {:tap, tag} to the registered PID.
 *
 * Sheet dismissal takes a parallel but distinct route: nativeSendDismiss ->
 * mob_send_dismiss() -> {:dismiss, tag}. That is the shape Mob.UI.sheet/2
 * documents for :on_dismiss and the one iOS sends, so it deliberately does
 * NOT reuse the tap sender (MOB-104).
 *
 * Holds the rendered tree and the nav transition to animate.
 *
 * navKey only increments on actual navigation transitions (push/pop/reset).
 * MainActivity keys the slide animation on it, and provides it as the frame
 * tracker epoch, so a same-screen BEAM re-render (setRootJson's `transition`
 * argument is "none") neither restarts an animation nor re-keys the trackers.
 *
 * `transition` is the transition of the navigation that set navKey, carried
 * through the re-renders after it. A re-render can land before the frame that
 * starts the navigation's animation (a screen re-rendering a few ms after its
 * mount, as one loading data does); MainActivity reads only the latest state
 * then, and with "none" there the push appeared without its slide.
 */
data class RootState(
    val navKey: Int,
    val transition: String,
    val node: MobNode?,
    /**
     * Bumped once per push from the BEAM.
     *
     * A widget holding local editing state needs to know when the BEAM has
     * spoken, as distinct from a recomposition caused by its own typing. navKey
     * cannot say that: it moves only on navigation, and the case that matters
     * is a same-screen push whose value EQUALS the one before it — a keystroke
     * Elixir rejected, a number clamped to its max, a slider snapped — which
     * `remember(node.props["value"])` never re-keys on. The epoch is that
     * signal; MainActivity provides it as LocalRenderEpoch.
     */
    val epoch: Int = 0,
)

/** The current [RootState.epoch], readable from any widget composable. */
val LocalRenderEpoch = androidx.compose.runtime.compositionLocalOf { -1 }

internal data class MobNodeIdentityKey(val canonical: String)

internal object MobNodeIdentity {
    fun keyFor(node: MobNode): MobNodeIdentityKey? {
        if (!node.props.containsKey("id")) return null
        return MobNodeIdentityKey(canonicalJsonValue(node.props["id"]))
    }

    private fun canonicalJsonValue(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "z"
        is String -> framed("s", listOf(value))
        is Boolean -> if (value) "b1" else "b0"
        is Number -> framed("n", listOf(value.toString()))
        is JSONArray -> framed(
            "a",
            (0 until value.length()).map { index -> canonicalJsonValue(value.get(index)) }
        )
        is JSONObject -> {
            val keys = value.keys().asSequence().toList().sorted()
            framed(
                "o",
                keys.map { key ->
                    framed(
                        "e",
                        listOf(canonicalJsonValue(key), canonicalJsonValue(value.get(key)))
                    )
                }
            )
        }
        is Map<*, *> -> {
            val entries = value.entries
                .map { entry ->
                    framed(
                        "e",
                        listOf(canonicalJsonValue(entry.key), canonicalJsonValue(entry.value))
                    )
                }
                .sorted()
            framed("o", entries)
        }
        is Iterable<*> -> framed("a", value.map(::canonicalJsonValue))
        is Array<*> -> framed("a", value.map(::canonicalJsonValue))
        else -> error("Unsupported node id value: ${value::class.java.name}")
    }

    private fun framed(type: String, values: List<String>): String = buildString {
        append(type)
        values.forEach { value ->
            append(value.length)
            append(':')
            append(value)
        }
    }
}

internal data class MobEventSlotIdentityKey(val slot: Int)

/**
 * Where a lazy list's retained state lives: the list's identity, scoped to its
 * place in the composition. `scope` is the list's `currentCompositeKeyHash`,
 * which folds in every keyed ancestor — and every container keys its children
 * on `mobChildKeys`, so a parent's own id (or its position) is part of it.
 * Ids only need to be unique among siblings, so two lists sharing an id under
 * different parents get different keys and their own scroll positions; the
 * id alone made them share one LazyListState.
 */
internal data class MobLazyListStateKey(val scope: Int, val identity: Any)

internal object MobLazyListStateIdentity {
    fun keyFor(node: MobNode, handle: Int?, scope: Int): MobLazyListStateKey? {
        val identity = MobNodeIdentity.keyFor(node) ?:
            if (handle != null && handle >= 0) MobEventSlotIdentityKey(handle and 0xff) else null
        return identity?.let { MobLazyListStateKey(scope, it) }
    }
}

object MobBridge {

    private val _rootState = mutableStateOf(RootState(0, "none", null))
    val rootState: State<RootState> get() = _rootState

    // Compose-observable theme palette pushed from `Mob.Theme.set/1` via
    // `:mob_nif.set_theme/1`. Null until the BEAM side calls Mob.Theme.set
    // for the first time; the MaterialTheme wrapper in MainActivity reads
    // this and falls back to a sensible default while it's still null.
    // Keys are the semantic token strings (`"primary"`, `"on_surface"`,
    // `"surface_raised"`, `"muted"`, …) — the same names mob's renderer
    // uses on the Elixir side. Values are ARGB longs already resolved
    // through theme.color_map / Mob.Renderer.colors so MaterialTheme can
    // call `Color(it)` directly.
    private val _themeColors = mutableStateOf<Map<String, Long>?>(null)
    val themeColors: State<Map<String, Long>?> get() = _themeColors

    // The window's active division (MOB-636): its frame in window dp (x, y,
    // width, height, margins included), or null while there is none. MobFold
    // sets it from mob_active_division after every report, so the screen root
    // and <Arrangement> keep clear of the band screens see in
    // assigns.reserved_regions. Main thread only.
    private val _activeDivision = mutableStateOf<DoubleArray?>(null)
    val activeDivision: State<DoubleArray?> get() = _activeDivision

    /** Re-read the active division from mob after MobFold reported a layout. */
    fun refreshActiveDivision() {
        val next = nativeActiveDivision()
        if (!next.contentEqualsNullable(_activeDivision.value)) _activeDivision.value = next
    }

    private fun DoubleArray?.contentEqualsNullable(other: DoubleArray?): Boolean =
        if (this == null) other == null else other != null && contentEquals(other)

    // Boot status shown until the first render (see StartupStatus in
    // MainActivity), the counterpart of iOS MobViewModel.startupPhase/Error.
    // mob_nif.zig caches setStartupPhase/setStartupError by name and signature
    // in mob_ui_cache_class and skips the call when either is missing, so a
    // rename here makes a boot failure invisible again, with nothing raised.
    private val _startupPhase = mutableStateOf("Starting…")
    val startupPhase: State<String> get() = _startupPhase
    private val _startupError = mutableStateOf<String?>(null)
    val startupError: State<String?> get() = _startupError

    /** Called from mob_nif.zig (mob_set_startup_phase) on the BEAM's boot thread. */
    @JvmStatic
    fun setStartupPhase(phase: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post { _startupPhase.value = phase }
    }

    /** Called from mob_nif.zig (mob_set_startup_error) when boot fails. */
    @JvmStatic
    fun setStartupError(error: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post { _startupError.value = error }
    }

    // Ordered fallback font names from the last Mob.Theme.set/1 (already
    // resolved to this platform's names — see Mob.Theme.notify_native/1 in
    // mob core). Read by the top-level fontFamilyProp() when a node's own
    // font can't be loaded — not private, since that function lives outside
    // this object. Plain var, not Compose state: fonts don't need to trigger
    // recomposition the way theme colors do — they're consulted the next
    // time a font actually resolves, not reactively.
    @Volatile
    var fontFallback: List<String> = emptyList()
        private set

    /** Called from mob_nif.zig (nif_set_theme) whenever `Mob.Theme.set/1`
     *  runs on the BEAM side. The JSON is the resolved-token map: atom
     *  names → ARGB ints (e.g. `{"primary":4286331629,"surface":...}`),
     *  plus `_font_fallback` (an ordered array of font names — see
     *  MOB_FONTS.md). The Compose-state write hops to the main thread so
     *  recomposition fires safely. */
    @JvmStatic
    fun setTheme(json: String) {
        try {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.opt(key)
                if (value is Number) map[key] = value.toLong()
            }

            obj.optJSONArray("_font_fallback")?.let { arr ->
                fontFallback = (0 until arr.length()).mapNotNull { arr.opt(it) as? String }
            }

            android.os.Handler(android.os.Looper.getMainLooper()).post {
                _themeColors.value = map
            }
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "setTheme failed: ${e.message}")
        }
    }

    // Event handles include a changing render generation. Stable node identity
    // wins when present; otherwise MobLazyListStateIdentity retains only the
    // stable low-byte event slot. Either is scoped to the list's place in the
    // composition (MobLazyListStateKey). Navigation still clears all retained
    // state; an Activity recreate keeps the positions (releaseCompositionState).
    //
    // Guarded by its own monitor: composition reads it on the main thread,
    // setRootJson clears it on the BEAM's NIF thread, and the recreate's
    // replaceAll iterates it, which a concurrent clear would fail with a
    // ConcurrentModificationException.
    private val lazyListStates = mutableMapOf<MobLazyListStateKey, LazyListState>()

    internal fun getOrCreateLazyListState(key: MobLazyListStateKey): LazyListState =
        synchronized(lazyListStates) { lazyListStates.getOrPut(key) { LazyListState() } }

    /**
     * Part of the key of every saved-state entry MOB-620 adds (a text field's
     * text and focus, an id-less list's position), next to the slot epoch.
     *
     * rememberSaveable keys its entry on the composite key hash alone; its
     * inputs are not part of it. Keyed on the epoch only, a navigation that
     * lands while the Activity is being recreated would hand the old screen's
     * text to the new one in the same slot. And saved instance state outlives
     * the process while the BEAM does not: after a process death a fresh BEAM
     * mounts its first screen, and what the old one's screen saved must not
     * land in it. A value drawn once per process keeps both apart.
     */
    val savedStateScope: Long = java.util.Random().nextLong()

    // ── Test harness: id-addressable scroll registry + in-process capture ──────
    //
    // Gives a remotely-connected agent (Mob.Test.screenshot/scroll_info/scroll_to)
    // pixels and deterministic scroll over Erlang dist, with no adb/xcrun. A
    // ScrollHandle carries whichever Compose scroll state backs the node plus its
    // measured viewport; the :scroll / lazy-list composables register themselves
    // here by their :id prop.
    class ScrollHandle {
        var scrollState: ScrollState? = null // pixel-precise vertical/horizontal scroll
        var lazyState: LazyListState? = null // item-indexed list
        var viewportPx: Int = 0 // measured viewport extent (for ScrollState kind)
        var horizontal: Boolean = false
    }

    // Concurrent: written from the Compose main thread (registration), read from
    // the NIF/binder thread (scrollInfo/scrollTo). computeIfAbsent keeps creation
    // atomic so a registration race can't drop a handle.
    private val scrollHandlesById = ConcurrentHashMap<String, ScrollHandle>()
    private val mainScope = CoroutineScope(Dispatchers.Main)

    fun scrollHandle(id: String): ScrollHandle =
        scrollHandlesById.computeIfAbsent(id) { ScrollHandle() }

    // ── Element frame registry (positions without a screenshot) ────────────────
    //
    // Any rendered node with an :id gets a frameTrackingModifier that records its
    // window bounds (px) here and tags it with a Compose testTag. elementFrames()
    // returns them in dp so an agent can locate/drive elements by id over dist
    // with no image bytes. Populated by RenderNodeInner.
    //
    // Concurrent: written from the Compose main thread (onGloballyPositioned),
    // iterated from the NIF/binder thread (elementFrames). ConcurrentHashMap's
    // weakly-consistent iteration can't throw ConcurrentModificationException.
    private val elementFramesById = ConcurrentHashMap<String, FloatArray>()

    // Nav generation, and the gate that makes the clear in setRootJson stick.
    //
    // Clearing the registry on navigation is only half a fix, and what the
    // other half has to do changed with MOB-146.
    //
    // It was written for AnimatedContent, which kept the OUTGOING composition
    // mounted for the whole exit animation: that screen went on being
    // re-laid-out on every display frame as it slid away, firing
    // onGloballyPositioned long after setRootJson emptied the map, so it
    // refilled the registry with mid-animation coordinates belonging to a
    // screen the user was no longer looking at.
    //
    // There is no outgoing composition any more — one mount point, and the
    // tree is replaced in place — so that particular refill cannot happen.
    // What the gate now guards is the mirror image of it: the mount point
    // SURVIVES navigation, so every node Compose reuses across one keeps the
    // generation it captured for the previous screen. Without a re-key those
    // writes are refused for ever, and element_frames silently loses the ids
    // it used to report. The epoch in frameTrackingModifier below is what
    // re-keys them; see MainActivity's MobNavHost.
    //
    // So: a tracker captures the generation current when it first composes and
    // stamps every write with it, and a write stamped older than the current
    // generation is refused.
    //
    // This is one of the three parts iOS carries, not all of them. iOS also has
    // a purge keyed on the live id set, run on EVERY set_root including "none",
    // and an .onDisappear compare-and-delete keyed on a write sequence number.
    // Android has neither. Two consequences worth knowing: a same-screen
    // re-render that drops an :id leaves that element's last frame in the map
    // for ever, and a row scrolled out of a lazy list or a tab left behind
    // keeps reporting its last position. See mob's
    // decisions/2026-08-27-frame-registry-liveness.md for the reasoning this
    // half is taken from.
    //
    // A private counter rather than reusing navKey directly HERE, while
    // MainActivity provides navKey as the tracker epoch. The two jobs are
    // different and it is worth being precise about which is which.
    //
    // This counter is what a write is STAMPED with, and the gate compares
    // against it. It stays private because a tracker reading `_rootState` for
    // it would subscribe every tagged node to every root update, and would
    // read whatever is current when it writes rather than the value belonging
    // to the tree it was composed into — precisely the write this gate refuses.
    //
    // The epoch is a different question: "was a new tree installed here", which
    // is what decides when a tracker must re-capture. navKey answers exactly
    // that, and MOB-146 made re-capturing necessary, since the mount point now
    // survives navigation and reused nodes would otherwise keep a superseded
    // generation for ever.
    //
    // The two cannot drift apart: `setRootJson` bumps this counter and navKey
    // under the same `if (transition != "none")`, so a navigation that stalls
    // the epoch stalls the generation with it and reused trackers still match.
    // That lockstep is load-bearing — splitting those two bumps would break
    // the re-key silently.
    //
    // One monitor covers the counter AND the registry, rather than an atomic
    // counter beside an unguarded map. An atomic makes each individual access
    // safe and still leaves recordElementFrame as a check-then-act across two
    // objects, which is the race this gate exists to lose. Taking one lock for
    // both is also what iOS does, and it is cheap: uncontended, once per
    // tracked element per layout pass, against a monitor nothing else wants.
    //
    // Starts at 1 so the very first trackers, which capture 1, are accepted
    // (1 < 1 is false). Unlike iOS there is no 0 sentinel to reserve, because
    // remember always runs before the modifier is built.
    /**
     * The navigation this subtree belongs to — `navKey`, provided by
     * MainActivity's MobNavHost.
     *
     * `frameTrackingModifier` keys its generation capture on this, which is
     * what keeps the gate above working now that navigation preserves the
     * composition instead of replacing it. navKey moves on every non-"none"
     * transition and nothing else, which is exactly when the trackers must
     * re-capture — and it moves under the same guard in setRootJson that bumps
     * `frameGeneration`, so the two cannot drift apart.
     *
     * Provided through a CompositionLocal rather than read from the root state
     * directly: a tracker reading `_rootState` would resubscribe every tagged
     * node to every root update, and the value it wants is a property of the
     * tree it was composed into, not of whatever is current when it writes.
     *
     * `compositionLocalOf`, deliberately NOT `staticCompositionLocalOf`. A
     * static local invalidates its whole provided subtree unconditionally,
     * ignoring skipping. That is free today only because nothing in this tree
     * can skip — `MobNode` holds a `Map` and a `List`, so Compose infers it
     * unstable, and this toolchain has no strong skipping. The moment
     * `MobNode` is annotated `@Immutable`, a static local here would force a
     * full recomposition of every node on every navigation and silently eat
     * the skipping that annotation just bought. A dynamic local invalidates
     * exactly the composables that read it, which is precisely the tracked
     * nodes that must re-run their capture.
     */
    val LocalSlotEpoch = androidx.compose.runtime.compositionLocalOf { 0 }

    private val frameLock = Any()
    private var frameGeneration = 1L

    /**
     * The generation current right now. Read once per tracker, during
     * composition, so the value captured is the one belonging to the tree that
     * tracker is part of.
     */
    fun currentFrameGeneration(): Long = synchronized(frameLock) { frameGeneration }

    fun recordElementFrame(id: String, generation: Long, x: Float, y: Float, w: Float, h: Float) {
        // Refuse a tracker belonging to a superseded tree.
        //
        // The check and the write are one critical section, and the bump and
        // the clear in setRootJson are the same one. Ordering alone is not
        // enough, which is worth being precise about because it is tempting to
        // think it is: the two run on different threads, so with an unguarded
        // check-then-act a tracker can read a generation that is still current,
        // lose the thread, and have setRootJson bump and clear before its write
        // lands. Bumping before the clear narrows that window to the gap
        // between this read and this write; it does not close it, and
        // ConcurrentHashMap.clear() is not atomic against a concurrent put
        // either. Holding the lock across both closes it.
        //
        // This is what iOS does. mob_register_frame performs the generation
        // check and the dictionary write inside @synchronized(reg), and the
        // bump takes the same monitor.
        synchronized(frameLock) {
            if (generation < frameGeneration) return
            elementFramesById[id] = floatArrayOf(x, y, w, h)
        }
    }

    /**
     * Drops every registry entry that belongs to a composition. Called from
     * MainActivity.onCreate, on the main thread, before setContent.
     *
     * LazyListState and ScrollState are bound to the composition and the layout
     * nodes that created them, but these registries are process-global and the
     * BEAM outlives the Activity — so without this a relaunched Activity composes
     * against holders belonging to a disposed one. The frame generation is
     * bumped under the same lock setRootJson uses, so a late
     * onGloballyPositioned from the disposed composition is refused rather than
     * recorded against the new one.
     *
     * Lazy list POSITIONS are kept, in new holders (MOB-620). A recreate shows
     * the screen the BEAM still has, so a list must reopen where the user left
     * it, as Play's large-screen quality bar asks across fold, unfold and
     * resize. What must not cross is the old LazyListState object: it keeps
     * handles into the composition that laid it out (the remeasurement
     * modifier, a prefetch handle on a precomposed item, pinned items), which is
     * the reuse that corrupted the SlotTable. A fresh LazyListState at the same
     * index and offset carries none of them. The keys stay valid: they are
     * composite key hashes of the same tree, and navigation, the one thing that
     * changes what a key names, clears the map in setRootJson.
     */
    @JvmStatic
    fun releaseCompositionState() {
        synchronized(frameLock) {
            frameGeneration++
            elementFramesById.clear()
        }
        synchronized(lazyListStates) {
            lazyListStates.replaceAll { _, old ->
                LazyListState(old.firstVisibleItemIndex, old.firstVisibleItemScrollOffset)
            }
        }
        scrollHandlesById.clear()
    }

    @Composable
    fun frameTrackingModifier(id: String): Modifier {
        // remember(id), deliberately: neither keyless nor keyed on anything
        // that moves per recomposition.
        //
        // Keying on the live generation, remember(currentFrameGeneration()), or
        // dropping remember and reading the counter inside
        // onGloballyPositioned, would re-read it on every recomposition or
        // every layout pass. A write could then never be stale and the gate
        // would be dead code that still looked like a fix.
        //
        // Keying on id re-runs the capture exactly when this modifier starts
        // tracking a DIFFERENT element, which is the one way a composition that
        // is still alive can end up holding a generation that was never its
        // own. Only column, row and the lazy list key their children on the
        // author's :id via mobChildKeys; everywhere else children sit in
        // positional composition slots, so a slot can be handed a different
        // node, and a different :id, while keeping its remembered state. Under
        // a keyless remember that slot would stamp writes for its new id with
        // the previous occupant's generation.
        //
        // Navigation is covered by the slot epoch, and has to be.
        //
        // This used to rest on an AnimatedContent internal: it wraps each
        // content in key(contentKey), so a changing navKey made the incoming
        // tree a fresh composition that captured the bumped generation for
        // free. MOB-146 removed AnimatedContent — building that fresh
        // composition is what cost 818ms a push — so the free part is gone.
        //
        // Without the epoch the failure is silent and delayed. The first
        // navigation still works, because the incoming slot has never held a
        // tree. The SECOND one puts a tree into a slot that still holds the
        // one from two navigations ago, Compose reuses the nodes whose id
        // matches, their remembered generation is now stale, and every frame
        // write from them is refused for ever. element_frames quietly loses
        // those ids and tap_id stops finding them, with nothing raised.
        val epoch = LocalSlotEpoch.current
        val generation = remember(id, epoch) { currentFrameGeneration() }
        return Modifier
            .testTag(id)
            .onGloballyPositioned { c ->
                val b = c.boundsInWindow()
                recordElementFrame(id, generation, b.left, b.top, b.width, b.height)
            }
    }

    /** JSON {id:[x,y,w,h], ...} in dp (matches screenInfo / tap_xy units). */
    @JvmStatic
    fun elementFrames(): String {
        val density = activityRef?.get()?.resources?.displayMetrics?.density ?: 1f
        val o = JSONObject()
        for ((id, f) in elementFramesById) {
            val arr = org.json.JSONArray()
            arr.put((f[0] / density).toDouble())
            arr.put((f[1] / density).toDouble())
            arr.put((f[2] / density).toDouble())
            arr.put((f[3] / density).toDouble())
            o.put(id, arr)
        }
        return o.toString()
    }

    /**
     * A structural, JSON-shaped snapshot of the Mob tree currently rendered on
     * this activity. Delegated to by `nif_ui_view_tree/0` in the Android NIF
     * layer, then decoded on the BEAM side by `Mob.Test.view_tree/1` /
     * `normalize_view_tree/1` into the same map shape the iOS side returns.
     *
     * Root shape:
     *   {"type":"root","class":null,"label":null,"value":null,
     *    "frame":[0,0,W,H],"bg_color":null,"text_color":null,"children":[...]}
     *
     * Each descendant follows the same eight keys — the sink and the diff tool
     * read one contract on both platforms, so a differential detector (MOB-157)
     * can compare within tolerance without a per-platform decoder.
     *
     * ## Where the data comes from, and what is deliberately missing here
     *
     * `type` and `children` are the Mob tree the renderer received — the same
     * source of truth `Mob.Test.tree/1` reads. `label` and `value` are
     * lifted from the usual text-carrying prop names so a node's user-visible
     * content is comparable across platforms.
     *
     * `frame` is populated only for nodes carrying `props["id"]`, because those
     * are the ones `Modifier.onGloballyPositioned` tracks into
     * `elementFramesById` — everything else here holds `null`. iOS reads a
     * frame off every rendered `UIView`; the equivalent on Compose has no
     * per-composable View to hang a `getGlobalVisibleRect` off, so requiring
     * frames on every node would force id assignments onto every fixture,
     * which mixes coverage with reachability. The differential detector picks
     * that up: nodes with ids compare geometry, nodes without do not, and the
     * fixture author chooses.
     *
     * `class`, `bg_color` and `text_color` are `null` for now. The paint side
     * is where Compose semantics part ways with UIView layers (colours resolve
     * through the theme after the tree is built), so honest nulls here beat a
     * partial-answer that would misattribute divergence.
     */
    @JvmStatic
    fun uiViewTree(): String {
        val density = activityRef?.get()?.resources?.displayMetrics?.density ?: 1f
        val decor = activityRef?.get()?.window?.decorView
        val rootW = decor?.width?.toFloat()?.div(density)?.toDouble() ?: 0.0
        val rootH = decor?.height?.toFloat()?.div(density)?.toDouble() ?: 0.0

        val root = JSONObject()
        root.put("type", "root")
        root.put("class", JSONObject.NULL)
        root.put("label", JSONObject.NULL)
        root.put("value", JSONObject.NULL)
        root.put(
            "frame",
            org.json.JSONArray()
                .put(0.0)
                .put(0.0)
                .put(rootW)
                .put(rootH),
        )
        root.put("bg_color", JSONObject.NULL)
        root.put("text_color", JSONObject.NULL)

        val children = org.json.JSONArray()
        val current = _rootState.value.node
        if (current != null) {
            children.put(buildViewTreeNode(current, density))
        }
        root.put("children", children)

        return root.toString()
    }

    private fun buildViewTreeNode(node: MobNode, density: Float): JSONObject {
        val out = JSONObject()
        out.put("type", node.type)
        out.put("class", JSONObject.NULL)
        out.put("label", extractLabel(node) ?: JSONObject.NULL)
        out.put("value", extractValue(node) ?: JSONObject.NULL)
        out.put("frame", extractFrame(node, density) ?: JSONObject.NULL)
        out.put("bg_color", JSONObject.NULL)
        out.put("text_color", JSONObject.NULL)

        val kids = org.json.JSONArray()
        for (child in node.children) {
            kids.put(buildViewTreeNode(child, density))
        }
        out.put("children", kids)
        return out
    }

    private fun extractLabel(node: MobNode): String? {
        val text = node.props["text"]
        if (text is String) return text
        // Common on Button/Row-with-Text: the text lives on the first Text child.
        for (child in node.children) {
            val t = child.props["text"]
            if (t is String) return t
        }
        return null
    }

    private fun extractValue(node: MobNode): String? {
        val v = node.props["value"] ?: node.props["placeholder"]
        return v as? String
    }

    private fun extractFrame(node: MobNode, density: Float): org.json.JSONArray? {
        val id = node.props["id"] as? String ?: return null
        val f = elementFramesById[id] ?: return null
        return org.json.JSONArray()
            .put((f[0] / density).toDouble())
            .put((f[1] / density).toDouble())
            .put((f[2] / density).toDouble())
            .put((f[3] / density).toDouble())
    }


    /**
     * Capture the activity window in-process and return PNG/JPEG bytes.
     * Called from nif_screenshot/3 via JNI. `scale` is a multiplier of native
     * resolution (1.0 = full, 0.5 = half). Returns null when there is no live
     * window (e.g. backgrounded, or covered by another activity) so the NIF
     * can report {:error, :no_window}. SurfaceViews (a 3D viewport, a camera
     * preview, video) are composited in, as the screen shows them.
     */
    @JvmStatic
    fun screenshot(format: String, quality: Int, scale: Double): ByteArray? =
        activityRef?.get()?.let { screenshotOf(it, format, quality, scale) }

    /** [screenshot] of a given activity. Waits on the main thread, so call it from another one. */
    internal fun screenshotOf(activity: Activity, format: String, quality: Int, scale: Double): ByteArray? {
        val window = activity.window ?: return null
        val decor = window.decorView
        val w = decor.width
        val h = decor.height
        if (w <= 0 || h <= 0) return null

        val src = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val latch = java.util.concurrent.CountDownLatch(1)
        var ok = false
        val handler = android.os.Handler(android.os.Looper.getMainLooper())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // A window with no surface (another activity, say the camera an
            // IMAGE_CAPTURE intent opened, covers it) throws instead of
            // calling back: uncaught, that kills the app (MOB-426). null is
            // reported as {:error, :no_window}.
            try {
                PixelCopy.request(window, src, { result ->
                    ok = result == PixelCopy.SUCCESS
                    latch.countDown()
                }, handler)
            } catch (e: IllegalArgumentException) {
                return null
            }
        } else {
            // Pre-O fallback: draw the decor view (misses SurfaceView/GL layers).
            handler.post {
                ok =
                    try {
                        decor.draw(android.graphics.Canvas(src)); true
                    } catch (e: Throwable) {
                        false
                    }
                latch.countDown()
            }
        }

        if (!latch.await(2, java.util.concurrent.TimeUnit.SECONDS) || !ok) return null

        val full =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) withSurfaceViews(decor, src, handler)
            else src

        val bmp =
            if (scale > 0.0 && scale != 1.0) {
                Bitmap.createScaledBitmap(
                    full,
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                full
            }

        val out = java.io.ByteArrayOutputStream()
        if (format == "jpeg") {
            bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(0, 100), out)
        } else {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return out.toByteArray()
    }

    /**
     * PixelCopy of a window copies the window's own surface only. A SurfaceView
     * (a 3D viewport, a camera preview, video) has a surface of its own that
     * the system composites underneath, through a transparent hole in the
     * window: alone, the window copy has an empty hole there (MOB-422). Copies each
     * visible SurfaceView, lays them out where they are, and the window over
     * them, as the screen shows it. A SurfaceView set to draw on top of the
     * window (setZOrderOnTop) punches no hole, so the window still covers it.
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun withSurfaceViews(
        decor: android.view.View,
        window: Bitmap,
        handler: android.os.Handler,
    ): Bitmap {
        // Each SurfaceView with [x, y, width, height] in window pixels, all
        // read on the main thread, in the same layout.
        val found = java.util.ArrayList<Pair<android.view.SurfaceView, IntArray>>()
        val listed = java.util.concurrent.CountDownLatch(1)
        handler.post {
            try {
                collectSurfaceViews(decor, found)
            } finally {
                listed.countDown()
            }
        }
        if (!listed.await(1, java.util.concurrent.TimeUnit.SECONDS) || found.isEmpty()) return window

        // Every copy is requested before any is waited for, so surfaces that
        // never answer cost one timeout between them, not one each. A copy is
        // published by its own callback, so one that lands after the timeout
        // is either wholly there or not drawn.
        val copies = java.util.concurrent.atomic.AtomicReferenceArray<Bitmap>(found.size)
        val done = java.util.concurrent.CountDownLatch(found.size)
        found.forEachIndexed { i, (view, frame) ->
            val bmp = Bitmap.createBitmap(frame[2], frame[3], Bitmap.Config.ARGB_8888)
            try {
                PixelCopy.request(view, bmp, { result ->
                    if (result == PixelCopy.SUCCESS) copies.set(i, bmp)
                    done.countDown()
                }, handler)
            } catch (e: IllegalArgumentException) {
                // The surface went away since it was listed.
                done.countDown()
            }
        }
        done.await(1, java.util.concurrent.TimeUnit.SECONDS)

        val out = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(android.graphics.Color.BLACK)
        found.forEachIndexed { i, (_, frame) ->
            copies.get(i)?.let { canvas.drawBitmap(it, frame[0].toFloat(), frame[1].toFloat(), null) }
        }
        canvas.drawBitmap(window, 0f, 0f, null)
        return out
    }

    internal fun collectSurfaceViews(
        view: android.view.View,
        out: MutableList<Pair<android.view.SurfaceView, IntArray>>,
    ) {
        if (view.visibility != android.view.View.VISIBLE) return
        if (view is android.view.SurfaceView) {
            if (view.width > 0 && view.height > 0 && view.holder.surface.isValid) {
                val at = IntArray(2)
                view.getLocationInWindow(at)
                out.add(view to intArrayOf(at[0], at[1], view.width, view.height))
            }
            return
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) collectSurfaceViews(view.getChildAt(i), out)
        }
    }

    /**
     * Read a scroll view's offset/extent as a flat JSON object (the shape
     * Mob.Test.scroll_info/2 decodes). Returns null when no scroll view is
     * registered under `id`. `kind` is "pixel" for ScrollState (px units) or
     * "index" for LazyListState (item-index units; viewport = visible items).
     */
    @JvmStatic
    fun scrollInfo(id: String): String? {
        val h = scrollHandlesById[id] ?: return null

        h.scrollState?.let { s ->
            val vp = h.viewportPx.toDouble()
            val maxV = s.maxValue.toDouble()
            val content = maxV + vp
            val off = s.value.toDouble()
            val o = JSONObject()
            if (h.horizontal) {
                o.put("offset_x", off); o.put("offset_y", 0.0)
                o.put("content_w", content); o.put("content_h", vp)
                o.put("viewport_w", vp); o.put("viewport_h", vp)
                o.put("max_x", maxV); o.put("max_y", 0.0)
            } else {
                o.put("offset_x", 0.0); o.put("offset_y", off)
                o.put("content_w", vp); o.put("content_h", content)
                o.put("viewport_w", vp); o.put("viewport_h", vp)
                o.put("max_x", 0.0); o.put("max_y", maxV)
            }
            o.put("kind", "pixel")
            return o.toString()
        }

        h.lazyState?.let { ls ->
            val li = ls.layoutInfo
            val total = li.totalItemsCount.toDouble()
            val visible = li.visibleItemsInfo.size.toDouble()
            val first = ls.firstVisibleItemIndex.toDouble()
            val maxIdx = (total - visible).coerceAtLeast(0.0)
            val o = JSONObject()
            o.put("offset_x", 0.0); o.put("offset_y", first)
            o.put("content_w", 0.0); o.put("content_h", total)
            o.put("viewport_w", 0.0); o.put("viewport_h", visible)
            o.put("max_x", 0.0); o.put("max_y", maxIdx)
            o.put("kind", "index")
            return o.toString()
        }

        return null
    }

    /**
     * Scroll the view registered under `id` to absolute (x, y). Pixel views use
     * the relevant axis; index lists use y as an item index. Runs the suspend
     * scroll on the main thread and blocks the NIF thread until it completes.
     */
    @JvmStatic
    fun scrollTo(id: String, x: Double, y: Double): Boolean {
        val h = scrollHandlesById[id] ?: return false
        val latch = java.util.concurrent.CountDownLatch(1)
        var ok = false
        mainScope.launch {
            try {
                val s = h.scrollState
                val ls = h.lazyState
                when {
                    s != null -> {
                        val target = (if (h.horizontal) x else y).toInt()
                        s.scrollTo(target.coerceIn(0, s.maxValue))
                        ok = true
                    }
                    ls != null -> {
                        ls.scrollToItem(y.toInt().coerceAtLeast(0))
                        ok = true
                    }
                }
            } catch (e: Throwable) {
                ok = false
            } finally {
                latch.countDown()
            }
        }
        latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
        return ok
    }

    // ── Test-harness synthetic input ──────────────────────────────────────────
    //
    // `Mob.Test.tap_xy/3`, `type_text/2` and friends. Without these the harness
    // can drive an app by tag over distribution but cannot touch anything
    // reachable only by coordinates — a native control, a webview, a canvas.
    // Every generated app shipped without them until MOB-160.
    //
    // Injected in-process by dispatching to the decor view. The obvious route,
    // `Instrumentation.sendPointerSync`, needs INJECT_EVENTS — a signature-level
    // permission no ordinary app can hold — so it is not available to us.
    //
    // Coordinates arrive in dp, matching `elementFrames()` which divides by
    // density on the way out. They are converted to px here.

    // One synthetic gesture at a time. These arrive as `:rpc` calls, so two
    // Erlang processes can issue them concurrently; without this a tap's DOWN
    // lands in the middle of a swipe's MOVE stream, with a different downTime,
    // and both gestures are garbage while both report success.
    private val gestureMutex = kotlinx.coroutines.sync.Mutex()

    // Loaded once. `load` walks the key layout files, and these run per input.
    private val virtualKeyboard: KeyCharacterMap by lazy {
        KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
    }

    // Runs `body` on the main thread and waits for it, because the caller is a
    // BEAM scheduler thread inside a NIF and needs an answer.
    //
    // Gestures must be dispatched over REAL elapsed time, not synthesised
    // timestamps inside one main-thread block, which is why `body` suspends.
    // Android's long-press detector and Compose's drag/slop handling both wait
    // on posted callbacks and frame boundaries, so a gesture that runs to
    // completion without ever yielding the main looper is seen as a single
    // instantaneous touch: a long press reads as a tap, and a drag never
    // clears touch slop.
    private fun onMain(timeoutMs: Long = 2000, body: suspend (Activity) -> Boolean): Boolean {
        val activity = activityRef?.get() ?: return false

        // `Dispatchers.Main` always posts, so blocking the main thread here
        // would wait on a coroutine that can only run on the thread we just
        // blocked — a guaranteed timeout and a multi-second UI freeze. A NIF
        // runs on a scheduler thread today; refuse loudly if that ever changes
        // rather than hanging the app.
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Log.w("MobBridge", "synthetic input called on the main thread; refusing")
            return false
        }

        val latch = java.util.concurrent.CountDownLatch(1)
        val ok = java.util.concurrent.atomic.AtomicBoolean(false)

        val job = mainScope.launch {
            try {
                gestureMutex.withLock { ok.set(body(activity)) }
            } catch (e: Throwable) {
                Log.w("MobBridge", "synthetic input failed", e)
                ok.set(false)
            } finally {
                latch.countDown()
            }
        }

        val finished =
            try {
                latch.await(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            } catch (e: InterruptedException) {
                // Letting this propagate would unwind into JNI with a pending
                // exception, and the callers in mob_nif.zig do not
                // ExceptionCheck — the next JNI call on this thread aborts
                // the VM.
                Thread.currentThread().interrupt()
                false
            }

        if (!finished) {
            // Don't leave a gesture running against a view the caller has
            // moved on from; a retry would interleave with it. Cancellation
            // unwinds through `withPointer`, which sends the CANCEL.
            job.cancel()
            return false
        }

        return ok.get()
    }

    // Guarantees the pointer stream is closed. If an exception or a
    // cancellation lands between DOWN and UP, the view tree is left believing
    // a finger is still down, and every later touch in the session is read as
    // a second pointer — silently, since nothing reports it.
    private suspend fun withPointer(
        root: View,
        x: Float,
        y: Float,
        down: Long,
        body: suspend () -> Boolean
    ): Boolean {
        var completed = false
        try {
            val result = body()
            completed = true
            return result
        } finally {
            if (!completed) {
                motion(root, MotionEvent.ACTION_CANCEL, x, y, down, SystemClock.uptimeMillis())
            }
        }
    }

    private fun motion(root: View, action: Int, x: Float, y: Float, down: Long, at: Long): Boolean {
        val event = MotionEvent.obtain(down, at, action, x, y, 0)
        // Without this the event carries SOURCE_UNKNOWN, and the paths that
        // branch on isFromSource(SOURCE_TOUCHSCREEN) — hover, mouse-vs-touch
        // slop — take the wrong one.
        event.source = InputDevice.SOURCE_TOUCHSCREEN

        return try {
            root.dispatchTouchEvent(event)
        } finally {
            event.recycle()
        }
    }

    private fun px(activity: Activity, dp: Float): Float =
        dp * activity.resources.displayMetrics.density

    // Every one of these returns whether the events were actually CONSUMED,
    // not whether they were sent. `dispatchTouchEvent` and `dispatchKeyEvent`
    // already tell us; discarding that and returning a bare `true` would make
    // mob_nif.zig's :dispatch_failed and :no_first_responder unreachable, and
    // a tap into empty space indistinguishable from one that hit a button.

    @JvmStatic
    fun tapXy(x: Float, y: Float): Boolean =
        onMain { activity ->
            val root = activity.window?.decorView
            if (root == null || heldPress != null) {
                false
            } else {
                val cx = px(activity, x)
                val cy = px(activity, y)
                val down = SystemClock.uptimeMillis()

                withPointer(root, cx, cy, down) {
                    val pressed = motion(root, MotionEvent.ACTION_DOWN, cx, cy, down, down)
                    val released =
                        motion(root, MotionEvent.ACTION_UP, cx, cy, down, SystemClock.uptimeMillis())
                    pressed || released
                }
            }
        }

    @JvmStatic
    fun longPressXy(x: Float, y: Float, durationMs: Long): Boolean =
        onMain(durationMs + 3000) { activity ->
            val root = activity.window?.decorView
            if (root == null || heldPress != null) {
                false
            } else {
                val cx = px(activity, x)
                val cy = px(activity, y)
                val down = SystemClock.uptimeMillis()

                withPointer(root, cx, cy, down) {
                    var handled = motion(root, MotionEvent.ACTION_DOWN, cx, cy, down, down)
                    // Hold for real time, reporting the stationary finger, so
                    // the long-press timeout actually elapses on the looper.
                    var now = down
                    while (now - down < durationMs) {
                        delay(50)
                        now = SystemClock.uptimeMillis()
                        handled = motion(root, MotionEvent.ACTION_MOVE, cx, cy, down, now) || handled
                    }
                    motion(root, MotionEvent.ACTION_UP, cx, cy, down, SystemClock.uptimeMillis()) ||
                        handled
                }
            }
        }

    @JvmStatic
    fun swipeXy(x1: Float, y1: Float, x2: Float, y2: Float): Boolean =
        onMain(5000) { activity ->
            val root = activity.window?.decorView
            if (root == null || heldPress != null) {
                false
            } else {
                val sx = px(activity, x1)
                val sy = px(activity, y1)
                val ex = px(activity, x2)
                val ey = px(activity, y2)
                val down = SystemClock.uptimeMillis()
                val steps = 16

                withPointer(root, sx, sy, down) {
                    var handled = motion(root, MotionEvent.ACTION_DOWN, sx, sy, down, down)
                    // Enough intermediate points, spread over real frames, to
                    // clear touch slop and give a fling a velocity to work
                    // with. A DOWN/UP pair with nothing between reads as a tap.
                    for (step in 1..steps) {
                        delay(16)
                        val f = step.toFloat() / steps
                        handled =
                            motion(
                                root,
                                MotionEvent.ACTION_MOVE,
                                sx + (ex - sx) * f,
                                sy + (ey - sy) * f,
                                down,
                                SystemClock.uptimeMillis()
                            ) || handled
                    }
                    motion(root, MotionEvent.ACTION_UP, ex, ey, down, SystemClock.uptimeMillis()) ||
                        handled
                }
            }
        }

    // ── Held press (MOB-380) ─────────────────────────────────────────────────
    //
    // A press that stays down across NIF calls, so a test can hold a finger on
    // a node, look at the app, and only then lift it: press_down_xy,
    // press_move_xy and press_up_xy in Mob.Test. long_press_xy cannot do that,
    // since it holds and releases inside one call.
    //
    // State lives here, touched only on the main thread (every access is
    // inside onMainCode or a mainScope coroutine). The other synthetic
    // gestures refuse while a press is held: their DOWN would restart the view
    // tree's gesture stream under the held finger, and both gestures would be
    // garbage while both reported ok.
    private class HeldPress(val root: View, val down: Long, var x: Float, var y: Float, val token: Long)

    private var heldPress: HeldPress? = null
    private var heldPressToken = 0L

    // Result codes, decoded by mob_nif.zig (pressResult). Keep in sync.
    private const val PRESS_OK = 0
    private const val PRESS_DISPATCH_FAILED = 1
    private const val PRESS_ALREADY_DOWN = 2
    private const val PRESS_NO_WINDOW = 3
    private const val PRESS_NOT_DOWN = 4
    private const val PRESS_WINDOW_GONE = 5
    private const val PRESS_TIMEOUT = 6

    // onMain for calls that need to say more than yes/no. Same threading
    // contract and the same gesture mutex, so a held press can never start in
    // the middle of another gesture's MOVE stream. A false from onMain with an
    // activity present means the UI thread didn't answer in time (another
    // gesture holding the mutex, a busy looper) or the body threw: that is
    // not "no window", and reporting it as one sends a test looking for the
    // wrong problem.
    private fun onMainCode(timeoutMs: Long = 2000, body: suspend (Activity) -> Int): Int {
        if (activityRef?.get() == null) return PRESS_NO_WINDOW
        var code = PRESS_TIMEOUT
        val ran = onMain(timeoutMs) { activity ->
            code = body(activity)
            true
        }
        return if (ran) code else PRESS_TIMEOUT
    }

    /**
     * Puts a finger down at (x, y) dp and leaves it there. A genuine held
     * pointer: Compose's detectTapGestures sees onPress and is still waiting
     * in tryAwaitRelease, on_press_in fires, and a long-press timeout runs
     * on the looper as it would for a real finger.
     *
     * `maxHoldMs` bounds the hold. A test that dies between down and up would
     * otherwise leave the app believing a finger is on the glass for the rest
     * of the session; on expiry the press is CANCELLED (not released), so the
     * app sees an aborted gesture rather than a tap or a long press.
     */
    @JvmStatic
    fun pressDownXy(x: Float, y: Float, maxHoldMs: Long): Int =
        onMainCode { activity ->
            val root = activity.window?.decorView
            when {
                heldPress != null -> PRESS_ALREADY_DOWN
                root == null -> PRESS_NO_WINDOW
                else -> {
                    val cx = px(activity, x)
                    val cy = px(activity, y)
                    val down = SystemClock.uptimeMillis()
                    if (!motion(root, MotionEvent.ACTION_DOWN, cx, cy, down, down)) {
                        // Nothing took the DOWN, so nothing is tracking this
                        // pointer; close the stream rather than hold a finger
                        // that no view will ever see lift.
                        motion(root, MotionEvent.ACTION_CANCEL, cx, cy, down, SystemClock.uptimeMillis())
                        PRESS_DISPATCH_FAILED
                    } else {
                        val token = ++heldPressToken
                        heldPress = HeldPress(root, down, cx, cy, token)
                        mainScope.launch {
                            delay(maxHoldMs)
                            val held = heldPress
                            if (held != null && held.token == token) {
                                Log.w("MobBridge", "held press exceeded ${maxHoldMs}ms; cancelling it")
                                heldPress = null
                                motion(held.root, MotionEvent.ACTION_CANCEL, held.x, held.y, held.down,
                                    SystemClock.uptimeMillis())
                            }
                        }
                        PRESS_OK
                    }
                }
            }
        }

    /** Moves the held finger to (x, y) dp, in steps over real frames so slop can be crossed. */
    @JvmStatic
    fun pressMoveXy(x: Float, y: Float): Int =
        onMainCode(5000) { activity ->
            val held = heldPress
            when {
                held == null -> PRESS_NOT_DOWN
                !held.root.isAttachedToWindow -> {
                    heldPress = null
                    PRESS_WINDOW_GONE
                }
                else -> {
                    val ex = px(activity, x)
                    val ey = px(activity, y)
                    val sx = held.x
                    val sy = held.y
                    val steps = 8
                    for (step in 1..steps) {
                        delay(16)
                        // The max-hold timer runs on this dispatcher too, and
                        // may have cancelled the press between steps.
                        if (heldPress !== held) return@onMainCode PRESS_NOT_DOWN
                        val f = step.toFloat() / steps
                        held.x = sx + (ex - sx) * f
                        held.y = sy + (ey - sy) * f
                        motion(held.root, MotionEvent.ACTION_MOVE, held.x, held.y, held.down,
                            SystemClock.uptimeMillis())
                    }
                    PRESS_OK
                }
            }
        }

    /** Lifts the held finger at (x, y) dp, moving it there first if it is elsewhere. */
    @JvmStatic
    fun pressUpXy(x: Float, y: Float): Int =
        onMainCode { activity ->
            val held = heldPress
            when {
                held == null -> PRESS_NOT_DOWN
                !held.root.isAttachedToWindow -> {
                    heldPress = null
                    PRESS_WINDOW_GONE
                }
                else -> {
                    heldPress = null
                    val ux = px(activity, x)
                    val uy = px(activity, y)
                    if (ux != held.x || uy != held.y) {
                        motion(held.root, MotionEvent.ACTION_MOVE, ux, uy, held.down, SystemClock.uptimeMillis())
                    }
                    motion(held.root, MotionEvent.ACTION_UP, ux, uy, held.down, SystemClock.uptimeMillis())
                    PRESS_OK
                }
            }
        }

    @JvmStatic
    fun typeText(text: String): Boolean =
        onMain { activity ->
            // Key events rather than an InputConnection: Compose's text fields
            // own their own connection, and this is the path a real keyboard
            // takes, so it exercises what the user would.
            if (activity.currentFocus == null) {
                // Nothing focused. Dispatching anyway and returning true is
                // what makes :no_first_responder unreachable.
                false
            } else {
                val events = virtualKeyboard.getEvents(text.toCharArray())
                if (events == null) {
                    // getEvents returns null if ANY character has no key
                    // sequence on the virtual keyboard — non-ASCII, emoji,
                    // accented Latin. The whole string is rejected, so the
                    // call failed; saying otherwise would report a silent
                    // no-op as a success.
                    Log.w("MobBridge", "typeText: no key sequence available (ASCII only)")
                    false
                } else {
                    var handled = false
                    for (event in events) {
                        handled = activity.dispatchKeyEvent(event) || handled
                    }
                    handled
                }
            }
        }

    @JvmStatic
    fun deleteBackward(): Boolean =
        onMain { activity ->
            if (activity.currentFocus == null) false
            else sendKey(activity, KeyEvent.KEYCODE_DEL)
        }

    // `clearText` is deliberately NOT implemented.
    //
    // Two approaches were tried on a physical device and both report success
    // while failing to clear. Backspacing in a loop is dispatched far faster
    // than the text field recomposes, so the events coalesce within a frame —
    // roughly four of two hundred registered. Ctrl+A then delete does not
    // select in a Compose text field either, and removes a single character.
    //
    // A method that returns true having cleared nothing is worse than an
    // absent one: the JNI lookup is a `cacheOptional`, so an absent method
    // leaves the handle null, `Mob.Test.capabilities/1` reports
    // `clear_text: false`, and a call returns `{:error, :not_loaded}`. That is
    // the truth, and an agent can plan around it. It cannot plan around a lie.

    private fun sendKey(activity: Activity, code: Int, meta: Int = 0): Boolean {
        val t = SystemClock.uptimeMillis()
        val pressed =
            activity.dispatchKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0, meta))
        val released =
            activity.dispatchKeyEvent(
                KeyEvent(t, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, code, 0, meta)
            )
        return pressed || released
    }

    private var activityRef: WeakReference<Activity>? = null

    // The application context, from initContext: there is one before any
    // activity, and in a process that never gets one (MOB-638).
    @Volatile private var appContext: Context? = null

    // For calls that need a Context, not a window (storage paths, sensors,
    // the torch, audio routing, USB): they work in a process with no activity.
    private fun anyContext(): Context? = activityRef?.get() ?: appContext

    /**
     * Called from mob_nif.zig via JNI, once per process before the BEAM starts,
     * with the application context — possibly with no activity at all (a
     * background entry point started the process, MOB-638). The OTP runtime
     * is extracted before this by io.mob.plugin.MobRuntime.
     */
    @JvmStatic
    fun initContext(context: Context) {
        appContext = context
        ttsAppContext = context
        // Thread-local and throws off a Looper thread, so it has to be taken
        // here rather than lazily from whichever thread samples first.
        mainHandler.post { mainChoreographer = android.view.Choreographer.getInstance() }
        ensureUsbReceiver(context)
    }

    /** Called from mob_nif.zig via JNI on every activity create — activity-scoped setup. */
    @JvmStatic
    fun init(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    /**
     * Lock the activity to an ActivityInfo.SCREEN_ORIENTATION_* constant
     * (SCREEN_ORIENTATION_UNSPECIFIED = -1 to unlock). Called from
     * mob_nif.zig's nif_device_lock_orientation via the cached orientationLock
     * JMethodID. setRequestedOrientation must run on the UI thread.
     */
    @JvmStatic
    fun orientationLock(orientation: Int) {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            try {
                activity.requestedOrientation = orientation
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Keep the screen on (FLAG_KEEP_SCREEN_ON) while `on != 0`, clear it
     * otherwise. Called from mob_nif.zig's nif_device_keep_awake via the cached
     * keepAwake JMethodID. Window flags must be set on the UI thread. No
     * permission required.
     */
    @JvmStatic
    fun keepAwake(on: Int) {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            if (on != 0) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    /**
     * Called from nif_color_scheme via JNI. Returns "light" or "dark" based on
     * the current night-mode UI configuration: the activity's, else the
     * application's (no activity yet, MOB-638).
     */
    @JvmStatic
    fun getColorScheme(): String {
        val context: Context = activityRef?.get() ?: appContext ?: return "light"
        val nightMode =
            context.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return if (nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) "dark"
        else "light"
    }

    /** Called from nif_exit_app via JNI — backgrounds the app without killing it. */
    @JvmStatic
    fun moveToBack() {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread { activity.moveTaskToBack(true) }
        }
    }

    /**
     * Called from MainActivity.onConfigurationChanged when uiMode flips.
     * Forwards to the BEAM via JNI so Mob.Device :appearance subscribers
     * see {:mob_device, :color_scheme_changed, :light | :dark}.
     */
    @JvmStatic
    fun notifyColorSchemeChanged(scheme: String) {
        nativeNotifyColorScheme(scheme)
    }

    /** JNI bridge — implemented in beam_jni.c. */
    @JvmStatic external fun nativeNotifyColorScheme(scheme: String)

    /**
     * The window's folds and whether it fills the default display, from
     * MobFold.kt (MOB-635); beam_jni.c hands them to mob's
     * mob_notify_window_layout. `folds` is mobFoldInts's array; the window's
     * size in pixels is what mob clips the fold's band to (MOB-636).
     */
    @JvmStatic external fun nativeNotifyWindowLayout(
        folds: IntArray,
        density: Double,
        fillsDisplay: Boolean,
        windowWidth: Int,
        windowHeight: Int,
    )

    /** A hinge-angle sensor reading in degrees, from MobFold.kt (MOB-635). */
    @JvmStatic external fun nativeNotifyHingeAngle(degrees: Double)

    /**
     * The window's active division from mob's mob_active_division (MOB-636):
     * x, y, width, height in window dp, or null while none is active.
     */
    @JvmStatic external fun nativeActiveDivision(): DoubleArray?

    // ── Native frame timing (Mob.RenderStats.native_*) ───────────────────────
    //
    // `Mob.RenderStats` can already time the BEAM half of a render. It cannot
    // see the native half: `set_root_us` closes when `setRootJson` returns, and
    // this function returns as soon as it has written `_rootState` — every bit
    // of Compose's work happens after that. On a dense screen that unseen half
    // is most of the cost, which is exactly the half MOB-129 and MOB-146 argue
    // about.
    //
    // Same JSON shape as the iOS implementation, so `Mob.RenderStats` needs no
    // per-platform parsing.

    private const val RENDER_STAT_SAMPLES = 240

    private class FrameSample(val applyUs: Double, val seq: Long, val transition: String)

    private val renderStatSlots = arrayOfNulls<FrameSample>(RENDER_STAT_SAMPLES)

    // Counts every sample ever recorded, not just the retained ones, so a
    // reader can tell "240 samples, that is all there were" from "240 samples,
    // and 5000 more scrolled past" — the difference decides whether a
    // percentile over this window means anything.
    private var renderStatSeq = 0L

    // Cached rather than fetched per sample. `Choreographer.getInstance()` is
    // thread-local and throws off a Looper thread, so it is captured on the
    // main thread at init; `postFrameCallback` itself is internally locked and
    // safe to call from the NIF thread.
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    @Volatile private var mainChoreographer: android.view.Choreographer? = null
    private val renderStatLock = Any()

    // Read on every setRootJson, written from a NIF thread. @Volatile rather
    // than lock-guarded so the disabled path — the overwhelmingly common one —
    // costs a field read and nothing else.
    @Volatile private var renderStatsOn = false

    @JvmStatic
    fun renderStatsEnable(on: Boolean): Boolean {
        // Clear when ENABLING only. Clearing on disable as well would destroy
        // the window the caller is about to read: `native_disable/0` documents
        // that recorded samples stay readable, and the natural shape is
        // enable, drive, disable, read.
        if (on) {
            synchronized(renderStatLock) {
                java.util.Arrays.fill(renderStatSlots, null)
                renderStatSeq = 0L
            }
        }
        renderStatsOn = on
        return true
    }

    @JvmStatic
    fun renderStats(): String {
        val (samples, recorded) =
            synchronized(renderStatLock) {
                Pair(renderStatSlots.filterNotNull().sortedByDescending { it.seq }, renderStatSeq)
            }

        val dropped = if (recorded > RENDER_STAT_SAMPLES) recorded - RENDER_STAT_SAMPLES else 0L
        val out = StringBuilder(64 + samples.size * 64)
        out.append("{\"enabled\":").append(renderStatsOn)
            .append(",\"recorded\":").append(recorded)
            .append(",\"dropped\":").append(dropped)
            .append(",\"samples\":[")
        samples.forEachIndexed { i, sample ->
            if (i > 0) out.append(',')
            out.append("{\"apply_us\":").append(sample.applyUs)
                .append(",\"transition\":\"").append(jsonEscape(sample.transition))
                .append("\",\"seq\":").append(sample.seq).append('}')
        }
        return out.append("]}").toString()
    }

    // `transition` is not a closed vocabulary at the boundary: nif_set_transition
    // takes any atom up to 15 chars verbatim, and Mob.Sender types it as
    // `atom()`. One containing a quote would emit invalid JSON and cost the
    // reader the whole window rather than the one sample. iOS gets this for
    // free by building its payload through NSJSONSerialization.
    private fun jsonEscape(value: String): String {
        val out = StringBuilder(value.length + 8)
        for (c in value) {
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c < ' ' -> out.append(String.format("\\u%04x", c.code))
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    private fun recordFrameSample(applyUs: Double, transition: String) {
        synchronized(renderStatLock) {
            renderStatSlots[(renderStatSeq % RENDER_STAT_SAMPLES).toInt()] =
                FrameSample(applyUs, renderStatSeq, transition)
            renderStatSeq++
        }
    }

    // Brackets from the state write to the end of the frame that renders it.
    //
    // The closing bracket is the hard part, and getting it wrong fails silently
    // with a plausible number. Two rejected options, recorded so nobody
    // re-derives them:
    //
    //   * A `MessageQueue.IdleHandler` is the literal analogue of the
    //     `CFRunLoopObserver(.beforeWaiting)` iOS uses. It is wrong here.
    //     Compose requests its frame through `Choreographer`, and a vsync
    //     callback arrives asynchronously rather than sitting in the queue, so
    //     between the request and the vsync the queue is genuinely empty. The
    //     handler fires there, before any of the work being measured, and
    //     reports the cost of a field write.
    //   * Posting a plain `Runnable` and registering from inside it. Same flaw
    //     for a different reason: `ViewRootImpl.scheduleTraversals` installs a
    //     sync barrier that blocks non-async messages until `doTraversal`
    //     runs. With a traversal already pending — the steady state on a busy
    //     screen, which is exactly when these measurements are taken — that
    //     post is held while Compose recomposes at frame V, so it registers
    //     for V+1 and the sample absorbs a whole extra frame. Choreographer's
    //     own vsync messages are async and sail past the barrier, which is why
    //     registering directly from this thread does not have the problem.
    //
    // So: register the frame callback straight from the calling thread.
    // `postFrameCallback` fires at the START of the next frame, before Compose
    // recomposes and before the traversal that measures, lays out and draws. A
    // message posted from inside that callback cannot run until the traversal
    // has finished, because the traversal is synchronous on that thread. That
    // post is the closing bracket.
    //
    // Biases worth knowing before trusting a tail figure, all upward:
    //
    //   * If Compose lands the recomposition in a later frame than the one we
    //     attach to, this under-reports; an animated navigation spans several
    //     frames while this measures only the first, which is the one carrying
    //     the composition cost.
    //   * A burst of `setRootJson` calls arms several brackets that all close
    //     on the SAME frame, so each attributes the cost of rendering the last
    //     tree to a tree that was superseded and never composed. Over-counting
    //     rather than losing samples, which is the safer direction for a
    //     measurement whose purpose is to justify work. iOS behaves the same.
    private fun measureApply(startNanos: Long, transition: String) {
        val choreographer = mainChoreographer ?: return
        choreographer.postFrameCallback {
            mainHandler.post {
                recordFrameSample((System.nanoTime() - startNanos) / 1000.0, transition)
            }
        }
    }

    // A navigation is not rendered on the frame after its state write.
    // MainActivity's MobNavHost holds the outgoing tree for that frame while it
    // copies the window, and only then lets the incoming tree compose: a
    // bracket armed in setRootJson would close after the held frame and report
    // the cost of a copy, not of building the screen. That is the artifact the
    // MOB-146 decision record warns about (navigation timed cheaper than a
    // re-render of the same tree).
    //
    // So a navigation's sample is parked here, and armed by MobNavHost at the
    // moment it lets the incoming tree compose, on the main thread: the frame
    // callback then lands on the frame that builds it, and the post from
    // inside closes after that frame's traversal, exactly as for a re-render.
    // The bracket opens there too, so `apply_us` stays what MOB-146 measured
    // (the incoming build) and the window copy is not in it; MobNavHost logs
    // each copy's duration under the `MobNav` tag instead.
    //
    // A navigation superseded before it composed (a second one inside the
    // copy) records no sample: its tree is never built.
    private class PendingNav(val navKey: Int, val transition: String)

    // Set on the NIF thread, taken on the main thread. A compare-and-set, so a
    // navigation parked between the read and the clear is not wiped.
    private val pendingNav = java.util.concurrent.atomic.AtomicReference<PendingNav?>(null)

    @JvmStatic
    fun navigationComposing(navKey: Int) {
        val pending = pendingNav.get() ?: return
        if (pending.navKey != navKey || !pendingNav.compareAndSet(pending, null)) return
        measureApply(System.nanoTime(), pending.transition)
    }

    /** Called from mob_nif.c's nif_set_root — updates Compose state. */
    @JvmStatic
    fun setRootJson(json: String, transition: String) {
        // Navigation transitions mean a genuinely different screen — old list state
        // is no longer relevant and would scroll the wrong list to a stale position.
        val newKey = if (transition != "none") {
            // Bump the frame generation BEFORE the clears, not after. Both run
            // on the NIF thread while the Compose main thread may be midway
            // through a layout pass, so an outgoing onGloballyPositioned that
            // landed between the clear and the bump would still be accepted and
            // would survive as a stale entry.
            //
            // Ordering alone does NOT close that race, and it is important not
            // to believe it does: the gate in recordElementFrame is a
            // check-then-act across two objects, so a tracker can read a
            // generation that is still current, lose the thread, and have this
            // block run before its write lands. What closes it is that both
            // sides take frameLock, which is why the bump and the clear are
            // inside it here. Removing the lock and keeping this ordering
            // reintroduces the bug.
            //
            // It also has to precede the _rootState write below, and does:
            // composition of the incoming tree is what that write schedules, so
            // the incoming trackers capture the counter only after it moved.
            synchronized(frameLock) {
                frameGeneration++
                elementFramesById.clear()
            }
            synchronized(lazyListStates) { lazyListStates.clear() }
            scrollHandlesById.clear()
            _rootState.value.navKey + 1
        } else {
            _rootState.value.navKey
        }
        // Taken AFTER the parse, deliberately. `set_root_us` on the BEAM side
        // already spans this call, parse included, because setRootJson runs
        // synchronously from the NIF — so measuring the parse here too would
        // double-count it against anyone adding the two windows together. iOS
        // has the same boundary for a different reason: its node arrives
        // already parsed.
        val measuring = renderStatsOn
        val parsed = MobJson.parseNode(json)

        // System.nanoTime rather than elapsedRealtimeNanos: the latter counts
        // deep sleep, so a run spanning a screen-off yields a sample of
        // minutes. iOS's CACurrentMediaTime does not count sleep either.
        val startNanos = if (measuring) System.nanoTime() else 0L

        // A re-render keeps the transition of the navigation it follows: see
        // RootState.transition.
        val navTransition = if (transition != "none") transition else _rootState.value.transition
        _rootState.value = RootState(newKey, navTransition, parsed, _rootState.value.epoch + 1)

        if (measuring) {
            if (transition != "none") pendingNav.set(PendingNav(newKey, transition))
            else measureApply(startNanos, transition)
        }
    }

    /** Called from Compose onClick — routes tap back to BEAM via C. */
    @JvmStatic
    external fun nativeSendTap(handle: Int)

    /**
     * The tap of a node that also declares `on_press_in` / `on_press_out`
     * (MOB-380). Such a node re-renders between the finger's down and up (the
     * press itself usually changes the screen), so the lift fires a handle from
     * the render before. This sender accepts it when the slot still holds the
     * same pid and tag; [nativeSendTap] stays generation-strict so a stale
     * positional tag (Mob.List's `{:select, id, index}`) is dropped rather than
     * delivered to a row that moved. Pick one with [sendTapFor].
     */
    @JvmStatic
    external fun nativeSendPressTap(handle: Int)

    /** Sends a tap through [nativeSendPressTap] for a press node, else [nativeSendTap]. */
    fun sendTapFor(handle: Int, pressNode: Boolean) {
        if (pressNode) nativeSendPressTap(handle) else nativeSendTap(handle)
    }

    /**
     * Routes a sheet dismissal back to BEAM as `{:dismiss, tag}`.
     *
     * Deliberately separate from [nativeSendTap]: `Mob.UI.sheet/2` documents
     * `:on_dismiss` as `{:dismiss, tag}` and iOS delivers that, so sending a
     * tap here produced a message no screen written to the contract matches
     * (MOB-104). Must stay declared on MobBridge — the JNI symbol is
     * `Java_<pkg>_MobBridge_nativeSendDismiss` and resolution is by declaring
     * class, not by call site.
     */
    @JvmStatic
    external fun nativeSendDismiss(handle: Int)

    /**
     * `on_long_press` / `on_double_tap`. The native senders existed all along;
     * what was missing was any Kotlin path to them, so these two were
     * registered by the renderer, carried in the JSON, and silently never fired
     * (MOB-138).
     */
    @JvmStatic
    external fun nativeSendLongPress(handle: Int)

    @JvmStatic
    external fun nativeSendDoubleTap(handle: Int)

    /**
     * `on_press_in` / `on_press_out` (MOB-380). Begin resolves both handles
     * at touch-down (pass -1 for one the node doesn't declare), snapshots the
     * press_out routing and then sends `{:press_in, tag}`; when both are
     * declared and either can't be resolved, neither is sent. It returns a
     * token for End, or -1 when there is no press_out to deliver. End sends
     * `{:press_out, tag}` from the snapshot, once, so a re-render between the
     * two (the press itself usually causes one) can't strand the press_out on
     * a stale handle.
     */
    @JvmStatic
    external fun nativePressBegin(pressInHandle: Int, pressOutHandle: Int): Int

    @JvmStatic
    external fun nativePressEnd(token: Int)

    /**
     * `on_touch` (MOB-518), one pointer at a time. Down resolves the node's
     * handle, copies its routing natively, sends `{:touch, tag, %{phase:
     * :down}}` and returns a token (-1 when nothing was sent). Move and End
     * send from that copy, so the rest of the pointer's stream survives the
     * re-render its down usually causes; Move is dropped natively unless the
     * pointer's move throttle lets it through (`moveThrottleMs` < 0: moves
     * off), and End sends `:up` or `:cancel` once. Positions and sizes are dp,
     * `ts` the pointer change's `uptimeMillis`.
     */
    @JvmStatic
    external fun nativeTouchDown(
        handle: Int, pointerId: Long, x: Double, y: Double, w: Double, h: Double, ts: Long,
        moveThrottleMs: Int, moveDelta: Double,
    ): Int

    @JvmStatic
    external fun nativeTouchMove(token: Int, x: Double, y: Double, w: Double, h: Double, ts: Long)

    @JvmStatic
    external fun nativeTouchEnd(
        token: Int, cancelled: Boolean, x: Double, y: Double, w: Double, h: Double, ts: Long,
    )

    /**
     * Swipe. `nativeSendSwipe` carries the direction so a single handler can
     * branch on it; the four fixed-direction senders exist because iOS fires
     * both — a node may declare `on_swipe` and `on_swipe_left` at once and
     * expects each to arrive.
     */
    @JvmStatic
    external fun nativeSendSwipe(handle: Int, direction: String)

    @JvmStatic
    external fun nativeSendSwipeLeft(handle: Int)

    @JvmStatic
    external fun nativeSendSwipeRight(handle: Int)

    @JvmStatic
    external fun nativeSendSwipeUp(handle: Int)

    @JvmStatic
    external fun nativeSendSwipeDown(handle: Int)

    /**
     * Scroll. Throttling and delta-thresholding happen native-side in
     * mob_send_scroll, so Kotlin forwards every sample it observes.
     *
     * Per-handler options are honoured. `Mob.Renderer` serialises them into
     * sibling `scroll_config` / `drag_config` props, the composition reads them
     * and calls `mob_set_throttle_config`, and native applies them to the table
     * being built (MOB-134). An app asking for `throttle: 100, delta: 8` gets
     * exactly that; the built-in defaults (33ms/1.0 scroll, 16ms/1.0 drag)
     * apply only where a handler asked for nothing.
     *
     * `debounce` / `leading` / `trailing` are accepted and stored but not yet
     * acted on by either platform.
     */
    @JvmStatic
    external fun nativeSendScroll(handle: Int, x: Double, y: Double, dx: Double, dy: Double,
                                  vx: Double, vy: Double, phase: String)

    @JvmStatic
    external fun nativeSendScrollBegan(handle: Int)

    @JvmStatic
    external fun nativeSendScrollEnded(handle: Int)

    @JvmStatic
    external fun nativeSendScrollSettled(handle: Int)

    @JvmStatic
    external fun nativeSendTopReached(handle: Int)

    @JvmStatic
    external fun nativeSendScrolledPast(handle: Int)

    /**
     * Per-handle throttle/debounce config for a high-frequency event.
     *
     * Must be re-sent on every render. `clear_taps` runs at the top of each
     * frame and zeroes the per-handle throttle state — throttle_ms,
     * delta_threshold, last_emit_ns, seq — because table slots are reused
     * across renders. A config sent once would survive exactly one frame.
     */
    @JvmStatic
    external fun nativeSetThrottleConfig(handle: Int, throttleMs: Int, debounceMs: Int,
                                         deltaThreshold: Double, leading: Int, trailing: Int)

    /**
     * Drag, for `:canvas`. Coordinates are dp, matching the canvas's own
     * coordinate space (width/height props are dp) and iOS's points — Compose
     * hands the gesture raw pixels, so the caller converts before this point.
     */
    @JvmStatic
    external fun nativeSendDrag(handle: Int, x: Double, y: Double, dx: Double, dy: Double,
                                phase: String)

    /** Called from Compose onChange — routes change value back to BEAM via C. */
    @JvmStatic
    external fun nativeSendChangeStr(handle: Int, value: String)
    @JvmStatic
    external fun nativeSendChangeBool(handle: Int, value: Boolean)
    @JvmStatic
    external fun nativeSendChangeFloat(handle: Int, value: Float)

    @JvmStatic external fun nativeSendFocus(handle: Int)
    @JvmStatic external fun nativeSendBlur(handle: Int)
    @JvmStatic external fun nativeSendSubmit(handle: Int)

    /** Called from BackHandler in MainActivity when the system back gesture fires. */
    @JvmStatic external fun nativeHandleBack()

    // ── Native delivery stubs — implemented in beam_jni.c ────────────────────
    @JvmStatic external fun nativeDeliverAtom2(pid: Long, a1: String, a2: String)
    @JvmStatic external fun nativeDeliverAtom3(pid: Long, a1: String, a2: String, a3: String)
    @JvmStatic external fun nativeDeliverMotion(pid: Long, ax: Double, ay: Double, az: Double,
                                                  gx: Double, gy: Double, gz: Double, ts: Long)
    @JvmStatic external fun nativeDeliverMotionMag(pid: Long, ax: Double, ay: Double, az: Double,
                                                  gx: Double, gy: Double, gz: Double,
                                                  mx: Double, my: Double, mz: Double,
                                                  heading: Double, ts: Long)
    @JvmStatic external fun nativeDeliverFileResult(pid: Long, event: String, sub: String, json: String?)
    @JvmStatic external fun nativeDeliverPushToken(pid: Long, token: String)
    @JvmStatic external fun nativeDeliverNotification(pid: Long, json: String)
    @JvmStatic external fun nativeDeliverLink(url: String)
    @JvmStatic external fun nativeDeliverWebViewMessage(pid: Long, json: String)
    @JvmStatic external fun nativeDeliverWebViewBlocked(pid: Long, url: String)
    @JvmStatic external fun nativeDeliverAlertAction(action: String)

    // ── Pending callback PIDs ──────────────────────────────────────────────
    var pendingFilesPid:       Long = 0

    // ── Permissions ────────────────────────────────────────────────────────
    // One system request at a time, each answered to its own pid: see
    // MobPermissionQueue. Touched on the main thread only.
    private val permissionQueue = MobPermissionQueue(
        isGranted = { perm ->
            val activity = activityRef?.get()
            activity != null &&
                ContextCompat.checkSelfPermission(activity, perm) == PackageManager.PERMISSION_GRANTED
        },
        // Returning false answers :denied and moves the queue on. Don't launch
        // where no result would come back: never from a finishing or
        // destroyed activity (its result is dropped), and never with nothing
        // to ask — below API 33 androidx drops POST_NOTIFICATIONS and returns
        // without any callback when that leaves the request empty.
        launch = { perms, requestCode ->
            val activity = activityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
            val askable = perms.any {
                android.os.Build.VERSION.SDK_INT >= 33 || it != android.Manifest.permission.POST_NOTIFICATIONS
            }
            if (activity != null && askable) ActivityCompat.requestPermissions(activity, perms, requestCode)
            activity != null && askable
        },
        deliver = { pid, cap, granted ->
            nativeDeliverAtom3(pid, "permission", cap, if (granted) "granted" else "denied")
        },
    )

    @JvmStatic
    fun request_permission(pid: Long, cap: String) {
        mainHandler.post {
            val perms = when (cap) {
                "camera"        -> arrayOf(android.Manifest.permission.CAMERA)
                "microphone"    -> arrayOf(android.Manifest.permission.RECORD_AUDIO)
                "photo_library" -> if (android.os.Build.VERSION.SDK_INT >= 33)
                    arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO)
                else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                "notifications" -> if (android.os.Build.VERSION.SDK_INT >= 33)
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS)
                else { nativeDeliverAtom3(pid, "permission", "notifications", "granted"); return@post }
                // Fall through to a plugin-supplied capability (e.g. mob_location
                // once :location leaves core). Unknown -> denied.
                else -> io.mob.plugin.MobPluginBootstrap.permissionsFor(cap)
                    ?: run { nativeDeliverAtom3(pid, "permission", cap, "denied"); return@post }
            }
            permissionQueue.request(pid, cap, perms)
        }
    }

    /** Called from MainActivity.onRequestPermissionsResult (main thread). */
    @JvmStatic
    fun onPermissionResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        permissionQueue.onResult(requestCode, permissions, grantResults)
    }

    // ── File picker ───────────────────────────────────────────────────────
    @JvmStatic
    fun files_pick(pid: Long, typesJson: String) {
        pendingFilesPid = pid
        activityRef?.get()?.let { (it as? MainActivity)?.launchFilePicker() }
            ?: nativeDeliverAtom2(pid, "files", "cancelled")
    }

    @JvmStatic
    fun handleFilesResult(uris: List<Uri>) {
        val pid = pendingFilesPid
        if (uris.isEmpty()) {
            nativeDeliverAtom2(pid, "files", "cancelled")
            return
        }
        val activity = activityRef?.get() ?: run {
            nativeDeliverAtom2(pid, "files", "cancelled")
            return
        }
        Thread {
            val copied = mutableListOf<File>()
            try {
                val items = org.json.JSONArray()
                uris.forEachIndexed { i, uri ->
                    val name = activity.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        val column = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
                    } ?: "file_$i"
                    // Document IDs can contain a whole path; never use one as a cache
                    // filename. Keep a plain extension so the path still says its type.
                    val ext = name.substringAfterLast('.', "")
                        .takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }
                    val tmp = File.createTempFile("mob_file_", if (ext != null) ".$ext" else ".tmp", activity.cacheDir)
                    copied.add(tmp)
                    val input = activity.contentResolver.openInputStream(uri)
                        ?: throw java.io.IOException("The selected file could not be opened")
                    input.use { source -> tmp.outputStream().use { source.copyTo(it) } }
                    val mime = activity.contentResolver.getType(uri) ?: "application/octet-stream"
                    items.put(
                        org.json.JSONObject()
                            .put("path", tmp.absolutePath)
                            .put("name", name)
                            .put("mime", mime)
                            .put("size", tmp.length()),
                    )
                }
                val json = items.toString()
                nativeDeliverFileResult(pid, "files", "picked", json)
            } catch (e: Exception) {
                copied.forEach { it.delete() }
                nativeDeliverAtom2(pid, "files", "cancelled")
            }
        }.start()
    }

    // ── Audio recording ───────────────────────────────────────────────────
    private var audioRecorder: MediaRecorder? = null
    private var audioPath: String? = null
    private var audioStartMs: Long = 0
    private var audioPid: Long = 0

    @JvmStatic
    fun audio_start_recording(pid: Long, optsJson: String) {
        audioPid = pid
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            try {
                val tmp = File(activity.cacheDir, "mob_audio_${System.currentTimeMillis()}.m4a")
                audioPath = tmp.absolutePath
                audioStartMs = SystemClock.elapsedRealtime()
                val rec = if (android.os.Build.VERSION.SDK_INT >= 31)
                    MediaRecorder(activity)
                else @Suppress("DEPRECATION") MediaRecorder()
                rec.setAudioSource(MediaRecorder.AudioSource.MIC)
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                rec.setOutputFile(audioPath)
                rec.prepare()
                rec.start()
                audioRecorder = rec
            } catch (e: Exception) {
                nativeDeliverAtom3(pid, "audio", "error", "setup_failed")
            }
        }
    }

    @JvmStatic
    fun audio_stop_recording() {
        val rec = audioRecorder ?: return
        val pid = audioPid
        val path = audioPath ?: return
        val duration = (SystemClock.elapsedRealtime() - audioStartMs) / 1000.0
        audioRecorder = null
        try {
            rec.stop()
            rec.release()
            val json = """[{"path":"$path","duration":$duration}]"""
            nativeDeliverFileResult(pid, "audio", "recorded", json)
        } catch (e: Exception) {
            nativeDeliverAtom3(pid, "audio", "error", "stop_failed")
        }
    }

    // ── Audio input metering (mic level probe, no recording kept) ──────────
    // Pairs with Mob.Audio.start_input_metering/input_level/stop_input_metering
    // and the zig NIF (mob). MediaRecorder to a throwaway file with getMaxAmplitude
    // as the level; the NIF converts amplitude (0..32767, -1 = not metering) to dBFS.
    private var meterRecorder: MediaRecorder? = null
    private var meterPath: String? = null

    @JvmStatic
    fun audio_start_input_metering() {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            try {
                val tmp = File(activity.cacheDir, "mob_meter_${System.currentTimeMillis()}.m4a")
                meterPath = tmp.absolutePath
                val rec = if (android.os.Build.VERSION.SDK_INT >= 31)
                    MediaRecorder(activity)
                else @Suppress("DEPRECATION") MediaRecorder()
                rec.setAudioSource(MediaRecorder.AudioSource.MIC)
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                rec.setOutputFile(meterPath)
                rec.prepare()
                rec.start()
                meterRecorder = rec
            } catch (e: Exception) {
                meterRecorder = null
            }
        }
    }

    @JvmStatic
    fun audio_input_level(): Int {
        val rec = meterRecorder ?: return -1
        return try { rec.maxAmplitude } catch (e: Exception) { -1 }
    }

    @JvmStatic
    fun audio_stop_input_metering() {
        val rec = meterRecorder ?: return
        meterRecorder = null
        try {
            rec.stop()
            rec.release()
        } catch (e: Exception) {
        }
        meterPath?.let { runCatching { File(it).delete() } }
        meterPath = null
    }

    // ── Audio playback ─────────────────────────────────────────────────────
    private var audioPlayer: MediaPlayer? = null
    private var playbackPid: Long = 0
    private var playbackPath: String? = null

    @JvmStatic
    fun audio_play(pid: Long, path: String, optsJson: String) {
        playbackPid  = pid
        playbackPath = path
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            try {
                audioPlayer?.release()
                audioPlayer = null
                val opts = org.json.JSONObject(optsJson)
                val loop   = opts.optBoolean("loop", false)
                val volume = opts.optDouble("volume", 1.0).toFloat()
                val player = MediaPlayer()
                player.setDataSource(path)
                player.isLooping = loop
                player.setVolume(volume, volume)
                player.setOnCompletionListener {
                    val p = playbackPid
                    val pp = playbackPath ?: ""
                    audioPlayer = null
                    playbackPath = null
                    val json = """[{"path":"$pp"}]"""
                    nativeDeliverFileResult(p, "audio", "playback_finished", json)
                }
                player.setOnErrorListener { _, _, _ ->
                    val p = playbackPid
                    audioPlayer = null
                    playbackPath = null
                    nativeDeliverAtom3(p, "audio", "playback_error", "player_error")
                    true
                }
                player.prepare()
                player.start()
                audioPlayer = player
            } catch (e: Exception) {
                nativeDeliverAtom3(pid, "audio", "playback_error", "setup_failed")
            }
        }
    }

    // ── Scheduled audio playback (sample-accurate sync) ───────────────────
    //
    // Schedules `path` to start at absolute local wall-clock time `atWallMs`
    // (in `System.currentTimeMillis()` terms). Each scheduled note runs on
    // a dedicated audio-priority thread that sleeps until just before the
    // target moment, busy-waits the final ~3 ms for precise wakeup, then
    // writes the entire WAV to a freshly-built AudioTrack in STATIC mode
    // and calls play(). The audio hardware clock then fires the samples
    // at its sample rate.
    //
    // Per-device calibration: `AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER`
    // gives the device's native low-latency buffer hint; we subtract that
    // converted-to-ms from the target as our best estimate of end-to-end
    // output latency. Pro-audio capable devices report tiny values
    // (~2 ms); budget devices report larger (~20–40 ms).
    private val scheduledTracks = mutableListOf<AudioTrack>()
    private var cachedOutputLatencyMs: Long = -1L

    // WAV-header cache. Re-parsing the chunk walker each call costs
    // ~5–10 ms. Cache the format/offset record (small) — NOT the PCM
    // bytes, which can be tens of MB per stem. Streaming reads happen
    // from disk via RandomAccessFile inside the audio thread.
    private val wavCache = java.util.concurrent.ConcurrentHashMap<String, WavInfo>()

    // Pre-warm flag: at the first audio_play_at we play a brief silent
    // buffer so the audio HAL is hot before the first real note hits.
    // Without this the first note inherits cold-start latency.
    private var audioWarmedUp = false

    private fun warmUpAudio() {
        if (audioWarmedUp) return
        audioWarmedUp = true
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                44100, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
            )
            val warm = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(44100)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            val silence = ByteArray(minBuf)
            warm.write(silence, 0, silence.size)
            warm.setVolume(0f)
            warm.play()
            android.os.Handler(anyContext()?.mainLooper ?: return).postDelayed({
                try { warm.stop(); warm.release() } catch (_: Exception) {}
            }, 200)
        } catch (_: Exception) {}
    }

    private fun outputLatencyMs(): Long {
        if (cachedOutputLatencyMs >= 0) return cachedOutputLatencyMs
        val activity: Context = anyContext() ?: return 0L
        val am = activity.getSystemService(Activity.AUDIO_SERVICE) as? AudioManager
        val frames = am?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 1024
        val rate = am?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 44100
        cachedOutputLatencyMs = (frames * 1000L) / rate
        Log.i("MobBridge", "audio output latency: ${cachedOutputLatencyMs}ms (frames=$frames rate=$rate)")
        return cachedOutputLatencyMs
    }

    // Minimal WAV chunk walker. Handles the canonical RIFF/WAVE format with
    // any number of intermediate chunks (LIST, INFO, etc.) between `fmt ` and
    // `data`. Returns the raw PCM data + sample rate + channel count, or null
    // if the file isn't a 16-bit PCM WAV.
    // WAV header info — the bare minimum needed to open an AudioTrack
    // and seek to the PCM data. We deliberately do NOT keep the PCM
    // bytes in memory; for multi-MB stems that'd be wasteful. Instead
    // we cache this little record and stream from disk at play time.
    private data class WavInfo(
        val sampleRate: Int,
        val channels: Int,
        val dataOffset: Long,
        val dataLength: Long,
    )

    private fun decodeWavHeader(path: String): WavInfo? {
        val file = java.io.File(path)
        if (!file.exists()) return null

        val raf = java.io.RandomAccessFile(file, "r")
        try {
            val riff = ByteArray(12)
            if (raf.read(riff) < 12) return null
            if (String(riff, 0, 4) != "RIFF") return null
            if (String(riff, 8, 4) != "WAVE") return null

            var sampleRate = 0
            var channels = 0
            var bitsPerSample = 0

            while (raf.filePointer < file.length() - 8) {
                val hdr = ByteArray(8)
                if (raf.read(hdr) < 8) return null
                val tag = String(hdr, 0, 4)
                val sz = ((hdr[4].toInt() and 0xff)) or
                    ((hdr[5].toInt() and 0xff) shl 8) or
                    ((hdr[6].toInt() and 0xff) shl 16) or
                    ((hdr[7].toInt() and 0xff) shl 24)

                when (tag) {
                    "fmt " -> {
                        val fmt = ByteArray(sz)
                        if (raf.read(fmt) < sz) return null
                        channels = (fmt[2].toInt() and 0xff) or
                            ((fmt[3].toInt() and 0xff) shl 8)
                        sampleRate = ((fmt[4].toInt() and 0xff)) or
                            ((fmt[5].toInt() and 0xff) shl 8) or
                            ((fmt[6].toInt() and 0xff) shl 16) or
                            ((fmt[7].toInt() and 0xff) shl 24)
                        bitsPerSample = (fmt[14].toInt() and 0xff) or
                            ((fmt[15].toInt() and 0xff) shl 8)
                    }
                    "data" -> {
                        if (bitsPerSample != 16 || channels !in 1..2) return null
                        return WavInfo(sampleRate, channels, raf.filePointer, sz.toLong())
                    }
                    else -> raf.seek(raf.filePointer + sz)
                }
            }
            return null
        } finally {
            raf.close()
        }
    }

    @JvmStatic
    fun audio_play_at(pid: Long, path: String, optsJson: String, atWallMsStr: String) {
        val atWallMs = atWallMsStr.toLongOrNull() ?: return

        // One background thread per scheduled note. The thread sleeps
        // until the target moment (minus the device's measured output
        // latency), then writes the entire audio buffer to a freshly
        // created AudioTrack. The audio hardware clock then fires the
        // samples at its sample rate, giving us sub-buffer-tick accuracy
        // from the moment the write completes.
        //
        // Why not stream silence ahead of time on the audio thread? Mid-
        // range Android devices struggle when many AudioTracks are
        // simultaneously feeding silence chunks — buffer-underrun
        // glitches result. This "sleep, then write the audio in one shot"
        // approach trades ~10–20 ms of scheduler jitter on each note's
        // start for clean playback. For multi-device sync within a single
        // device class (e.g. two Motos), they share the same jitter
        // distribution and still line up.
        warmUpAudio()

        Thread {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO)
            var track: AudioTrack? = null
            var raf: java.io.RandomAccessFile? = null
            try {
                val opts = org.json.JSONObject(optsJson)
                val volume = opts.optDouble("volume", 1.0).toFloat()

                val info = wavCache.getOrPut(path) {
                    decodeWavHeader(path) ?: run {
                        Log.w("MobBridge", "audio_play_at: cannot decode $path")
                        return@Thread
                    }
                }

                // Coarse sleep + fine busy-wait. Thread.sleep accuracy is
                // ~5–10 ms even at audio priority — enough to be audible.
                // Sleep until ~3 ms before target, then spin to hit the
                // exact moment.
                val target = atWallMs - outputLatencyMs()
                val coarseSleep = target - System.currentTimeMillis() - 3L
                if (coarseSleep > 0) Thread.sleep(coarseSleep)
                while (System.currentTimeMillis() < target) {
                    // Busy-wait the final ~3 ms.
                }

                val channelMask = if (info.channels == 1) {
                    AudioFormat.CHANNEL_OUT_MONO
                } else {
                    AudioFormat.CHANNEL_OUT_STEREO
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    info.sampleRate, channelMask, AudioFormat.ENCODING_PCM_16BIT,
                )
                // ~160 ms of headroom in the track buffer. STREAM mode
                // lets the feeder loop write() block naturally when the
                // buffer is full — no manual chunking math needed.
                val bufferSize = minBuf * 16

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(info.sampleRate)
                            .setChannelMask(channelMask)
                            .build(),
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.setVolume(volume)
                track.play()
                synchronized(scheduledTracks) { scheduledTracks.add(track) }

                // Stream PCM from disk in 64 KB chunks. `write()` blocks
                // when the track's internal buffer is full, which is
                // exactly the backpressure we want — the audio hardware
                // drains at its sample rate, the feeder writes only as
                // fast as the device consumes.
                raf = java.io.RandomAccessFile(path, "r")
                raf.seek(info.dataOffset)
                val chunk = ByteArray(64 * 1024)
                var remaining = info.dataLength
                while (remaining > 0) {
                    val toRead = minOf(chunk.size.toLong(), remaining).toInt()
                    val read = raf.read(chunk, 0, toRead)
                    if (read <= 0) break
                    val written = track.write(chunk, 0, read)
                    if (written <= 0) break
                    remaining -= written
                }
            } catch (e: Exception) {
                Log.e("MobBridge", "audio_play_at failed: ${e.message}", e)
            } finally {
                try { raf?.close() } catch (_: Exception) {}
                if (track != null) {
                    try { track!!.stop(); track!!.release() } catch (_: Exception) {}
                    synchronized(scheduledTracks) { scheduledTracks.remove(track) }
                }
            }
        }.apply {
            isDaemon = true
            name = "MobAudioPlayAt"
            start()
        }
    }

    @JvmStatic
    fun audio_stop_playback() {
        // Stop the legacy MediaPlayer path (used by audio_play for short
        // tones) AND the scheduled AudioTrack path (used by audio_play_at
        // for full-song streams). Earlier this function bailed early
        // with `audioPlayer ?: return` when no MediaPlayer was active,
        // leaving scheduled tracks running.
        audioPlayer?.let { p ->
            audioPlayer = null
            playbackPath = null
            try { p.stop(); p.release() } catch (_: Exception) {}
        }
        synchronized(scheduledTracks) {
            for (t in scheduledTracks) {
                try { t.stop(); t.release() } catch (_: Exception) {}
            }
            scheduledTracks.clear()
        }
    }

    @JvmStatic
    fun audio_set_volume(volStr: String) {
        val vol = volStr.toFloatOrNull() ?: 1.0f
        audioPlayer?.setVolume(vol, vol)
        synchronized(scheduledTracks) {
            for (t in scheduledTracks) {
                try { t.setVolume(vol) } catch (_: Exception) {}
            }
        }
    }

    // ── Storage ───────────────────────────────────────────────────────────
    @JvmStatic
    fun storage_dir(type: String): String? {
        val ctx = anyContext() ?: return null
        return when (type) {
            "temp"        -> ctx.cacheDir.absolutePath + "/mob_temp"
            "documents"   -> ctx.filesDir.absolutePath + "/documents"
            "cache"       -> ctx.cacheDir.absolutePath
            "app_support" -> ctx.filesDir.absolutePath
            "icloud"      -> null
            else          -> null
        }.also { path -> path?.let { java.io.File(it).mkdirs() } }
    }

    @JvmStatic
    fun storage_external_files_dir(type: String): String? {
        val ctx = anyContext() ?: return null
        val envType = when (type) {
            "documents"  -> android.os.Environment.DIRECTORY_DOCUMENTS
            "pictures"   -> android.os.Environment.DIRECTORY_PICTURES
            "movies"     -> android.os.Environment.DIRECTORY_MOVIES
            "music"      -> android.os.Environment.DIRECTORY_MUSIC
            "downloads"  -> android.os.Environment.DIRECTORY_DOWNLOADS
            "dcim"       -> android.os.Environment.DIRECTORY_DCIM
            else         -> android.os.Environment.DIRECTORY_DOCUMENTS
        }
        return ctx.getExternalFilesDir(envType)?.absolutePath
    }

    @JvmStatic
    fun storage_save_to_media_store(pid: Long, path: String, type: String) {
        val ctx = anyContext() ?: run {
            nativeDeliverAtom3(pid, "storage", "error", "no_context")
            return
        }
        val file = java.io.File(path)
        val ext  = file.extension.lowercase()
        val mimeType = when {
            type == "image" || ext in listOf("jpg","jpeg","png","gif","webp","heic") -> "image/*"
            type == "video" || ext in listOf("mp4","mov","m4v","avi","mkv")          -> "video/*"
            type == "audio" || ext in listOf("m4a","mp3","aac","wav","flac","ogg")   -> "audio/*"
            else -> "*/*"
        }
        val collection = when {
            mimeType.startsWith("image") -> android.provider.MediaStore.Images.Media.getContentUri(
                android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            mimeType.startsWith("video") -> android.provider.MediaStore.Video.Media.getContentUri(
                android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            mimeType.startsWith("audio") -> android.provider.MediaStore.Audio.Media.getContentUri(
                android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else -> android.provider.MediaStore.Files.getContentUri(
                android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        try {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(collection, values)
                ?: throw Exception("insert returned null")
            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            values.clear()
            values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
            val json = org.json.JSONArray().apply {
                put(org.json.JSONObject().put("path", path))
            }.toString()
            nativeDeliverFileResult(pid, "storage", "saved_to_library", json)
        } catch (e: Exception) {
            nativeDeliverAtom3(pid, "storage", "error", "save_failed")
        }
    }

    // ── Camera preview ────────────────────────────────────────────────────
    internal var previewCameraProvider: ProcessCameraProvider? = null

    @JvmStatic
    fun camera_start_preview(pid: Long, optsJson: String) {
        try {
            val facing = JSONObject(optsJson).optString("facing", "back")
            _previewFacing.value = facing
        } catch (_: Exception) {}
    }

    @JvmStatic
    fun camera_stop_preview() {
        _previewFacing.value = null
        previewCameraProvider?.unbindAll()
        previewCameraProvider = null
    }

    private val _previewFacing = mutableStateOf<String?>(null)
    val previewFacing: State<String?> get() = _previewFacing

    // ── Alerts / action sheets / toasts ───────────────────────────────────

    @JvmStatic
    fun alert_show(title: String, message: String, buttonsJson: String) {
        val activity = activityRef?.get() ?: return
        val buttons = parseButtonsJson(buttonsJson)
        activity.runOnUiThread {
            val builder = android.app.AlertDialog.Builder(activity)
            if (title.isNotEmpty()) builder.setTitle(title)
            if (message.isNotEmpty()) builder.setMessage(message)
            val positives = buttons.filter { it["style"] != "cancel" }
            val cancels   = buttons.filter { it["style"] == "cancel" }
            positives.firstOrNull()?.let { btn ->
                val action = btn["action"] ?: "dismiss"
                builder.setPositiveButton(btn["label"]) { _, _ -> nativeDeliverAlertAction(action) }
            }
            positives.getOrNull(1)?.let { btn ->
                val action = btn["action"] ?: "dismiss"
                builder.setNeutralButton(btn["label"]) { _, _ -> nativeDeliverAlertAction(action) }
            }
            cancels.firstOrNull()?.let { btn ->
                val action = btn["action"] ?: "dismiss"
                builder.setNegativeButton(btn["label"]) { _, _ -> nativeDeliverAlertAction(action) }
            }
            builder.setOnCancelListener { nativeDeliverAlertAction("dismiss") }
            builder.show()
        }
    }

    @JvmStatic
    fun action_sheet_show(title: String, buttonsJson: String) {
        val activity = activityRef?.get() ?: return
        val buttons = parseButtonsJson(buttonsJson)
        val nonCancel = buttons.filter { it["style"] != "cancel" }
        val cancel    = buttons.firstOrNull { it["style"] == "cancel" }
        val labels    = nonCancel.map { it["label"] ?: "" }.toTypedArray()
        activity.runOnUiThread {
            val builder = android.app.AlertDialog.Builder(activity)
            if (title.isNotEmpty()) builder.setTitle(title)
            builder.setItems(labels) { _, which ->
                val action = nonCancel[which]["action"] ?: "dismiss"
                nativeDeliverAlertAction(action)
            }
            cancel?.let { btn ->
                val action = btn["action"] ?: "dismiss"
                builder.setNegativeButton(btn["label"]) { _, _ -> nativeDeliverAlertAction(action) }
            }
            builder.setOnCancelListener { nativeDeliverAlertAction("dismiss") }
            builder.show()
        }
    }

    // ── Alerts answered by id (MOB-610) ──────────────────────────────────
    // mob's Mob.Alert gives each alert an id, and the pid (as a jlong, 0 for
    // none) of the screen its answer goes to. Every way one closes (a button,
    // back, a tap outside, alert_answer from Mob.Test.answer_alert/2,
    // alert_dismiss when that screen stops) goes through completeAlert, which
    // claims the id first, so an alert answers once, and only after it is off
    // screen. A null action closes it unanswered. alert_show /
    // action_sheet_show above are what a mob from before MOB-610 calls. UI
    // thread only.

    @JvmStatic external fun nativeDeliverAlertAnswer(owner: Long, id: Long, action: String?)

    private class OpenAlert(
        val owner: Long,
        val dialog: android.app.AlertDialog,
        val actions: List<String>,
    )

    private val openAlerts = HashMap<Long, OpenAlert>()

    private fun completeAlert(id: Long, action: String?) {
        val open = openAlerts.remove(id) ?: return
        if (open.dialog.isShowing) open.dialog.dismiss()
        nativeDeliverAlertAnswer(open.owner, id, action)
    }

    private fun openAlert(id: Long, owner: Long, builder: android.app.AlertDialog.Builder, actions: List<String>) {
        val dialog = builder.create()
        // Closed without a button (back, a tap outside): answered :dismiss. A
        // button's own completion runs first and claims the id.
        dialog.setOnDismissListener { completeAlert(id, "dismiss") }
        openAlerts[id] = OpenAlert(owner, dialog, actions)
        dialog.show()
    }

    // False when there is no activity to show it in, so mob keeps no record of
    // an alert nobody will see. Cached by mob_nif.zig as ("alert_open",
    // "(JJLjava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z").
    @JvmStatic
    fun alert_open(id: Long, owner: Long, title: String, message: String, buttonsJson: String): Boolean {
        val activity = activityRef?.get() ?: return false
        val buttons = parseButtonsJson(buttonsJson)
        val actions = buttons.map { it["action"] ?: "dismiss" }
        activity.runOnUiThread {
            val builder = android.app.AlertDialog.Builder(activity)
            if (title.isNotEmpty()) builder.setTitle(title)
            if (message.isNotEmpty()) builder.setMessage(message)
            val positives = buttons.withIndex().filter { it.value["style"] != "cancel" }
            val cancels   = buttons.withIndex().filter { it.value["style"] == "cancel" }
            positives.getOrNull(0)?.let { (i, btn) ->
                builder.setPositiveButton(btn["label"]) { _, _ -> completeAlert(id, actions[i]) }
            }
            positives.getOrNull(1)?.let { (i, btn) ->
                builder.setNeutralButton(btn["label"]) { _, _ -> completeAlert(id, actions[i]) }
            }
            cancels.firstOrNull()?.let { (i, btn) ->
                builder.setNegativeButton(btn["label"]) { _, _ -> completeAlert(id, actions[i]) }
            }
            openAlert(id, owner, builder, actions)
        }
        return true
    }

    // Like alert_open. Cached as ("action_sheet_open",
    // "(JJLjava/lang/String;Ljava/lang/String;)Z").
    @JvmStatic
    fun action_sheet_open(id: Long, owner: Long, title: String, buttonsJson: String): Boolean {
        val activity = activityRef?.get() ?: return false
        val buttons = parseButtonsJson(buttonsJson)
        val actions = buttons.map { it["action"] ?: "dismiss" }
        val nonCancel = buttons.withIndex().filter { it.value["style"] != "cancel" }
        val cancel    = buttons.withIndex().firstOrNull { it.value["style"] == "cancel" }
        val labels    = nonCancel.map { it.value["label"] ?: "" }.toTypedArray()
        activity.runOnUiThread {
            val builder = android.app.AlertDialog.Builder(activity)
            if (title.isNotEmpty()) builder.setTitle(title)
            builder.setItems(labels) { _, which -> completeAlert(id, actions[nonCancel[which].index]) }
            cancel?.let { (i, btn) ->
                builder.setNegativeButton(btn["label"]) { _, _ -> completeAlert(id, actions[i]) }
            }
            openAlert(id, owner, builder, actions)
        }
        return true
    }

    // Press button `index` (its place in the buttons mob sent, drawn or not)
    // of alert `id`, for Mob.Test.answer_alert/2. Cached by mob_nif.zig as
    // ("alert_answer", "(JI)V").
    @JvmStatic
    fun alert_answer(id: Long, index: Int) {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            val action = openAlerts[id]?.actions?.getOrNull(index) ?: return@runOnUiThread
            completeAlert(id, action)
        }
    }

    // Close alert `id` unanswered: the screen that showed it stopped. Cached
    // by mob_nif.zig as ("alert_dismiss", "(J)V").
    @JvmStatic
    fun alert_dismiss(id: Long) {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread { completeAlert(id, null) }
    }

    @JvmStatic
    fun toast_show(message: String, duration: String) {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            val dur = if (duration == "long") android.widget.Toast.LENGTH_LONG
                      else android.widget.Toast.LENGTH_SHORT
            android.widget.Toast.makeText(activity, message, dur).show()
        }
    }

    private fun parseButtonsJson(json: String): List<Map<String, String>> {
        return try {
            val arr = org.json.JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                mapOf("label"  to obj.optString("label"),
                      "style"  to obj.optString("style"),
                      "action" to obj.optString("action"))
            }
        } catch (e: Exception) { emptyList() }
    }

    // ── WebView ────────────────────────────────────────────────────────────
    @Volatile var webView: android.webkit.WebView? = null

    @JvmStatic
    fun webview_eval_js(code: String) {
        val wv = webView ?: return
        activityRef?.get()?.runOnUiThread { wv.evaluateJavascript(code, null) }
    }

    @JvmStatic
    fun webview_post_message(json: String) {
        val escaped = json.replace("\\", "\\\\").replace("'", "\\'")
        webview_eval_js("window.mob&&window.mob._dispatch('$escaped')")
    }

    @JvmStatic
    fun webview_can_go_back(): Boolean {
        val wv = webView ?: return false
        val latch = java.util.concurrent.CountDownLatch(1)
        var result = false
        activityRef?.get()?.runOnUiThread {
            result = wv.canGoBack()
            latch.countDown()
        } ?: latch.countDown()
        latch.await(1, java.util.concurrent.TimeUnit.SECONDS)
        return result
    }

    @JvmStatic
    fun webview_go_back() {
        val wv = webView ?: return
        activityRef?.get()?.runOnUiThread { wv.goBack() }
    }

    // ── Motion sensors ─────────────────────────────────────────────────────
    private var sensorManager: SensorManager? = null
    private var sensorListener: SensorEventListener? = null
    private var motionPid: Long = 0
    private var accelData = floatArrayOf(0f, 0f, 0f)
    private var gyroData  = floatArrayOf(0f, 0f, 0f)
    private var magData   = floatArrayOf(0f, 0f, 0f)
    private var headingDeg = -1.0   // <0 => unavailable; delivered as nil
    private var hasMag = false

    // `spec` is "<interval>" or "<interval>,magnetometer" — the sensor request is
    // encoded in the string by nif_motion_start (the JNI signature stays
    // (JLjava/lang/String;)V). We only register the magnetometer + rotation-vector
    // when the app asked for it, so a plain accel/gyro consumer never pays the
    // extra sensor cost nor gets a 5-key map it didn't request.
    @JvmStatic
    fun motion_start(pid: Long, spec: String) {
        motionPid = pid
        val parts = spec.split(",")
        val intervalMs = parts.getOrNull(0)?.toLongOrNull() ?: 100L
        val wantMag = parts.contains("magnetometer")
        val activity: Context = anyContext() ?: return
        val sm = activity.getSystemService(android.content.Context.SENSOR_SERVICE) as SensorManager
        sensorManager = sm
        // hasMag drives the map shape only when the caller wanted the compass:
        // requested + hardware => real mag/heading; requested + no hardware =>
        // NaN mag / heading -1 sentinels (the native layer maps them to nil) so
        // the mag/heading keys are always present when :magnetometer was asked for.
        hasMag = wantMag && sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
        val rot = FloatArray(9)
        val orientation = FloatArray(3)
        val listener = object : SensorEventListener {
            var lastSendMs = 0L
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER  -> accelData = event.values.copyOf()
                    Sensor.TYPE_GYROSCOPE      -> gyroData  = event.values.copyOf()
                    Sensor.TYPE_MAGNETIC_FIELD -> magData   = event.values.copyOf()
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rot, event.values)
                        SensorManager.getOrientation(rot, orientation)
                        var az = Math.toDegrees(orientation[0].toDouble())
                        if (az < 0.0) az += 360.0
                        headingDeg = az
                    }
                }
                val now = System.currentTimeMillis()
                if (now - lastSendMs >= intervalMs) {
                    lastSendMs = now
                    if (wantMag) {
                        val nan = Double.NaN
                        nativeDeliverMotionMag(pid,
                            accelData[0].toDouble(), accelData[1].toDouble(), accelData[2].toDouble(),
                            gyroData[0].toDouble(),  gyroData[1].toDouble(),  gyroData[2].toDouble(),
                            if (hasMag) magData[0].toDouble() else nan,
                            if (hasMag) magData[1].toDouble() else nan,
                            if (hasMag) magData[2].toDouble() else nan,
                            if (hasMag) headingDeg else -1.0, now)
                    } else {
                        nativeDeliverMotion(pid,
                            accelData[0].toDouble(), accelData[1].toDouble(), accelData[2].toDouble(),
                            gyroData[0].toDouble(),  gyroData[1].toDouble(),  gyroData[2].toDouble(),
                            now)
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
        }
        sensorListener = listener
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        if (hasMag) {
            sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
            sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let {
                sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
    }

    @JvmStatic
    fun motion_stop() {
        sensorListener?.let { sensorManager?.unregisterListener(it) }
        sensorListener = null
    }

    // scanner_scan / handleScanResult moved to the mob_scanner plugin
    // (io.mob.scanner.MobScannerBridge + MobScannerActivity).


    // notify_schedule / notify_cancel / notify_register_push moved to the
    // mob_notify plugin (io.mob.notify.MobNotifyBridge); shared delivery state
    // lives in the generated io.mob.plugin.MobNotifyHub. The channel id +
    // delivery thunks/receiver stay host-side (delivery is core/host-owned).
    /**
     * [top, right, bottom, left] in dp: the system bars and the display cutout,
     * never the on-screen keyboard (mob_new #155). The deprecated system-window
     * getters on `rootWindowInsets` include the IME inset while the keyboard is
     * up, so a screen that mounted with it open (or still closing) read ~300 dp
     * of bottom inset instead of the gesture bar's ~24.
     *
     * API 30+ reads the window metrics, which already carry the new shape when
     * `onConfigurationChanged` runs after a rotation. Before that,
     * `stableInset*` is the same bars with no IME, maxed with the cutout.
     */
    @Suppress("DEPRECATION")
    private fun systemSafeInsets(activity: Activity, density: Float): FloatArray {
        val out = FloatArray(4)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = activity.windowManager.currentWindowMetrics.windowInsets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            out[0] = insets.top / density
            out[1] = insets.right / density
            out[2] = insets.bottom / density
            out[3] = insets.left / density
        } else {
            val insets = activity.window.decorView.rootWindowInsets ?: return out
            val cutout = insets.displayCutout
            out[0] = maxOf(insets.stableInsetTop, cutout?.safeInsetTop ?: 0) / density
            out[1] = maxOf(insets.stableInsetRight, cutout?.safeInsetRight ?: 0) / density
            out[2] = maxOf(insets.stableInsetBottom, cutout?.safeInsetBottom ?: 0) / density
            out[3] = maxOf(insets.stableInsetLeft, cutout?.safeInsetLeft ?: 0) / density
        }
        return out
    }

    /**
     * Called from nif_safe_area via JNI — returns [top, right, bottom, left] in dp.
     * Reads the window's system bar and cutout insets (no keyboard) on the UI thread.
     */
    @JvmStatic
    fun getSafeArea(): FloatArray {
        val activity = activityRef?.get() ?: return FloatArray(4)
        val density = activity.resources.displayMetrics.density
        val result = FloatArray(4)
        val latch = java.util.concurrent.CountDownLatch(1)
        activity.runOnUiThread {
            val safe = systemSafeInsets(activity, density)
            System.arraycopy(safe, 0, result, 0, 4)
            latch.countDown()
        }
        // Bounded. These run on a BEAM scheduler thread, and Android is
        // configured with exactly one (`-S 1:1`), so an unbounded wait on a
        // main thread that never answers is not a stall — it is a VM that
        // never runs another process again.
        //
        // The timeout is returned explicitly rather than falling through to
        // `result`. countDown/await is what publishes the UI thread's writes;
        // skip that edge and reading `result` is unsynchronized, so a caller
        // could see it half-filled. Returning a fresh zeroed array gives the
        // same value this function already returns when there is no activity,
        // which is what the caller already handles. Matches the idiom
        // `screenshot` uses above.
        val answered =
            try {
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                false
            }

        if (!answered) return FloatArray(4)
        return result
    }

    /**
     * Called from nif_screen_info via JNI. Returns
     * [width, height, density, top, bottom, left, right] in dp.
     */
    @JvmStatic
    fun screenInfo(): FloatArray {
        val activity = activityRef?.get() ?: return FloatArray(7)
        val displayMetrics = activity.resources.displayMetrics
        val density = displayMetrics.density
        val result = FloatArray(7)
        val latch = java.util.concurrent.CountDownLatch(1)
        activity.runOnUiThread {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val metrics = activity.windowManager.currentWindowMetrics
                val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                result[0] = metrics.bounds.width() / density
                result[1] = metrics.bounds.height() / density
                result[2] = density
                result[3] = insets.top / density
                result[4] = insets.bottom / density
                result[5] = insets.left / density
                result[6] = insets.right / density
            } else {
                val decor = activity.window.decorView
                val widthPx = decor.width.takeIf { it > 0 } ?: displayMetrics.widthPixels
                val heightPx = decor.height.takeIf { it > 0 } ?: displayMetrics.heightPixels
                result[0] = widthPx / density
                result[1] = heightPx / density
                result[2] = density

                val safe = systemSafeInsets(activity, density)
                result[3] = safe[0]
                result[4] = safe[2]
                result[5] = safe[3]
                result[6] = safe[1]
            }
            latch.countDown()
        }
        // Bounded. These run on a BEAM scheduler thread, and Android is
        // configured with exactly one (`-S 1:1`), so an unbounded wait on a
        // main thread that never answers is not a stall — it is a VM that
        // never runs another process again.
        //
        // The timeout is returned explicitly rather than falling through to
        // `result`. countDown/await is what publishes the UI thread's writes;
        // skip that edge and reading `result` is unsynchronized, so a caller
        // could see it half-filled. Returning a fresh zeroed array gives the
        // same value this function already returns when there is no activity,
        // which is what the caller already handles. Matches the idiom
        // `screenshot` uses above.
        val answered =
            try {
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                false
            }

        if (!answered) return FloatArray(7)
        return result
    }

    /** Called from nif_haptic via JNI — fires haptic feedback on the UI thread. */
    @JvmStatic
    fun haptic(type: String) {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread {
                val view     = activity.window.decorView
                val constant = when (type) {
                    "light"   -> HapticFeedbackConstants.VIRTUAL_KEY
                    "medium"  -> HapticFeedbackConstants.CLOCK_TICK
                    "heavy"   -> HapticFeedbackConstants.LONG_PRESS
                    "success" -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
                                 else HapticFeedbackConstants.CLOCK_TICK
                    "error"   -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT
                                 else HapticFeedbackConstants.LONG_PRESS
                    "warning" -> HapticFeedbackConstants.CLOCK_TICK
                    else      -> HapticFeedbackConstants.VIRTUAL_KEY
                }
                @Suppress("DEPRECATION")
                view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            }
        }
    }

    /**
     * The view hosting the text field that last took focus: the activity's
     * compose view, or the separate window a `Mob.UI.sheet` or anchored popup
     * renders into. Set by MobTextField on the UI thread; read by
     * [dismissKeyboard] there.
     */
    internal var focusedFieldHost: WeakReference<View>? = null

    /**
     * Called from nif_dismiss_keyboard via JNI (`Mob.Keyboard.dismiss/1`) —
     * hides the soft keyboard and clears focus on the UI thread.
     * Fire-and-forget, like [haptic]. The NIF caches this with `cacheOptional`
     * by name and `()V`, so a rename or signature change silently turns the
     * call into a no-op.
     *
     * Clearing focus matches iOS, where dismissing resigns the first
     * responder: the field's on_blur fires, and the next tap on it is a new
     * focus. Hiding the IME alone left the field focused, with no blur, and
     * a later tap on it sent no on_focus.
     *
     * Targets the focused field's own window. A field in a sheet lives in
     * another window than `activity.currentFocus`, and the IME ignores a hide
     * request carrying the wrong window's token.
     */
    @JvmStatic
    fun dismissKeyboard() {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread {
                val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                val focused = focusedFieldHost?.get()?.takeIf { it.isAttachedToWindow && it.hasFocus() }
                    ?: activity.currentFocus
                imm?.hideSoftInputFromWindow((focused ?: activity.window.decorView).windowToken, 0)
                focused?.clearFocus()
            }
        }
    }

    /**
     * Called from nif_torch via JNI — toggles the rear-camera torch on ("on") or
     * off (any other value). Uses CameraManager.setTorchMode, so no capture
     * session and no CAMERA permission are needed. No-op on a device with no
     * flash unit, and swallows the transient failures (torch in use / camera
     * unavailable) rather than crashing the caller.
     */
    @JvmStatic
    fun torch(state: String) {
        val activity: Context = anyContext() ?: return
        val cm = activity.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        try {
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            cm.setTorchMode(camId, state == "on")
        } catch (e: Exception) {
            Log.w("MobBridge", "torch($state) failed: ${e.message}")
        }
    }

    // ── Text-to-speech ──────────────────────────────────────────────────────
    // TextToSpeech initializes asynchronously; we keep one engine alive, queue
    // utterances until onInit fires, and let ttsVoices (called on a BEAM
    // thread) wait on ttsInit. An engine that fails to start, or doesn't start
    // within TTS_INIT_TIMEOUT_MS, is dropped so the next call tries again. All
    // TTS work runs on mainHandler, not the Activity: the BEAM, and so speech,
    // outlives it. tts, ttsGen and ttsPending change on the main thread only.
    private class TtsUtterance(val pid: Long, val text: String, val optsJson: String)

    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    @Volatile private var ttsInit = java.util.concurrent.CountDownLatch(1)
    @Volatile private var ttsAppContext: android.content.Context? = null
    private var ttsGen: Any? = null
    private const val TTS_INIT_TIMEOUT_MS = 10_000L
    private val ttsPending = ArrayList<TtsUtterance>()
    private val ttsCallers = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private var ttsSeq = 0L
    private val ttsVoiceCode = Regex("-x-([a-z0-9]+)")

    // Utterance callbacks arrive on a binder thread. While the engine runs, each
    // utterance ends in exactly one of these; the caller gets
    // {:speech, :done | :cancelled | :failed}. An engine process that dies
    // mid-utterance sends nothing.
    private val ttsProgress = object : android.speech.tts.UtteranceProgressListener() {
        override fun onStart(utteranceId: String) {}

        override fun onDone(utteranceId: String) = ttsFinish(utteranceId, "done")

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) = ttsFinish(utteranceId, "failed")

        override fun onError(utteranceId: String, errorCode: Int) = ttsFinish(utteranceId, "failed")

        override fun onStop(utteranceId: String, interrupted: Boolean) =
            ttsFinish(utteranceId, "cancelled")
    }

    private fun ttsFinish(utteranceId: String, event: String) {
        val pid = ttsCallers.remove(utteranceId) ?: return
        nativeDeliverAtom2(pid, "speech", event)
    }

    private fun ttsNotify(u: TtsUtterance, event: String) {
        if (u.pid != 0L) nativeDeliverAtom2(u.pid, "speech", event)
    }

    /** Starts the engine if there isn't one. Main thread. False when it can't start. */
    private fun ttsEnsure(): Boolean {
        if (tts != null) return true
        // Set by init(); the application context outlives every Activity.
        val context = ttsAppContext ?: return false
        val gen = Any()
        val latch = java.util.concurrent.CountDownLatch(1)
        ttsGen = gen
        ttsInit = latch
        ttsReady = false
        var engine: TextToSpeech? = null
        val created = TextToSpeech(context) { status ->
            if (ttsGen !== gen) return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                engine?.setOnUtteranceProgressListener(ttsProgress)
                ttsReady = true
                ttsPending.forEach { speakNow(it) }
                ttsPending.clear()
                latch.countDown()
            } else {
                ttsAbandon(gen)
            }
        }
        // With no engine installed, onInit(ERROR) runs inside the constructor.
        if (ttsGen !== gen) {
            created.shutdown()
            return false
        }
        engine = created
        tts = created
        // An engine that never calls onInit would hold every utterance forever.
        mainHandler.postDelayed({ if (ttsGen === gen && !ttsReady) ttsAbandon(gen) }, TTS_INIT_TIMEOUT_MS)
        return true
    }

    // Drops the engine of generation gen, failing what waited on it. Main thread.
    private fun ttsAbandon(gen: Any) {
        if (ttsGen !== gen) return
        val latch = ttsInit
        ttsGen = null
        ttsReady = false
        tts?.shutdown()
        tts = null
        ttsPending.forEach { ttsNotify(it, "failed") }
        ttsPending.clear()
        latch.countDown()
    }

    /** Called from nif_tts_speak via JNI on mob older than 0.9.22: no caller to notify. */
    @JvmStatic
    fun ttsSpeak(text: String, optsJson: String) = ttsSpeakFor(0L, text, optsJson)

    /** Called from nif_tts_speak via JNI — speaks text via TextToSpeech and tells pid
     *  when it ends. optsJson may carry {"rate":Float,"pitch":Float,"voice":String}
     *  (all optional); "voice" is a voice id from ttsVoices or a BCP-47 language tag. */
    @JvmStatic
    fun ttsSpeakFor(pid: Long, text: String, optsJson: String) {
        val u = TtsUtterance(pid, text, optsJson)
        mainHandler.post {
            when {
                !ttsEnsure() -> ttsNotify(u, "failed")
                ttsReady -> speakNow(u)
                else -> ttsPending.add(u)
            }
        }
    }

    private fun speakNow(u: TtsUtterance) {
        val engine = tts ?: return ttsNotify(u, "failed")
        val opts = try {
            org.json.JSONObject(u.optsJson)
        } catch (_: org.json.JSONException) {
            org.json.JSONObject()
        }
        // The engine keeps its settings between calls; set each one so the
        // options apply to this utterance only, as on iOS. Absent ones go back
        // to the user's system defaults (Settings > Text-to-speech output).
        engine.setSpeechRate(opts.optDouble("rate", ttsSystemDefault("tts_default_rate")).toFloat())
        engine.setPitch(opts.optDouble("pitch", ttsSystemDefault("tts_default_pitch")).toFloat())
        ttsSelectVoice(engine, opts.optString("voice", ""))
        val id = "mob_tts_${++ttsSeq}"
        if (u.pid != 0L) ttsCallers[id] = u.pid
        if (engine.speak(u.text, TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) {
            ttsFinish(id, "failed")
        }
    }

    // Settings.Secure.TTS_DEFAULT_RATE / TTS_DEFAULT_PITCH: percentages, 100 = normal.
    private fun ttsSystemDefault(setting: String): Double {
        val resolver = ttsAppContext?.contentResolver ?: return 1.0
        return android.provider.Settings.Secure.getInt(resolver, setting, 100) / 100.0
    }

    // A voice id from ttsVoices first, then a BCP-47 language tag. Neither (or
    // no "voice" at all) puts the engine back on its default voice.
    private fun ttsSelectVoice(engine: TextToSpeech, voice: String) {
        if (voice.isNotEmpty()) {
            if (engine.voice?.name == voice) return
            val byId = engine.voices?.firstOrNull { it.name == voice }
            if (byId != null) {
                engine.setVoice(byId)
                return
            }
            val locale = java.util.Locale.forLanguageTag(voice)
            if (locale.language.isNotEmpty() &&
                engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE
            ) {
                engine.setLanguage(locale)
                return
            }
        }
        engine.defaultVoice?.let { engine.setVoice(it) }
    }

    /** Called from nif_tts_voices via JNI on a BEAM dirty thread. The installed
     *  voices as a JSON array of {"id","name","language","quality","network"},
     *  or null when the engine didn't start within 5 s. Voices whose data
     *  isn't downloaded are left out. */
    @JvmStatic
    fun ttsVoices(): String? {
        val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5)
        val ensured = java.util.concurrent.CountDownLatch(1)
        var started = false
        mainHandler.post {
            started = ttsEnsure()
            ensured.countDown()
        }
        // An exception escaping here would stay pending in the calling JNI thread.
        try {
            val ensureLeft = deadline - System.nanoTime()
            if (!ensured.await(ensureLeft, java.util.concurrent.TimeUnit.NANOSECONDS) || !started) return null
            val initLeft = deadline - System.nanoTime()
            if (!ttsInit.await(initLeft, java.util.concurrent.TimeUnit.NANOSECONDS) || !ttsReady) return null
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            return null
        }
        val engine = tts ?: return null
        return try {
            val out = org.json.JSONArray()
            engine.voices.orEmpty()
                .filter { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
                .forEach { v ->
                    val code = ttsVoiceCode.find(v.name)?.groupValues?.get(1)
                    val language = v.locale.displayName
                    out.put(
                        org.json.JSONObject()
                            .put("id", v.name)
                            .put("name", if (code != null) "$language $code" else language)
                            .put("language", v.locale.toLanguageTag())
                            .put("quality", v.quality)
                            .put("network", v.isNetworkConnectionRequired),
                    )
                }
            out.toString()
        } catch (e: RuntimeException) {
            Log.w("MobBridge", "ttsVoices failed: ${e.message}")
            null
        }
    }

    /** Called from nif_tts_stop via JNI — stops any in-progress speech. Runs on the UI
     *  thread after any ttsSpeakFor posted before it, so speak-then-stop stops. */
    @JvmStatic
    fun ttsStop() {
        mainHandler.post {
            ttsPending.forEach { ttsNotify(it, "cancelled") }
            ttsPending.clear()
            // A failed stop leaves no onStop to come; end the callers' utterances here.
            if (tts?.stop() == TextToSpeech.ERROR) ttsCallers.keys.toList().forEach { ttsFinish(it, "cancelled") }
        }
    }

    /** Called from nif_clipboard_put via JNI — writes text to the system clipboard. */
    @JvmStatic
    fun clipboardPut(text: String) {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread {
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("mob", text))
            }
        }
    }

    /**
     * Called from nif_clipboard_get via JNI — returns clipboard text or null.
     * Blocks the calling thread until the UI thread has read the clipboard.
     */
    @JvmStatic
    fun clipboardGet(): String? {
        val activity = activityRef?.get() ?: return null
        val result   = arrayOfNulls<String>(1)
        val latch    = java.util.concurrent.CountDownLatch(1)
        activity.runOnUiThread {
            try {
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                result[0] = cm.primaryClip?.getItemAt(0)?.coerceToText(activity)?.toString()
            } finally {
                latch.countDown()
            }
        }
        // Bounded. These run on a BEAM scheduler thread, and Android is
        // configured with exactly one (`-S 1:1`), so an unbounded wait on a
        // main thread that never answers is not a stall — it is a VM that
        // never runs another process again.
        //
        // The timeout is returned explicitly rather than falling through to
        // `result`. countDown/await is what publishes the UI thread's writes;
        // skip that edge and reading `result` is unsynchronized, so a caller
        // could see it half-filled. Returning a fresh zeroed array gives the
        // same value this function already returns when there is no activity,
        // which is what the caller already handles. Matches the idiom
        // `screenshot` uses above.
        val answered =
            try {
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                false
            }

        if (!answered) return null
        return result[0]
    }

    /** Called from nif_share_text via JNI — opens the system share sheet. */
    @JvmStatic
    fun shareText(text: String) {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                activity.startActivity(Intent.createChooser(intent, null))
            }
        }
    }

    /** Called from nif_share_file via JNI — opens the system share sheet for a local file. */
    @JvmStatic
    fun shareFile(pid: Long, path: String, mime: String, title: String) {
        val activity = activityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
            ?: run {
                nativeDeliverAtom3(pid, "mob_share", "error", "no_activity")
                return
            }
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                nativeDeliverAtom3(pid, "mob_share", "error", "no_activity")
                return@runOnUiThread
            }
            val file = File(path)
            if (!file.isFile || !file.canRead()) {
                nativeDeliverAtom3(pid, "mob_share", "error", "not_found")
                return@runOnUiThread
            }
            val uri = try {
                FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
            } catch (e: IllegalArgumentException) {
                Log.w("MobBridge", "shareFile failed to resolve FileProvider URI for $path", e)
                nativeDeliverAtom3(pid, "mob_share", "error", "failed")
                return@runOnUiThread
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, title)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newUri(activity.contentResolver, title, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, title).apply {
                clipData = send.clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                activity.startActivity(chooser)
            } catch (e: ActivityNotFoundException) {
                nativeDeliverAtom3(pid, "mob_share", "error", "no_app")
            } catch (e: Exception) {
                Log.w("MobBridge", "shareFile failed", e)
                nativeDeliverAtom3(pid, "mob_share", "error", "failed")
            }
        }
    }

    /** Called from nif_open_url via JNI — hands a URL to the OS to open in the
     *  default browser/handler. Fire-and-forget; failures are silently ignored. */
    @JvmStatic
    fun openUrl(url: String) {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    activity.startActivity(intent)
                } catch (e: Exception) {
                    android.util.Log.w("MobBridge", "openUrl failed for $url: ${e.message}")
                }
            }
        }
    }

    /** Called from nif_open_settings via JNI — opens an OS settings screen.
     *  target is "app" | "notifications" | "exact_alarm". Fire-and-forget;
     *  failures are silently ignored. */
    @JvmStatic
    fun openSettings(target: String) {
        activityRef?.get()?.let { activity ->
            activity.runOnUiThread {
                try {
                    val pkgUri = Uri.parse("package:" + activity.packageName)
                    val intent = when (target) {
                        "notifications" ->
                            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(
                                    android.provider.Settings.EXTRA_APP_PACKAGE,
                                    activity.packageName,
                                )
                        "exact_alarm" ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Intent(
                                    android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    pkgUri,
                                )
                            } else {
                                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
                            }
                        else ->
                            Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.startActivity(intent)
                } catch (e: Exception) {
                    android.util.Log.w("MobBridge", "openSettings failed for $target: ${e.message}")
                }
            }
        }
    }

    /** Called from nif_audio_output_status via JNI — reads system audio config
     *  so Mob.Audio.output_status/0 can answer "is sound configured to play".
     *  Returns float[4] = [volume0..1, muted(0/1), routeCode, otherAudio(0/1)].
     *  routeCode: 1=speaker 2=headphones 3=bluetooth 4=receiver 0=none. */
    @JvmStatic
    fun audioOutputStatus(): FloatArray {
        val activity: Context = anyContext() ?: return FloatArray(4)
        val am = activity.getSystemService(Activity.AUDIO_SERVICE) as? AudioManager
            ?: return FloatArray(4)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
        val volume = if (max > 0f) cur / max else 0f
        val muted =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                am.isStreamMute(AudioManager.STREAM_MUSIC)
            ) {
                1f
            } else {
                0f
            }
        val other = if (am.isMusicActive) 1f else 0f
        // Best-effort active route: Android routes media to BT/wired when one
        // is connected, so pick the highest-priority connected output.
        var route = 1f // builtin speaker
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            var hasBt = false
            var hasWired = false
            for (d in am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                when (d.type) {
                    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                    -> hasBt = true
                    android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
                    -> hasWired = true
                }
            }
            route = if (hasBt) 3f else if (hasWired) 2f else 1f
        }
        return floatArrayOf(volume, muted, route, other)
    }

    /** Called from nif_audio_output_level via JNI — reads the actual output
     *  signal level so Mob.Audio.output_level/1 can tell live audio from
     *  silence. Meters Mob.Audio's OWN player session (`source` == "mob") with a
     *  short-lived Visualizer; RECORD_AUDIO is sufficient for an own-session tap.
     *
     *  Returns: float[2] = [rms_db, peak_db] on success, else a length-1 error
     *  code the NIF maps to an atom — 1 unsupported_on_platform, 2
     *  needs_record_audio, 3 not_playing.
     *
     *  "mix" (the global output mix) is unsupported: attaching a Visualizer to
     *  session 0 is privileged on modern Android (ERROR_NO_INIT for a normal
     *  app), so global device-audio capture lives in a separate
     *  MediaProjection-based plugin, not here. */
    @JvmStatic
    fun audioOutputLevel(source: String): FloatArray {
        if (source != "mob") return floatArrayOf(1f) // unsupported_on_platform
        val sessionId = audioPlayer?.audioSessionId ?: return floatArrayOf(3f) // not_playing
        return try {
            val v = android.media.audiofx.Visualizer(sessionId)
            try {
                v.measurementMode = android.media.audiofx.Visualizer.MEASUREMENT_MODE_PEAK_RMS
                v.captureSize = android.media.audiofx.Visualizer.getCaptureSizeRange()[1]
                v.enabled = true
                // Let the measurement window collect a few audio frames before
                // reading; an immediate read returns the silence sentinel.
                Thread.sleep(60)
                val m = android.media.audiofx.Visualizer.MeasurementPeakRms()
                val rc = v.getMeasurementPeakRms(m)
                v.enabled = false
                if (rc != android.media.audiofx.Visualizer.SUCCESS) {
                    floatArrayOf(2f) // needs_record_audio (most common measure failure)
                } else {
                    // mPeak / mRms are in millibels (1/100 dB).
                    floatArrayOf(m.mRms / 100f, m.mPeak / 100f)
                }
            } finally {
                v.release()
            }
        } catch (e: Throwable) {
            // Usually a SecurityException: RECORD_AUDIO not granted at runtime.
            android.util.Log.w("MobBridge", "audioOutputLevel($source) failed: ${e.message}")
            floatArrayOf(2f) // needs_record_audio
        }
    }
    // ── Mob.Peripheral.VendorUsb ─────────────────────────────────────────────
    //
    // Android USB host. Talks to USB devices over bulk endpoints and control
    // transfers, surfaced to Elixir via Mob.VendorUsb. iOS NIF returns :unsupported (iOS has
    // no public USB-host API).
    //
    // State lives in this object (singleton). Sessions are integer handles
    // returned from open(); reused only after process restart.

    private const val ACTION_USB_PERMISSION = "com.lunchquest.app.USB_PERMISSION"

    // Queueing, ordering and teardown live in MobUsbSession, which the JVM
    // unit tests cover; this is the Android side of it.
    private class UsbSession(
        val device: UsbDevice,
        val epIn: UsbEndpoint?,
        val epOut: UsbEndpoint?,
        val session: MobUsbSession
    )

    private class UsbPort(
        private val connection: UsbDeviceConnection,
        private val iface: UsbInterface,
        private val epIn: UsbEndpoint?,
        private val epOut: UsbEndpoint?
    ) : MobUsbPort {
        override fun newRead(size: Int): MobUsbRead? {
            val ep = epIn ?: return null
            val request = UsbRequest()
            if (!request.initialize(connection, ep)) {
                request.close()
                return null
            }
            return UsbRead(request, ByteBuffer.allocateDirect(size))
        }

        override fun awaitRead(timeoutMs: Long): MobUsbRead? =
            connection.requestWait(timeoutMs)?.clientData as? MobUsbRead

        override fun bulkOut(bytes: ByteArray, timeoutMs: Int): Int {
            val ep = epOut ?: return -1
            return connection.bulkTransfer(ep, bytes, bytes.size, timeoutMs)
        }

        override fun control(
            requestType: Int, request: Int, value: Int, index: Int,
            buffer: ByteArray, length: Int, timeoutMs: Int
        ): Int = connection.controlTransfer(
            requestType, request, value, index, buffer, length, timeoutMs)

        override fun close() {
            try { connection.releaseInterface(iface) } catch (_: Exception) {}
            connection.close()
        }
    }

    private class UsbRead(
        private val request: UsbRequest,
        private val buffer: ByteBuffer
    ) : MobUsbRead {
        init { request.clientData = this }

        override fun queue(): Boolean {
            buffer.clear()
            return request.queue(buffer)
        }

        override fun cancel() { request.cancel() }

        // A finished read leaves the buffer's position at the bytes received.
        override fun take(into: ByteArray): Int {
            val count = buffer.position()
            if (count > 0) {
                buffer.rewind()
                buffer.get(into, 0, count)
            }
            return count
        }

        override fun close() { request.close() }
    }

    private class UsbEvents(private val sessionId: Int) : MobUsbEvents {
        override fun data(pid: Long, bytes: ByteArray, count: Int) =
            nativeDeliverVendorUsbData(pid, sessionId, bytes, count)

        override fun writeComplete(pid: Long, bytes: Int) =
            nativeDeliverVendorUsbWriteComplete(pid, sessionId, bytes)

        override fun controlComplete(pid: Long, bytes: ByteArray, count: Int) =
            nativeDeliverVendorUsbControlComplete(pid, sessionId, bytes, count)

        override fun event(pid: Long, tag: String, reason: String) =
            nativeDeliverVendorUsbEvent(pid, sessionId, tag, reason)
    }

    private val usbSessions = ConcurrentHashMap<Int, UsbSession>()
    private val usbNextSession = AtomicInteger(1)
    private val usbPendingPermission =
        ConcurrentHashMap<String, MutableList<Long>>()
    private var usbReceiverRegistered = false

    @JvmStatic
    fun vendor_usb_list_devices(pid: Long, filterJson: String) {
        try {
            val ctx = anyContext() ?: return
            val mgr = ctx.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return

            val filter = try { JSONObject(filterJson) } catch (e: Exception) { JSONObject() }
            val wantVid = if (filter.has("vendor_id") && !filter.isNull("vendor_id")) {
                val v = filter.optInt("vendor_id", -1); if (v >= 0) v else null
            } else null
            val wantPid = if (filter.has("product_id") && !filter.isNull("product_id")) {
                val v = filter.optInt("product_id", -1); if (v >= 0) v else null
            } else null

            val arr = JSONArray()
            for (dev in mgr.deviceList.values) {
                if (wantVid != null && dev.vendorId != wantVid) continue
                if (wantPid != null && dev.productId != wantPid) continue
                arr.put(usbDeviceJson(dev))
            }
            nativeDeliverVendorUsbDevices(pid, arr.toString())
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_list_devices failed: ${e.message}", e)
            nativeDeliverVendorUsbEvent(pid, -1, "error", "exception")
        }
    }

    @JvmStatic
    fun vendor_usb_request_permission(pid: Long, ref: String) {
        try {
            val ctx = anyContext() ?: return
            val mgr = ctx.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return
            val dev = mgr.deviceList[ref]
            if (dev == null) {
                // Device gone before we could prompt — emit a denied event so the
                // caller's state machine doesn't stall.
                nativeDeliverVendorUsbPermission(pid, false, """{"ref":"$ref"}""")
                return
            }

            if (mgr.hasPermission(dev)) {
                nativeDeliverVendorUsbPermission(pid, true, usbDeviceJson(dev).toString())
                return
            }

            usbPendingPermission.compute(ref) { _, existing ->
                (existing ?: mutableListOf()).also { it.add(pid) }
            }

            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                PendingIntent.FLAG_MUTABLE else 0
            val intent = PendingIntent.getBroadcast(
                ctx, 0, Intent(ACTION_USB_PERMISSION).setPackage(ctx.packageName), flags
            )
            mgr.requestPermission(dev, intent)
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_request_permission failed: ${e.message}", e)
            nativeDeliverVendorUsbEvent(pid, -1, "error", "exception")
        }
    }

    @JvmStatic
    fun vendor_usb_open(pid: Long, optsJson: String) {
        try {
            val ctx = anyContext() ?: return
            val mgr = ctx.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return

            val opts = try { JSONObject(optsJson) } catch (e: Exception) {
                nativeDeliverVendorUsbEvent(pid, -1, "error", "bad_opts"); return
            }
            val ref = opts.optString("ref")
            val ifaceIdx = opts.optInt("interface", 0)
            val wantEpIn = if (opts.has("endpoint_in") && !opts.isNull("endpoint_in"))
                opts.getInt("endpoint_in") else null
            val wantEpOut = if (opts.has("endpoint_out") && !opts.isNull("endpoint_out"))
                opts.getInt("endpoint_out") else null

            val dev = mgr.deviceList[ref] ?: run {
                nativeDeliverVendorUsbEvent(pid, -1, "error", "device_gone"); return
            }
            if (!mgr.hasPermission(dev)) {
                nativeDeliverVendorUsbEvent(pid, -1, "error", "no_permission"); return
            }
            if (ifaceIdx < 0 || ifaceIdx >= dev.interfaceCount) {
                nativeDeliverVendorUsbEvent(pid, -1, "error", "bad_interface"); return
            }

            val conn = mgr.openDevice(dev) ?: run {
                nativeDeliverVendorUsbEvent(pid, -1, "error", "open_failed"); return
            }
            val iface = dev.getInterface(ifaceIdx)
            if (!conn.claimInterface(iface, true)) {
                conn.close()
                nativeDeliverVendorUsbEvent(pid, -1, "error", "interface_busy"); return
            }

            // Endpoint resolution: explicit user choice wins; otherwise pick the
            // first bulk IN/OUT we find on the interface.
            var epIn: UsbEndpoint? = null
            var epOut: UsbEndpoint? = null
            for (i in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(i)
                if (ep.type != UsbConstants.USB_ENDPOINT_XFER_BULK) continue
                if (ep.direction == UsbConstants.USB_DIR_IN) {
                    if (wantEpIn == null || wantEpIn == ep.address) epIn = epIn ?: ep
                } else {
                    if (wantEpOut == null || wantEpOut == ep.address) epOut = epOut ?: ep
                }
            }
            if (epIn == null && epOut == null) {
                conn.releaseInterface(iface); conn.close()
                nativeDeliverVendorUsbEvent(pid, -1, "error", "no_bulk_endpoints"); return
            }

            val sessionId = usbNextSession.getAndIncrement()
            val session = MobUsbSession(
                "$sessionId", pid, UsbPort(conn, iface, epIn, epOut), UsbEvents(sessionId),
                onEnd = { usbSessions.remove(sessionId) },
                warn = { message, e -> android.util.Log.w("MobBridge", message, e) },
            )
            usbSessions[sessionId] = UsbSession(dev, epIn, epOut, session)
            nativeDeliverVendorUsbOpened(pid, sessionId, usbDeviceJson(dev).toString())
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_open failed: ${e.message}", e)
            nativeDeliverVendorUsbEvent(pid, -1, "error", "exception")
        }
    }

    @JvmStatic
    fun vendor_usb_bulk_write(pid: Long, sessionId: Int, bytes: ByteArray, timeoutMs: Int) {
        try {
            val s = usbSessions[sessionId] ?: run {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_session"); return
            }
            if (s.epOut == null) {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_out_endpoint"); return
            }
            // Closing or ended: as good as gone.
            if (!s.session.write(pid, bytes, timeoutMs)) {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_session")
            }
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_bulk_write failed: ${e.message}", e)
            nativeDeliverVendorUsbEvent(pid, sessionId, "error", "exception")
        }
    }

    @JvmStatic
    fun vendor_usb_control_transfer(
        pid: Long, sessionId: Int, requestType: Int, request: Int, value: Int, index: Int,
        data: ByteArray, length: Int, timeoutMs: Int
    ) {
        try {
            val s = usbSessions[sessionId] ?: run {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_session"); return
            }
            val queued = s.session.control(
                pid, requestType, request, value, index, data, length, timeoutMs)
            if (!queued) nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_session")
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_control_transfer failed: ${e.message}", e)
            nativeDeliverVendorUsbEvent(pid, sessionId, "error", "exception")
        }
    }

    @JvmStatic
    fun vendor_usb_start_reading(pid: Long, sessionId: Int, chunkBytes: Int) {
        try {
            val s = usbSessions[sessionId] ?: run {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_session"); return
            }
            val ep = s.epIn ?: run {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_in_endpoint"); return
            }
            val size = MobUsbSession.readSize(chunkBytes, ep.maxPacketSize)
            if (!s.session.startReading(pid, size)) {
                nativeDeliverVendorUsbEvent(pid, sessionId, "error", "no_session")
            }
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_start_reading failed: ${e.message}", e)
            nativeDeliverVendorUsbEvent(pid, -1, "error", "exception")
        }
    }

    // Returns once the reads are back and their data delivered; mob runs the
    // NIF on a dirty IO scheduler for it.
    @JvmStatic
    fun vendor_usb_stop_reading(sessionId: Int) {
        try {
            usbSessions[sessionId]?.session?.stopReading()
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_stop_reading failed: ${e.message}", e)
        }
    }

    // The session stays listed until `:closed`, so a stop_reading meanwhile
    // still waits for the reads.
    @JvmStatic
    fun vendor_usb_close(sessionId: Int) {
        try {
            usbSessions[sessionId]?.session?.close()
        } catch (e: Exception) {
            android.util.Log.w("MobBridge", "vendor_usb_close failed: ${e.message}", e)
        }
    }

    // Helper: build the public `device` JSON shape used everywhere.
    private fun usbDeviceJson(dev: UsbDevice): JSONObject {
        return JSONObject().apply {
            put("vendor_id",    dev.vendorId)
            put("product_id",   dev.productId)
            put("manufacturer", dev.manufacturerName ?: JSONObject.NULL)
            put("product",      dev.productName      ?: JSONObject.NULL)
            put("serial",
                try { dev.serialNumber ?: JSONObject.NULL } catch (e: SecurityException) { JSONObject.NULL })
            put("ref",          dev.deviceName)
        }
    }

    // BroadcastReceiver for permission grants + hot-unplug. Registered once
    // from MobBridge.init via ensureUsbReceiver.
    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    val dev: UsbDevice? = if (Build.VERSION.SDK_INT >= 33)
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    else
                        @Suppress("DEPRECATION") intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    val ref = dev?.deviceName ?: return
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    val waiters = usbPendingPermission.remove(ref) ?: return
                    val json = usbDeviceJson(dev).toString()
                    for (pid in waiters) {
                        nativeDeliverVendorUsbPermission(pid, granted, json)
                    }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val dev: UsbDevice? = if (Build.VERSION.SDK_INT >= 33)
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    else
                        @Suppress("DEPRECATION") intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    val ref = dev?.deviceName ?: return
                    // Each session on the departed device drops its queued work
                    // and ends with :disconnected, on a thread of its own.
                    for (s in usbSessions.values) {
                        if (s.device.deviceName == ref) s.session.disconnect("detached")
                    }
                }
            }
        }
    }

    private fun ensureUsbReceiver(ctx: Context) {
        if (usbReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            ctx.registerReceiver(usbReceiver, filter)
        }
        usbReceiverRegistered = true
    }

    // Native callbacks — implemented in beam_jni.c → mob_deliver_vendor_usb_*.
    @JvmStatic external fun nativeDeliverVendorUsbDevices(pid: Long, json: String)
    @JvmStatic external fun nativeDeliverVendorUsbPermission(
        pid: Long, granted: Boolean, deviceJson: String)
    @JvmStatic external fun nativeDeliverVendorUsbOpened(
        pid: Long, sessionId: Int, deviceJson: String)
    @JvmStatic external fun nativeDeliverVendorUsbData(
        pid: Long, sessionId: Int, bytes: ByteArray, len: Int)
    @JvmStatic external fun nativeDeliverVendorUsbWriteComplete(
        pid: Long, sessionId: Int, bytesWritten: Int)
    @JvmStatic external fun nativeDeliverVendorUsbControlComplete(
        pid: Long, sessionId: Int, bytes: ByteArray, len: Int)
    @JvmStatic external fun nativeDeliverVendorUsbEvent(
        pid: Long, sessionId: Int, tag: String, reason: String)

    // Native callback for MobNativeViewRegistry's tier-2 components — see
    // beam_jni.c's Java_..._MobBridge_nativeDeliverComponentEvent. JNI
    // resolves a native method by its DECLARING class, so this must stay on
    // MobBridge (where every other nativeDeliver* callback lives) even
    // though only MobNativeViewRegistry calls it.
    @JvmStatic external fun nativeDeliverComponentEvent(handle: Int, event: String, payloadJson: String)

}

// ── Composables ───────────────────────────────────────────────────────────────

// ── Native view component registry ───────────────────────────────────────────
// Register platform-native Composables by name at app startup. The name is the
// Elixir module with "Elixir." stripped and "." replaced with "_":
//   MyApp.ChartComponent → "MyApp_ChartComponent"
//
//   MobNativeViewRegistry.register("MyApp_ChartComponent") { props, send ->
//       ChartView(data = props["data"]) { index ->
//           send("tapped", mapOf("index" to index))
//       }
//   }

typealias MobNativeSend = (event: String, payload: Map<String, Any>) -> Unit
typealias MobNativeViewFactory = @Composable (props: Map<String, Any?>, send: MobNativeSend) -> Unit

object MobNativeViewRegistry {
    private val factories = mutableMapOf<String, MobNativeViewFactory>()

    fun register(name: String, factory: MobNativeViewFactory) {
        factories[name] = factory
    }

    @Composable
    fun render(node: MobNode) {
        val name = node.props["module"] as? String ?: return
        val factory = factories[name] ?: return
        val handle = (node.props["component_handle"] as? Number)?.toInt() ?: return
        // -1 means the BEAM couldn't get a native component slot (pool
        // exhausted — MOB-100). Render nothing rather than a view whose
        // events would go nowhere; matches iOS's MobNativeViewRegistry
        // early-return for the same case.
        if (handle < 0) return
        val send: MobNativeSend = { event, payload ->
            try {
                val json = org.json.JSONObject(payload).toString()
                MobBridge.nativeDeliverComponentEvent(handle, event, json)
            } catch (_: Exception) {}
        }
        factory(node.props, send)
    }
}

/** Renders a MobNode tree produced by Mob.Renderer. */
@Composable
fun RenderNode(node: MobNode, modifier: Modifier = Modifier) {
    // One call whatever the offset. offset_x / offset_y used to wrap the node in
    // a Box(Modifier.offset) only when non-zero, so toggling one changed the
    // composition's shape: everything below lost its remembered state, and a
    // lazy list's retained state (keyed by its place in the composition, see
    // MobLazyListStateKey) switched to another entry, jumping its scroll.
    //
    // At the head of the chain, ahead of the clickable, the gesture detectors
    // and nodeModifier, the offset translates everything the node draws and
    // its hit area, as the Box did, and as iOS's `.offset` does. Unlike the
    // Box it no longer swallows what the parent passes in: a `weight` from a
    // Row or Column now applies to an offset node too, as on iOS.
    RenderNodeInner(node, modifier.then(mobOffset(node.props)))
}

/**
 * The screen's root node. A root Column, Row or Box keeps its direct children
 * off an active fold (MOB-636, MobFoldLayout.kt); every other node renders as
 * RenderNode does. Fixed for a given screen root, so a fold coming or going
 * keeps the children's identity.
 */
@Composable
fun RenderScreenRoot(node: MobNode, modifier: Modifier = Modifier) {
    RenderNodeInner(node, modifier.then(mobOffset(node.props)), screenRoot = true)
}

private fun mobOffset(props: Map<String, Any?>): Modifier {
    val ox = floatProp(props, "offset_x") ?: 0f
    val oy = floatProp(props, "offset_y") ?: 0f
    return if (ox == 0f && oy == 0f) Modifier else Modifier.offset(x = ox.dp, y = oy.dp)
}

/**
 * Forwards a sibling `*_config` prop to the native per-handle throttle (MOB-134).
 *
 * `Mob.Renderer` emits `scroll_config` / `drag_config` next to the handler it
 * configures, built by `Mob.Event.Throttle`. Nothing on Android read them, so
 * an app asking for `throttle: 100, delta: 8` silently ran at the compiled-in
 * default — the same "declared and silently ignored" shape as MOB-138.
 *
 * Applied from a SideEffect, i.e. after every successful composition, which is
 * the cadence this needs: `clear_taps` zeroes the per-handle throttle state on
 * every render, and each render re-registers the handler under a new handle, so
 * the config has to be re-sent for the new handle each frame.
 *
 * Resolving against the ACTIVE table is correct here, unlike iOS. Android's
 * table swap happens inside `nif_set_root` before this composition runs, so by
 * the time Kotlin calls, the handles in this tree are already the active ones.
 * iOS applies config from inside the deserialiser, before its own swap, which
 * is why it needs a build-table lookup instead.
 */
@Composable
private fun ApplyThrottleConfig(props: Map<String, Any?>, handle: Int?, configKey: String) {
    if (handle == null) return
    // Nested props stay org.json objects — see MobJson's compatibility contract.
    val cfg = props[configKey] as? JSONObject ?: return

    SideEffect {
        // Read straight off the JSONObject. jsonObjectToMap would allocate a
        // LinkedHashMap plus five boxed values on the UI thread on every
        // composition — i.e. every frame of an active scroll — and routing
        // delta_threshold through Float on the way would turn 0.1 into
        // 0.10000000149011612 for no reason.
        MobBridge.nativeSetThrottleConfig(
            handle,
            cfg.optInt("throttle_ms", 0),
            cfg.optInt("debounce_ms", 0),
            cfg.optDouble("delta_threshold", 0.0),
            // Absent means enabled: Mob.Event.Throttle defaults both to true.
            // Neither field has a native reader yet — mob_set_throttle_config
            // stores them and nothing consults them — so this mapping is for
            // whoever implements leading/trailing, not something in force today.
            if (cfg.optBoolean("leading", true)) 1 else 0,
            if (cfg.optBoolean("trailing", true)) 1 else 0,
        )
    }
}

/** Long-press / double-tap handles for one node, re-read each composition. */
private data class MobPressHandles(val long: Int?, val double: Int?)

/** on_press_in / on_press_out handles for one node, re-read each composition. */
private data class MobPressInOutHandles(val pressIn: Int?, val pressOut: Int?)

/**
 * True when the node observes press in/out or on_touch (MOB-518), so its tap
 * uses nativeSendPressTap: such a node re-renders between the finger's down
 * and up, and its tap handle is from the render before.
 */
private fun mobIsPressNode(props: Map<String, Any?>): Boolean =
    intProp(props, "on_press_in") != null || intProp(props, "on_press_out") != null ||
        intProp(props, "on_touch") != null

/**
 * One node's on_touch handle and move rule (MOB-518), re-read each composition.
 * Without a "touch_moves" prop moves are off, which the native side reads as a
 * negative throttle.
 */
private data class MobTouchConfig(val handle: Int?, val moveThrottleMs: Int, val moveDelta: Double)

private fun mobTouchConfig(props: Map<String, Any?>): MobTouchConfig {
    // Nested props stay org.json objects — see MobJson's compatibility contract.
    val moves = props["touch_moves"] as? JSONObject
    return MobTouchConfig(
        intProp(props, "on_touch"),
        moves?.optInt("throttle_ms", 16) ?: -1,
        moves?.optDouble("delta", 1.0) ?: 0.0,
    )
}

/** A pointer down on an on_touch node: its native token and last position in dp. */
private class MobTouchPointer(val token: Int, var x: Double, var y: Double)

/**
 * The touch observer's pointerInput key. Distinct from the press observer's
 * `Unit`, so a node that swaps one prop for the other gets a fresh detector
 * (and the old one's finally) rather than Compose reusing the old node.
 */
private object MobTouchKey

/** Swipe handles for one node, re-read each composition. See MobScrollHandlers. */
private data class MobSwipeHandlers(
    val any: Int?,
    val left: Int?,
    val right: Int?,
    val up: Int?,
    val down: Int?,
)

/**
 * The scroll handlers for one node, re-read on every composition.
 *
 * Exists so MobScrollEvents can hold the *latest* handles without keying its
 * LaunchedEffect on them: handles are re-registered every render and would
 * otherwise restart the effect and wipe its accumulated scroll state.
 */
private data class MobScrollHandlers(
    val scroll: Int?,
    val began: Int?,
    val ended: Int?,
    val settled: Int?,
    val top: Int?,
    val past: Int?,
    val threshold: Float,
)

/**
 * Emits the scroll event family for a `:scroll` node (MOB-138).
 *
 * Mirrors iOS's MobScrollObserver: first sample opens the scroll with
 * `began`, subsequent samples report deltas and velocity, and a debounced
 * "no motion for 150ms" timer closes it with ended + settled. Throttling and
 * delta-thresholding are applied native-side in mob_send_scroll, so every
 * observed sample is forwarded and the zig layer decides what crosses to the
 * BEAM.
 *
 * Returns immediately when the node declares no scroll handler, so the common
 * scroll node pays nothing beyond six null prop reads.
 */
@Composable
private fun MobScrollEvents(node: MobNode, scrollState: ScrollState, horizontal: Boolean) {
    val scrollH   = intProp(node.props, "on_scroll")
    val beganH    = intProp(node.props, "on_scroll_began")
    val endedH    = intProp(node.props, "on_scroll_ended")
    val settledH  = intProp(node.props, "on_scroll_settled")
    val topH      = intProp(node.props, "on_top_reached")
    val pastH     = intProp(node.props, "on_scrolled_past")
    val threshold = floatProp(node.props, "scrolled_past_threshold") ?: 0f

    if (scrollH == null && beganH == null && endedH == null &&
        settledH == null && topH == null && pastH == null) {
        return
    }

    // scroll_config rides alongside on_scroll; only the throttled sender reads it.
    ApplyThrottleConfig(node.props, scrollH, "scroll_config")

    // The handles must NOT key the effect. Every render clears and re-registers
    // the tap table, so each of these ints is different on every frame — and a
    // scroll handler re-renders the screen, which re-registers, which changes
    // the keys. Keying on them restarts the effect mid-scroll and resets
    // `hasBegun`/`last`/`wasPast`, so began fires on every sample, scrolled_past
    // stops latching, and every delta is computed against a just-reset baseline
    // and comes out 0. Key on the ScrollState, which is remembered and stable,
    // and read the handles through a snapshot that updates without restarting.
    val h by rememberUpdatedState(
        MobScrollHandlers(scrollH, beganH, endedH, settledH, topH, pastH, threshold)
    )

    // ScrollState.value is physical pixels; iOS reports contentOffset in points
    // and every threshold an app writes (scrolled_past_threshold, delta) is
    // authored against that. Forwarding pixels would make the same number mean
    // a third of the distance on a 3x device.
    val density = LocalDensity.current

    LaunchedEffect(scrollState, horizontal, density) {
        // Start from the first measured position. Before the first layout
        // maxValue is Int.MAX_VALUE, and an `anchor: "bottom"` scroll's value is
        // still its Int.MAX_VALUE initial; the layout clamping it to the end
        // would otherwise be reported as a scroll nobody made.
        snapshotFlow { scrollState.maxValue }.first { it != Int.MAX_VALUE }
        var last = with(density) { scrollState.value.toDp().value }
        var lastTs = 0L
        var hasBegun = false
        var wasPast = false
        var endJob: Job? = null

        // drop(1): snapshotFlow emits its CURRENT value the moment it is
        // collected, before anything has moved. Without this, mounting any
        // screen with a scroll handler fires began + a 150ms-later ended and
        // settled for a scroll the user never made — chrome that hides itself
        // on arrival, analytics for phantom scrolls. iOS's
        // onScrollGeometryChange has no such initial callback.
        snapshotFlow { scrollState.value }.drop(1).collect { raw ->
            val pos = with(density) { raw.toDp().value }
            val now = System.nanoTime()
            val dt = if (lastTs > 0L) (now - lastTs) / 1_000_000_000.0 else 0.0
            val delta = pos - last
            val velocity = if (dt > 0.0) delta / dt else 0.0

            // A ScrollState is one-dimensional; which axis it means depends on
            // whether the node rendered a horizontalScroll or a verticalScroll.
            // Reporting into the wrong axis would leave the other permanently 0.
            val x  = if (horizontal) pos.toDouble() else 0.0
            val y  = if (horizontal) 0.0 else pos.toDouble()
            val dx = if (horizontal) delta.toDouble() else 0.0
            val dy = if (horizontal) 0.0 else delta.toDouble()
            val vx = if (horizontal) velocity else 0.0
            val vy = if (horizontal) 0.0 else velocity

            if (!hasBegun) {
                hasBegun = true
                h.began?.let { MobBridge.nativeSendScrollBegan(it) }
                h.scroll?.let { MobBridge.nativeSendScroll(it, x, y, 0.0, 0.0, 0.0, 0.0, "began") }
            } else {
                h.scroll?.let { MobBridge.nativeSendScroll(it, x, y, dx, dy, vx, vy, "dragging") }
            }

            // Fires on ENTERING the top, not while sitting there — otherwise a
            // screen already at 0 would emit on every unrelated recomposition.
            if (pos <= 0.001f && last > 0.001f) {
                h.top?.let { MobBridge.nativeSendTopReached(it) }
            }

            // Latched: only the crossing fires, so dithering around the
            // boundary does not spam the BEAM.
            if (h.threshold > 0f) {
                val nowPast = pos > h.threshold
                if (nowPast && !wasPast) h.past?.let { MobBridge.nativeSendScrolledPast(it) }
                wasPast = nowPast
            }

            last = pos
            lastTs = now

            // Debounced close. Each sample cancels the pending timer, so ended
            // fires once, 150ms after motion actually stops.
            endJob?.cancel()
            endJob = launch {
                delay(150)
                if (hasBegun) {
                    hasBegun = false
                    h.ended?.let { MobBridge.nativeSendScrollEnded(it) }
                    h.settled?.let { MobBridge.nativeSendScrollSettled(it) }
                    h.scroll?.let {
                        MobBridge.nativeSendScroll(it, x, y, 0.0, 0.0, 0.0, 0.0, "ended")
                    }
                }
            }
        }
    }
}

/**
 * `anchor: "bottom"` on a vertical scroll (MOB-481). When the content grows or
 * the viewport shrinks, the view follows to the new end if it was at the old
 * end, or within [MOB_SCROLL_PIN_DP] of it. A user who has scrolled further
 * away is left where they are. Opening at the end is not done here: the
 * caller's ScrollState starts at Int.MAX_VALUE and the first layout clamps it.
 */
@Composable
private fun MobScrollFollowEnd(scrollState: ScrollState) {
    val pinPx = with(LocalDensity.current) { MOB_SCROLL_PIN_DP.dp.roundToPx() }
    // Saved because the ScrollState is: restored into a smaller viewport, a
    // view that was at the end has a restored offset short of the new end, and
    // only this says it should follow. Defaults to true, so an anchor switched
    // on at runtime moves to the end like a fresh scroll opens there.
    var pinned by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(scrollState, pinPx) {
        // Not scrollState.maxValue: the first measured extent this effect sees
        // must take the `pinned` branch below even when layout ran first.
        var lastMax = Int.MAX_VALUE
        var jumpPending = false
        snapshotFlow { scrollState.value to scrollState.maxValue }.collect { (value, max) ->
            if (max == Int.MAX_VALUE) return@collect
            if (max != lastMax) {
                // Judged by the offset now against the OLD end: a drag and a
                // growth that land in one frame arrive here as one sample, and
                // the drag must win. A jump not yet landed still counts as at
                // the end, or a second growth right behind the first is missed.
                val wasAtEnd = when (lastMax) {
                    Int.MAX_VALUE -> pinned
                    else -> jumpPending || lastMax - value <= pinPx
                }
                lastMax = max
                if (wasAtEnd && value < max) {
                    jumpPending = true
                    pinned = true
                    // In its own job: scrollTo loses to a drag in progress by
                    // throwing CancellationException, which here would end the
                    // collection and stop following for good. Not animated:
                    // growth arriving mid-animation would find the offset far
                    // from the old end and stop following.
                    launch { scrollState.scrollTo(max) }
                    return@collect
                }
            }
            // No jump in flight from here: an offset-only sample is one landing
            // (or the user scrolling), and a size change that needed none
            // leaves nothing that would land and clear the flag later.
            jumpPending = false
            pinned = max - value <= pinPx
        }
    }
}

private const val MOB_SCROLL_PIN_DP = 32

/**
 * Stable identities for a child list (MOB-127).
 *
 * Positional identity — a bare `forEach`, or `items()` without a `key` — means
 * an insert or delete makes every later child a different node as far as
 * Compose is concerned, so it is recomposed and its `remember`ed state
 * discarded rather than moved. On a LazyColumn it also loses scroll position
 * anchoring across an insert.
 *
 * Author `:id` when the node has one, position otherwise. The two are prefixed
 * differently so an author id of "3" cannot collide with position 3, and a
 * repeated id gets its position folded in — Compose requires keys to be unique
 * within a list and throws on a duplicate, which would be a worse bug than the
 * one being fixed.
 *
 * Returns plain Strings because LazyColumn keys must survive saved-instance
 * state; MobNodeIdentityKey is a data class and is not Saveable.
 */
internal fun mobChildKeys(children: List<MobNode>): List<String> {
    val seen = HashSet<String>(children.size * 2)

    return children.mapIndexed { index, child ->
        // A non-empty String, matching iOS exactly. Mob.Renderer coerces atom
        // and number ids to strings before they leave Elixir, so the platforms
        // agree by construction; keying on anything else here would resurrect
        // the divergence — MobNodeIdentity.keyFor canonicalises any JSON value,
        // while iOS reads :id as an NSString and ignores the rest.
        //
        // Deliberately not MobNodeIdentity.keyFor: that is the sheet-slot
        // identity and has different (broader) semantics. It also raises on an
        // unknown value type, which is fine for the one sheet per screen it was
        // written for and not fine on a path that now runs for every child of
        // every column, row and lazy list.
        val authored = (child.props["id"] as? String)?.takeIf { it.isNotEmpty() }
        var k = if (authored != null) "i\u0001" + authored else "p\u0001" + index
        if (!seen.add(k)) k = "d\u0001" + index + "\u0001" + k
        k
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun RenderNodeInner(node: MobNode, modifier: Modifier, screenRoot: Boolean = false) {
    // Apply on_tap as a clickable modifier for any node type except button —
    // button installs its own onClick via the Button composable. Mirrors iOS,
    // where most node types pick up onTapGesture via .ifLet(node.onTap).
    val tapHandle = intProp(node.props, "on_tap")
    val longPressHandle = intProp(node.props, "on_long_press")
    val doubleTapHandle = intProp(node.props, "on_double_tap")
    val isDisabled = boolProp(node.props, "disabled") ?: false
    // A node observing press in/out re-renders mid-touch; its tap resolves by
    // identity (nativeSendPressTap). Every other tap stays strict.
    val pressNode = mobIsPressNode(node.props)
    val accessibilityRole = node.props["accessibility_role"] as? String
    val isButton = node.type == "box" && accessibilityRole == "button"
    // The node types iOS actually attaches gestures to. MobRootView applies
    // .mobGestures(node) on column, row, wrap, label, icon and box.
    // Everything else, button included, never gets a long press there.
    //
    // Gating on `!= "button"` instead would hand combinedClickable to
    // text_field, toggle, slider, image and the rest, which iOS never does. On
    // a text_field that is actively harmful: long press is the platform's own
    // text-selection gesture, and installing a competing detector over it
    // trades a working selection for a handler iOS would not have fired.
    val gesturableType = node.type in setOf("column", "row", "wrap", "text", "icon", "box")

    // Read through a snapshot for the same reason the swipe and scroll paths do:
    // handles are re-registered every render, so a detector keyed on one is
    // cancelled by any mid-gesture re-render.
    val pressHandles by rememberUpdatedState(MobPressHandles(longPressHandle, doubleTapHandle))

    val tapModifier = when {
        // Only when a long-press or double-tap is actually declared.
        // combinedClickable installs a detector that delays the click to wait
        // for a possible second tap, so making it the default would add latency
        // to every ordinary tap in the app. Role and `enabled` are carried over
        // from the plain arms below so accessibility behaviour does not change
        // just because a node gained a long-press.
        // With a real on_tap: combinedClickable is right — ripple, focusability
        // and an "activate" action that actually does something.
        tapHandle != null && (longPressHandle != null || doubleTapHandle != null) &&
            gesturableType ->
            modifier.combinedClickable(
                enabled = !isDisabled,
                role = if (isButton) Role.Button else null,
                onLongClick = longPressHandle?.let { h -> { MobBridge.nativeSendLongPress(h) } },
                onDoubleClick = doubleTapHandle?.let { h -> { MobBridge.nativeSendDoubleTap(h) } }
            ) { MobBridge.sendTapFor(tapHandle, pressNode) }

        // Long press or double tap with NO on_tap: a raw detector, not
        // combinedClickable. combinedClickable would need an onClick, and
        // passing an empty one publishes a clickable, focusable node with an
        // "activate" accessibility action that does nothing — the same
        // misreporting the plain arms below were written to avoid. iOS's
        // .onLongPressGesture adds no tap affordance either.
        (longPressHandle != null || doubleTapHandle != null) && gesturableType ->
            // Keyed on WHICH handlers are declared, for the same reason as the
            // swipe detector: with a constant key the block never restarts, so a
            // box that starts with on_long_press and later gains on_double_tap
            // would keep a null onDoubleTap forever. The handle values are still
            // read live through pressHandles.
            modifier.pointerInput(longPressHandle != null, doubleTapHandle != null) {
                detectTapGestures(
                    onLongPress =
                        if (longPressHandle == null) null
                        else { _: Offset ->
                            pressHandles.long?.let { MobBridge.nativeSendLongPress(it) }
                        },
                    onDoubleTap =
                        if (doubleTapHandle == null) null
                        else { _: Offset ->
                            pressHandles.double?.let { MobBridge.nativeSendDoubleTap(it) }
                        }
                )
            }

        // Require a handler here. Compose's ClickableSemanticsNode publishes
        // disabled() whenever `enabled` is false, so encoding "no tap handler"
        // as enabled = false made a perfectly live box whose tap is handled by
        // an ancestor announce as "…, button, disabled". With no handler we
        // fall through to the semantics-only path below, which still sets the
        // button role.
        isButton && tapHandle != null ->
            modifier.clickable(enabled = !isDisabled, role = Role.Button) {
                MobBridge.sendTapFor(tapHandle, pressNode)
            }

        // `enabled = !isDisabled` here too, not just on the button arm above.
        // Without it a box with `disabled: true` and no explicit
        // accessibility_role still dispatched taps, while the semantics block
        // below simultaneously marked it disabled() — announced as disabled to
        // TalkBack and still firing. iOS applies .disabled() to every box
        // regardless of role, so this also keeps the platforms in step.
        // `anchored` reads on_tap itself, as its outside-tap dismiss handler
        // (see MobAnchored). A clickable wrapped round it would swallow taps
        // meant for the trigger inside it.
        tapHandle != null && node.type != "button" && node.type != "anchored" ->
            modifier.clickable(enabled = !isDisabled) { MobBridge.sendTapFor(tapHandle, pressNode) }

        else -> modifier
    }
    // ── Swipe (MOB-138) ─────────────────────────────────────────────────────
    // Attached only when a swipe handler is actually declared. detectDragGestures
    // consumes the drag, so an unconditional pointerInput here would swallow
    // scrolling for every node in the app. iOS gates its DragGesture on the same
    // condition and for the same reason.
    val swipeAny   = intProp(node.props, "on_swipe")
    val swipeLeft  = intProp(node.props, "on_swipe_left")
    val swipeRight = intProp(node.props, "on_swipe_right")
    val swipeUp    = intProp(node.props, "on_swipe_up")
    val swipeDown  = intProp(node.props, "on_swipe_down")
    // Same five-type restriction as above: iOS's swipe DragGesture lives inside
    // mobGestures, so it reaches exactly the same nodes and no others.
    val hasSwipe = gesturableType &&
        (swipeAny != null || swipeLeft != null || swipeRight != null ||
            swipeUp != null || swipeDown != null)

    // Same reasoning as the canvas drag below: handles change on every render,
    // so keying on them lets any mid-gesture re-render cancel the detector. A
    // swipe only emits at onDragEnd, so it survives today by accident — nothing
    // re-renders during it. That stops being true the moment the screen updates
    // for any other reason mid-swipe.
    val liveSwipe by rememberUpdatedState(
        MobSwipeHandlers(swipeAny, swipeLeft, swipeRight, swipeUp, swipeDown)
    )

    // Which axes the declared handlers actually cover. A swipe detector that
    // consumes both axes wins pointer arbitration against an ancestor
    // verticalScroll/LazyColumn, so a swipe-to-delete row inside a list would
    // freeze that list: any drag starting on a row is swallowed and only drags
    // in the gaps between rows scroll. iOS does not have this problem, because a
    // plain DragGesture loses arbitration to UIScrollView's pan recogniser.
    //
    // When the declared set is axis-pure, use the axis-specific detector. What
    // saves the parent is slop-direction arbitration, not per-axis consumption
    // — change.consume() still consumes the whole change; the difference is that
    // detectHorizontalDragGestures only claims the gesture once the drag crosses
    // slop HORIZONTALLY, so a vertical drag is never claimed and reaches the
    // parent scroll.
    //
    // This therefore fixes the horizontal-swipe-inside-vertical-scroll case, the
    // common one (swipe-to-delete). A vertical swipe inside a vertical scroll is
    // NOT fixed and cannot be by this mechanism: both want the same axis, and
    // the child wins. A generic on_swipe likewise has to take the whole gesture.
    //
    // Note the axis detectors also change classification: horizontal-only never
    // accumulates dy, so an L-shaped drag (40dp right then 200dp down) fires
    // swipe_right, where the both-axis path and iOS would call it "down" and
    // fire nothing.
    val swipeHorizontalOnly =
        swipeAny == null && swipeUp == null && swipeDown == null &&
            (swipeLeft != null || swipeRight != null)
    val swipeVerticalOnly =
        swipeAny == null && swipeLeft == null && swipeRight == null &&
            (swipeUp != null || swipeDown != null)

    val gestureModifier = if (!hasSwipe) tapModifier else {
        // Keyed on which axes are declared, NOT on Unit and NOT on the handles.
        //
        // Not Unit: SuspendPointerInputElement compares keys only, so with a
        // constant key the block never restarts and the detector chosen at first
        // composition runs forever. A row that starts with on_swipe_left and
        // later gains on_swipe_up would keep the horizontal-only detector and
        // never fire the vertical one; a node that narrows from generic
        // on_swipe to on_swipe_left would keep detectDragGestures and keep
        // freezing its parent list — the very thing the split exists to avoid.
        //
        // Not the handles: those change every render, which would cancel the
        // detector mid-gesture. These two booleans only flip when the declared
        // prop set changes, which is exactly when a restart is correct.
        //
        // A restart does drop an in-flight gesture — the coroutine is cancelled
        // and the new block starts at awaitFirstDown(), which will not see a
        // down that is already held, so nothing fires until the finger lifts and
        // presses again. Acceptable: it happens only when the app changes which
        // swipe directions a node declares, mid-drag.
        tapModifier.pointerInput(swipeHorizontalOnly, swipeVerticalOnly) {
            // 30dp mirrors iOS's DragGesture(minimumDistance: 30). There the
            // gesture never starts below the threshold; Compose starts at touch
            // slop, so the distance check moves to the end instead. Note the
            // residual divergence: Compose reports positions from AFTER slop is
            // crossed, so the accumulated distance excludes it and the effective
            // floor here is 30dp + slop. iOS also thresholds on overall drag
            // distance while this is per-dominant-axis, so a 25x25dp diagonal
            // swipes on iOS and does not here.
            val minDistance = 30.dp.toPx()
            var dx = 0f
            var dy = 0f

            fun fire() {
                // Dominant axis wins, ties go vertical — same rule as iOS,
                // where `abs(dx) > abs(dy)` picks horizontal and everything
                // else falls through to vertical.
                val direction = when {
                    abs(dx) > abs(dy) && abs(dx) >= minDistance -> if (dx > 0) "right" else "left"
                    abs(dy) >= abs(dx) && abs(dy) >= minDistance -> if (dy > 0) "down" else "up"
                    else -> null
                } ?: return

                // Generic first, then the direction-specific one. iOS fires them
                // in this order and a node may have both.
                val sw = liveSwipe
                sw.any?.let { MobBridge.nativeSendSwipe(it, direction) }
                when (direction) {
                    "left"  -> sw.left?.let  { MobBridge.nativeSendSwipeLeft(it) }
                    "right" -> sw.right?.let { MobBridge.nativeSendSwipeRight(it) }
                    "up"    -> sw.up?.let    { MobBridge.nativeSendSwipeUp(it) }
                    "down"  -> sw.down?.let  { MobBridge.nativeSendSwipeDown(it) }
                }
            }

            when {
                swipeHorizontalOnly ->
                    detectHorizontalDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDragEnd = { fire() }
                    ) { change, amount ->
                        dx += amount
                        change.consume()
                    }

                swipeVerticalOnly ->
                    detectVerticalDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDragEnd = { fire() }
                    ) { change, amount ->
                        dy += amount
                        change.consume()
                    }

                else ->
                    detectDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDragEnd = { fire() }
                    ) { change, drag ->
                        dx += drag.x
                        dy += drag.y
                        change.consume()
                    }
            }
        }
    }

    // ── Per-pointer touch (MOB-518) ─────────────────────────────────────────
    // Every pointer that lands on the node, with its position inside it, each
    // its own down → moves → up/cancel. Observes without consuming on the
    // Initial pass, like press in/out below, so on_tap, long press, swipe and
    // an ancestor's scroll keep working and the down isn't delayed by any
    // detector's slop or double-tap wait.
    //
    // Compose hit-tests a pointer once, at its down, and keeps sending that
    // pointer's changes down the same path: a finger that slides onto another
    // on_touch node stays this node's pointer, and the other node never hears
    // of it. A plain loop rather than awaitEachGesture, which would ignore a new
    // finger's down until every pointer had lifted.
    //
    // A lift that arrives already consumed is Compose's synthesised cancel
    // (onCancelPointerInput marks every pointer up and consumed); nothing
    // upstream of a node's Initial pass consumes a real lift. The finally
    // cancels whatever is still down when the detector is torn down.
    val touch = mobTouchConfig(node.props)
    val liveTouch by rememberUpdatedState(touch)
    val touchModifier =
        if (touch.handle == null) gestureModifier
        else gestureModifier.pointerInput(MobTouchKey) {
            val pointers = HashMap<Long, MobTouchPointer>()
            try {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val w = size.width.toDp().value.toDouble()
                        val h = size.height.toDp().value.toDouble()
                        for (change in event.changes) {
                            val id = change.id.value
                            val x = change.position.x.toDp().value.toDouble()
                            val y = change.position.y.toDp().value.toDouble()
                            if (change.pressed && !change.previousPressed) {
                                val cfg = liveTouch
                                val handle = cfg.handle ?: continue
                                val token = MobBridge.nativeTouchDown(
                                    handle, id, x, y, w, h, change.uptimeMillis,
                                    cfg.moveThrottleMs, cfg.moveDelta,
                                )
                                if (token >= 0) pointers[id] = MobTouchPointer(token, x, y)
                            } else if (change.pressed) {
                                val pointer = pointers[id] ?: continue
                                if (change.position == change.previousPosition) continue
                                pointer.x = x
                                pointer.y = y
                                MobBridge.nativeTouchMove(pointer.token, x, y, w, h, change.uptimeMillis)
                            } else if (change.previousPressed) {
                                val pointer = pointers.remove(id) ?: continue
                                MobBridge.nativeTouchEnd(
                                    pointer.token, change.isConsumed, x, y, w, h, change.uptimeMillis,
                                )
                            }
                        }
                    }
                }
            } finally {
                val ts = SystemClock.uptimeMillis()
                val w = size.width.toDp().value.toDouble()
                val h = size.height.toDp().value.toDouble()
                for (pointer in pointers.values) {
                    MobBridge.nativeTouchEnd(pointer.token, true, pointer.x, pointer.y, w, h, ts)
                }
                pointers.clear()
            }
        }

    // ── Press in / out (MOB-380) ────────────────────────────────────────────
    // Observes the finger without consuming anything, on every node type
    // (button included): on_tap, long press, swipe and an ancestor's scroll
    // all still see the same events. The Initial pass runs before the node's
    // own detectors consume, though consumption would not hide the events
    // from us anyway; it only marks them.
    //
    // Every press_in is paired with exactly one press_out: when the last
    // pointer lifts, when the gesture is cancelled (Compose reports a cancel
    // as every pointer going up), or when the detector itself is torn down
    // mid-press (the finally). The handles are read live at touch-down, and
    // press_out's routing is snapshotted natively then (nativePressBegin):
    // the screen typically re-renders between the two (a "listening" label),
    // and a handle from the earlier render would be dropped as stale.
    val pressIn = intProp(node.props, "on_press_in")
    val pressOut = intProp(node.props, "on_press_out")
    val livePress by rememberUpdatedState(MobPressInOutHandles(pressIn, pressOut))
    val pressModifier =
        if (pressIn == null && pressOut == null) touchModifier
        else touchModifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val handles = livePress
                val token = MobBridge.nativePressBegin(handles.pressIn ?: -1, handles.pressOut ?: -1)
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                } finally {
                    if (token >= 0) MobBridge.nativePressEnd(token)
                }
            }
        }

    val base = pressModifier.then(nodeModifier(node.props))
    // Track on-screen frame + set a testTag for any node carrying an :id, so the
    // agent can read positions (Mob.Test.element_frames) without a screenshot.
    val trackId = node.props["id"] as? String
    val m = if (trackId != null) base.then(MobBridge.frameTrackingModifier(trackId)) else base
    when (node.type) {
        // The screen's root Column or Row keeps its children off an active fold
        // (MOB-636): MobRootStack.
        "column" -> if (screenRoot) MobRootStack(node, m, vertical = true) else Column(
            modifier = m,
            verticalArrangement = Arrangement.spacedBy(
                (floatProp(node.props, "gap") ?: 0f).dp
            ),
        ) {
            val keys = mobChildKeys(node.children)
            node.children.forEachIndexed { i, child ->
                // Modifier.weight is resolved out here, in ColumnScope — forEachIndexed
                // is inline so the scope survives, but key()'s block is a plain
                // composable lambda and has no scope of its own.
                val w = mobChildWeight(child)
                val childModifier = if (w != null) Modifier.weight(w) else Modifier
                key(keys[i]) { RenderNode(child, childModifier) }
            }
        }
        "row" -> if (screenRoot) MobRootStack(node, m, vertical = false) else Row(
            modifier = m,
            horizontalArrangement = Arrangement.spacedBy(
                (floatProp(node.props, "gap") ?: 0f).dp
            ),
            verticalAlignment = rowAlignProp(node.props),
        ) {
            val keys = mobChildKeys(node.children)
            node.children.forEachIndexed { i, child ->
                val w = mobChildWeight(child)
                val childModifier = if (w != null) Modifier.weight(w) else Modifier
                key(keys[i]) { RenderNode(child, childModifier) }
            }
        }
        "wrap" -> FlowRow(
            modifier = m,
            horizontalArrangement = Arrangement.spacedBy(
                (floatProp(node.props, "spacing") ?: 0f).coerceAtLeast(0f).dp
            ),
            verticalArrangement = Arrangement.spacedBy(
                (floatProp(node.props, "run_spacing") ?: 0f).coerceAtLeast(0f).dp
            ),
        ) {
            val keys = mobChildKeys(node.children)
            node.children.forEachIndexed { i, child ->
                key(keys[i]) { RenderNode(child) }
            }
        }
        // Box defaults to fillMaxWidth (matching iOS .frame(maxWidth: .infinity))
        // when no explicit width is set; otherwise it uses the explicit
        // width applied via nodeModifier above.
        // contentAlignment derives from the "align" prop ("center" /
        // "top_leading" / etc.) — defaults to TopStart for back-compat.
        "box" -> {
            val hasWidth = floatProp(node.props, "width") != null
            val explicitlyIntrinsic = boolProp(node.props, "fill_width") == false
            val accessibilityLabel = node.props["accessibility_label"] as? String
            // Merge for a label OR an explicit button role. Setting
            // role/disabled without merging leaves them on the container while
            // each child stays its own node, so TalkBack walks into a
            // "button" and reads its children as separate elements. Matches
            // the iOS side, which collapses on the same condition.
            // accessibility_actions (MOB-608): TalkBack's actions menu. Each
            // fires its handle as a tap, so the screen gets {:tap, tag}.
            val accessibilityActions = boxAccessibilityActions(node.props)
            val accessibilityModifier = Modifier.semantics(
                mergeDescendants = accessibilityLabel != null || isButton ||
                    accessibilityActions.isNotEmpty(),
            ) {
                if (accessibilityLabel != null) contentDescription = accessibilityLabel
                if (isButton) role = Role.Button
                if (isDisabled) disabled()
                if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
            }
            val boxModifier = (if (hasWidth || explicitlyIntrinsic) m else m.fillMaxWidth())
                .then(accessibilityModifier)
            val alignment = boxAlignProp(node.props)
            if (screenRoot) {
                // The screen's root Box moves a child that would straddle an
                // active fold beside it (MOB-636, MobFoldLayout.kt). Every
                // alignment boxAlignProp gives is one of Alignment's
                // BiasAlignments.
                val bias = alignment as BiasAlignment
                MobFoldBox(
                    horizontalBias = bias.horizontalBias,
                    verticalBias = bias.verticalBias,
                    respectsFold = mobRespectsFold(node.props),
                    modifier = boxModifier,
                ) {
                    mobChildKeys(node.children).let { keys ->
                        node.children.forEachIndexed { i, child ->
                            key(keys[i]) { RenderNode(child, Modifier.mobFoldChild(child, null)) }
                        }
                    }
                }
            } else {
                Box(modifier = boxModifier, contentAlignment = alignment) {
                    mobChildKeys(node.children).let { keys ->
                        node.children.forEachIndexed { i, child -> key(keys[i]) { RenderNode(child) } }
                    }
                }
            }
        }
        "scroll" -> {
            val horizontal = node.props["axis"] == "horizontal"
            // `anchor: "bottom"` (MOB-481): vertical, non-lazy scrolls only, as
            // on iOS. The ScrollState starts at Int.MAX_VALUE so the first
            // layout clamps it to the end: the scroll opens there with no frame
            // at the top first.
            val anchorBottom = !horizontal &&
                node.props["anchor"] == "bottom" &&
                boolProp(node.props, "lazy") != true
            // Re-created per navigation, for the same reason MobLazyList's state
            // is: `rememberScrollState()` is keyless, so with the composition
            // preserved across navigation (MOB-146) a scroll view landing in the
            // same slot would open the new screen at the old screen's offset.
            val scrollState = key(MobBridge.LocalSlotEpoch.current) {
                rememberScrollState(if (anchorBottom) Int.MAX_VALUE else 0)
            }
            // Keyed like the ScrollState, so its saved pinned flag is the
            // screen's own and not the one this slot held before navigating.
            if (anchorBottom) key(MobBridge.LocalSlotEpoch.current) { MobScrollFollowEnd(scrollState) }

            // Decided up front because it determines whether this node scrolls a
            // pixel ScrollState at all, and therefore whether the scroll event
            // family can be emitted. Installing the observer on the lazy path
            // would attach it to a ScrollState nothing ever moves.
            val soleChild = node.children.singleOrNull()
            val isLazyPath = !horizontal &&
                boolProp(node.props, "lazy") == true &&
                soleChild != null &&
                soleChild.type == "column" &&
                soleChild.props.keys.all { it == "fill_width" || it == "fill_height" } &&
                soleChild.children.none { it.props.containsKey("weight") }

            if (!isLazyPath) MobScrollEvents(node, scrollState, horizontal)
            // Register by :id so Mob.Test.scroll_info/scroll_to can address it,
            // and record the measured viewport (ScrollState doesn't expose it).
            val id = node.props["id"] as? String
            val regMod: Modifier =
                if (id != null) {
                    val handle = MobBridge.scrollHandle(id)
                    handle.scrollState = scrollState
                    handle.horizontal = horizontal
                    Modifier.onGloballyPositioned {
                        handle.viewportPx = if (horizontal) it.size.width else it.size.height
                    }
                } else {
                    Modifier
                }
            if (horizontal) {
                Row(modifier = m.then(regMod).horizontalScroll(scrollState)) {
                    mobChildKeys(node.children).let { keys ->
                    node.children.forEachIndexed { i, child -> key(keys[i]) { RenderNode(child) } }
                }
                }
            } else {
                // Compose only the rows that are on screen.
                //
                // Mob screens are written scroll > column > rows, so a scroll
                // node usually has exactly ONE child; lazifying its direct
                // children would buy nothing because the column underneath still
                // composes every row. Flatten one level when that column can be
                // removed without changing what the user sees, and use its
                // children as the items.
                //
                // The guard is deliberately narrow. Only fill_width/fill_height
                // are droppable: a LazyColumn already spans its container's
                // width, and fill_height is a no-op under the unbounded main
                // axis a scroll gives its content. ANY other prop — padding,
                // background, align, an id the harness addresses, a tap handler
                // — is something the column contributes visually or behaviourally
                // and would be silently lost, so those keep the eager path.
                //
                // A child carrying `weight` also forces the eager path: weight
                // comes from ColumnScope, and LazyColumn items have no such
                // scope, so it would be dropped without a trace. A bare spacer's
                // implicit weight (mobChildWeight) doesn't count: under a vertical
                // scroll's unbounded height it resolves to 0, as a lazy item would.
                // OPT-IN. `lazy: true` on the scroll node, nothing else.
                //
                // Laziness is not free of observable consequences: rows below
                // the fold are never composed, so they never register a frame
                // and Mob.Test.element_frames / tap_id cannot address them, and
                // scroll position becomes index-based rather than pixel-based.
                // `lazy_list` already makes that trade explicitly. Making it the
                // silent default for every `:scroll` would change harness
                // behaviour under apps that never asked for it, so the author
                // asks for it.
                val sole = soleChild
                val flattenable = isLazyPath

                if (flattenable) {
                    // MobLazyList registers `lazyState` under this node's id.
                    // The pixel ScrollState above must NOT stay registered: it is
                    // never attached to a verticalScroll on this path, so its
                    // maxValue keeps its Int.MAX_VALUE default and scrollInfo —
                    // which checks scrollState FIRST — would report kind "pixel"
                    // with max_y ~2.1e9. scroll_to would then return :ok without
                    // moving, and screenshot_tour would page a million times.
                    if (id != null) {
                        val handle = MobBridge.scrollHandle(id)
                        handle.scrollState = null
                        handle.horizontal = false
                    }
                    // The scroll event family is driven by the pixel ScrollState,
                    // which this path deliberately detaches — a LazyColumn scrolls
                    // a LazyListState instead, in item index + offset rather than
                    // pixels. Rather than let the handlers go quiet the way
                    // MOB-138 describes, say so once, loudly.
                    val declaresScrollHandlers =
                        intProp(node.props, "on_scroll") != null ||
                            intProp(node.props, "on_scroll_began") != null ||
                            intProp(node.props, "on_scroll_ended") != null ||
                            intProp(node.props, "on_scroll_settled") != null ||
                            intProp(node.props, "on_top_reached") != null ||
                            intProp(node.props, "on_scrolled_past") != null

                    // In a LaunchedEffect, not the composable body: a bare Log.w
                    // here would re-fire on every recomposition, which for a
                    // scrolling list is every frame.
                    if (declaresScrollHandlers) {
                        LaunchedEffect(id) {
                            Log.w("MobBridge",
                                "scroll node id=" + (id ?: "?") + " declares scroll handlers " +
                                "with lazy: true; the scroll event family is pixel-based and " +
                                "is not emitted on the lazy path. iOS does emit it here, so " +
                                "this is a platform divergence. Drop lazy or drop the handlers.")
                        }
                    }
                    MobLazyList(node.copy(children = sole!!.children), m)
                } else {
                    Column(modifier = m.then(regMod).verticalScroll(scrollState).imePadding()) {
                        mobChildKeys(node.children).let { keys ->
                    node.children.forEachIndexed { i, child -> key(keys[i]) { RenderNode(child) } }
                }
                    }
                }
            }
        }
        "text"       -> MobText(node, m)
        "button"     -> MobButton(node, m)
        "tab_bar"    -> MobTabBar(node, m)
        "text_field" -> MobTextField(node, m)
        "toggle"     -> MobToggle(node, m)
        "slider"     -> MobSlider(node, m)
        "divider"    -> MobDivider(node, m)
        "spacer"     -> MobSpacer(node, m)
        "progress"   -> MobProgress(node, m)
        "image"      -> MobImage(node, m)
        "icon"       -> MobIcon(node, m)
        "lazy_list"  -> MobLazyList(node, m)
        "video"          -> MobVideoPlayer(node, m)
        "camera_preview" -> MobCameraPreview(node, m)
        "web_view"       -> MobWebView(node, m)
        // The registry's factories take no modifier, so a native view never
        // gets `m`. clip_width / clip_height go on a wrapper Box instead, and
        // only when one is set: an unclipped native view lays out as before.
        // propagateMinConstraints hands the parent's minimums on unchanged.
        // The two calls are different composition groups, so a clip crossing 1
        // remounts the native view, as on iOS (decisions/2026-11-20-clip-*).
        //
        // For the same reason the offset that RenderNode puts in `m` never
        // reaches it either, so it goes on a wrapper of its own, as RenderNode
        // used to do for every node. Toggling it remounts the native view, as
        // it always has; a native view holds no list state.
        "native_view"    -> {
            val offset = mobOffset(node.props)
            if (offset == Modifier) MobNativeViewNode(node)
            else Box(modifier = offset) { MobNativeViewNode(node) }
        }
        "canvas"         -> MobCanvas(node, m)
        "gpu_view"       -> MobGpuView(node, m)
        "sheet"          -> MobSheetSlot(node) { state -> MobSheet(node, state) }
        "anchored"       -> MobAnchored(node, m)
        "arrangement"    -> MobArrangement(node, m)
    }
}

@Composable
private fun MobNativeViewNode(node: MobNode) {
    val clip = mobFractionClip(node.props)
    if (clip == Modifier) MobNativeViewRegistry.render(node)
    else Box(modifier = clip, propagateMinConstraints = true) { MobNativeViewRegistry.render(node) }
}

// ── anchored ─────────────────────────────────────────────────────────────────
//
// Exactly two children: [0] the ANCHOR (a popover's trigger), [1] the PANEL.
// The anchor renders in flow; the panel renders in its OWN window via
// androidx.compose.ui.window.Popup, so it OVERLAYS the page instead of taking a
// place in it. That is what the web does — its three headless engines set
// `position: fixed` and write viewport-space left/top — and it is the only
// arrangement no ancestor can defeat: a Box with corner_radius clips
// (nodeModifier, the `m.clip(shape)` below) and a vertical Scroll clips its main
// axis. An in-flow overlay inside either measures (0,0,0,0): invisible AND
// untappable, which is worse than the accordion it was meant to replace.
//
// Props (all read off THIS node, never off a child):
//
//   side              "top" | "right" | "bottom" | "left"    default "bottom"
//   align             "start" | "center" | "end"             default "center"
//   side_offset       dp gap between anchor and panel        default 0
//   align_offset      dp nudge along the align axis          default 0
//   panel_offset_x/y  dp raw nudge, applied last             default 0
//   flip              turn to the opposite side when the
//                     requested one has no room              default true
//   clamp             keep the panel inside the window       default true
//   edge_padding      dp kept clear of the window edges      default 8
//   panel_max_width   dp cap on the panel                    default screen - 2*edge
//   panel_max_height  dp cap on the panel                    default screen - 2*edge
//   focusable         let the panel take keyboard focus      default false
//
// NOT read: offset_x / offset_y. RenderNode puts those in the node's own
// modifier, which would move the ANCHOR, not the panel — hence the separate
// panel_offset_* names. Do not add them.
@Composable
private fun MobAnchored(node: MobNode, modifier: Modifier) {
    val anchor = node.children.getOrNull(0)
    val panel = node.children.getOrNull(1)

    // Closed (trigger alone) and pinned-open-with-no-trigger both degrade to a
    // plain Box, so the node keeps its :id, its testTag and its frame either way.
    if (panel == null) {
        Box(modifier = modifier) { anchor?.let { RenderNode(it) } }
        return
    }
    if (anchor == null) {
        Box(modifier = modifier) { RenderNode(panel) }
        return
    }

    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    // enableEdgeToEdge() is on, so the window spans the display and a bare 8dp
    // pad would let a panel land under the status bar. safeDrawing is added per
    // edge; it is zero on the axes that have no bar.
    val insets = ComposeWindowInsets.safeDrawing
    val ld = LocalLayoutDirection.current
    val edgeDp = floatProp(node.props, "edge_padding") ?: 8f
    val edgePx = with(density) { edgeDp.dp.roundToPx() }
    val displaySizePx = rememberRealDisplaySizePx()

    val provider =
        remember(node.props, density, insets, ld, cfg, displaySizePx) {
            MobAnchoredPositionProvider(
                side = node.props["side"] as? String ?: "bottom",
                align = node.props["align"] as? String ?: "center",
                sideOffset =
                    with(density) { (floatProp(node.props, "side_offset") ?: 0f).dp.roundToPx() },
                alignOffset =
                    with(density) { (floatProp(node.props, "align_offset") ?: 0f).dp.roundToPx() },
                nudgeX =
                    with(density) { (floatProp(node.props, "panel_offset_x") ?: 0f).dp.roundToPx() },
                nudgeY =
                    with(density) { (floatProp(node.props, "panel_offset_y") ?: 0f).dp.roundToPx() },
                padLeft = edgePx + insets.getLeft(density, ld),
                padTop = edgePx + insets.getTop(density),
                padRight = edgePx + insets.getRight(density, ld),
                padBottom = edgePx + insets.getBottom(density),
                flip = boolProp(node.props, "flip") ?: true,
                clamp = boolProp(node.props, "clamp") ?: true,
                // The DISPLAY, not windowSize. windowSize comes from
                // getWindowVisibleDisplayFrame, which under enableEdgeToEdge is
                // smaller than what is actually drawn — a trigger sitting over
                // the gesture bar counted as off-screen and its panel stopped
                // being clamped, landing at x=-65dp.
                //
                // Configuration was the first attempt at "the display" and is
                // still short of it below API 35, where screenHeightDp excludes
                // the status and navigation bars — 851dp of a 923dp screen on a
                // Pixel 6. A trigger at 858dp then reads as off-screen and the
                // same -65dp escape comes back, on that API and no other, which
                // is why it survived: an API 36 emulator clamps correctly and an
                // API 34 one does not. getRealMetrics is the actual panel size on
                // every API this app supports.
                screenWidth = displaySizePx.width,
                screenHeight = displaySizePx.height,
            )
        }

    // A Popup measures its content against the whole window, so a panel that
    // sets fill_width (MishkaPopover.panel/2 does by default) would be screen
    // wide and a long paragraph would never wrap short. Cap it here rather than
    // making every component carry a width.
    val maxW = (floatProp(node.props, "panel_max_width") ?: (cfg.screenWidthDp - 2f * edgeDp)).dp
    val maxH = (floatProp(node.props, "panel_max_height") ?: (cfg.screenHeightDp - 2f * edgeDp)).dp

    Box(modifier = modifier) {
        RenderNode(anchor)
        // `on_tap` on an anchored node means DISMISS, not "tap the anchor" —
        // RenderNodeInner skips its usual clickable branch for this type. The
        // BEAM still owns open/closed: the window does not close itself, it
        // reports the outside tap and the screen flips the assign, so the
        // -trigger-open / -panel tags never disagree with the state that drew
        // them. Without a handler an outside tap does nothing, which is what
        // shipped first and what the user reported.
        val dismiss = intProp(node.props, "on_tap")

        Popup(
            popupPositionProvider = provider,
            onDismissRequest = dismiss?.let { { MobBridge.nativeSendTap(it) } },
            properties =
                PopupProperties(
                    // focusable is what lets the window see a tap that lands
                    // outside it at all; without it dismissOnClickOutside can
                    // never fire.
                    focusable = boolProp(node.props, "focusable") ?: (dismiss != null),
                    dismissOnBackPress = false,
                    dismissOnClickOutside = dismiss != null,
                    // FALSE, deliberately. With clipping on, the window manager
                    // pins the popup inside the display whatever position it is
                    // given — so a panel whose anchor had scrolled far above the
                    // viewport (measured: anchor at y=-3658dp) was dragged back
                    // to y=94dp and sat there, following the user down the page.
                    // The position provider does the clamping instead, and only
                    // while the anchor is actually on screen.
                    clippingEnabled = false,
                ),
        ) {
            // A panel is its own window: the screen slot's fold band doesn't
            // apply to it (MOB-636).
            CompositionLocalProvider(LocalMobScreenFold provides null) {
                Box(modifier = Modifier.widthIn(max = maxW).heightIn(max = maxH)) { RenderNode(panel) }
            }
        }
    }
}

// The web's positionPopup(), transliterated. All three headless engines carry a
// byte-identical copy: a main-axis-only flip when BOTH halves hold, then an
// unconditional clamp on both axes. `align` is never flipped, and there is no
// shift-along-align fallback.
//
// anchorBounds arrives as parentLayoutCoordinates.positionInWindow() + size;
// windowSize is getWindowVisibleDisplayFrame. The returned IntOffset becomes
// params.x/params.y with gravity = START|TOP.
/**
 * The physical panel size in pixels, system bars included.
 *
 * Neither of the obvious answers is this. `Configuration.screenWidthDp/HeightDp` drops
 * the status and navigation bars below API 35 but keeps them from 35 on, so the same
 * code reads two different screens depending on the device's API level. And
 * `getWindowVisibleDisplayFrame` is the visible frame, which under enableEdgeToEdge is
 * smaller than what is actually drawn. Anchored positioning needs the real surface: a
 * trigger drawn over the gesture bar is on screen, and its panel has to be clamped.
 */
@Composable
private fun rememberRealDisplaySizePx(): IntSize {
    val context = LocalContext.current
    return remember(context) {
        val metrics = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        (context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager)
            .defaultDisplay
            .getRealMetrics(metrics)
        IntSize(metrics.widthPixels, metrics.heightPixels)
    }
}

private class MobAnchoredPositionProvider(
    private val side: String,
    private val align: String,
    private val sideOffset: Int,
    private val alignOffset: Int,
    private val nudgeX: Int,
    private val nudgeY: Int,
    private val padLeft: Int,
    private val padTop: Int,
    private val padRight: Int,
    private val padBottom: Int,
    private val flip: Boolean,
    private val clamp: Boolean,
    private val screenWidth: Int,
    private val screenHeight: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val vw = windowSize.width
        val vh = windowSize.height
        val pw = popupContentSize.width
        val ph = popupContentSize.height
        val rtl = layoutDirection == LayoutDirection.Rtl

        // Mirror once, up front, the way the web does with isRTL; everything
        // after this is absolute arithmetic.
        var s =
            if (!rtl) {
                side
            } else {
                when (side) {
                    "left" -> "right"
                    "right" -> "left"
                    else -> side
                }
            }
        val vertical = s == "top" || s == "bottom"
        val al =
            if (!rtl || !vertical) {
                align
            } else {
                when (align) {
                    "start" -> "end"
                    "end" -> "start"
                    else -> align
                }
            }
        val alOff = if (rtl && vertical) -alignOffset else alignOffset

        if (flip) {
            s =
                when (s) {
                    "bottom" ->
                        if (anchorBounds.bottom + sideOffset + ph > vh - padBottom &&
                            anchorBounds.top - sideOffset - ph > padTop
                        ) {
                            "top"
                        } else {
                            s
                        }
                    "top" ->
                        if (anchorBounds.top - sideOffset - ph < padTop &&
                            anchorBounds.bottom + sideOffset + ph < vh - padBottom
                        ) {
                            "bottom"
                        } else {
                            s
                        }
                    "right" ->
                        if (anchorBounds.right + sideOffset + pw > vw - padRight &&
                            anchorBounds.left - sideOffset - pw > padLeft
                        ) {
                            "left"
                        } else {
                            s
                        }
                    "left" ->
                        if (anchorBounds.left - sideOffset - pw < padLeft &&
                            anchorBounds.right + sideOffset + pw < vw - padRight
                        ) {
                            "right"
                        } else {
                            s
                        }
                    else -> s
                }
        }

        var x: Int
        var y: Int
        if (s == "top" || s == "bottom") {
            y =
                if (s == "bottom") {
                    anchorBounds.bottom + sideOffset
                } else {
                    anchorBounds.top - ph - sideOffset
                }
            // Note the sign asymmetry on "end": a positive align_offset pushes
            // the panel INWARD, exactly as the web engines do.
            x =
                when (al) {
                    "start" -> anchorBounds.left + alOff
                    "end" -> anchorBounds.right - pw - alOff
                    else -> anchorBounds.left + (anchorBounds.width - pw) / 2 + alOff
                }
        } else {
            x =
                if (s == "right") {
                    anchorBounds.right + sideOffset
                } else {
                    anchorBounds.left - pw - sideOffset
                }
            y =
                when (al) {
                    "start" -> anchorBounds.top + alOff
                    "end" -> anchorBounds.bottom - ph - alOff
                    else -> anchorBounds.top + (anchorBounds.height - ph) / 2 + alOff
                }
        }

        x += nudgeX
        y += nudgeY

        // Clamp only while the ANCHOR is on screen. Clamping unconditionally is
        // what made an open panel park itself at the top of the window and
        // follow the user down the page after its trigger had scrolled away —
        // measured: trigger at y=-3658dp, panel pinned at y=94dp and visible.
        // Off-screen anchor, off-screen panel; clippingEnabled then hides it,
        // which is what the web does when its reference scrolls out of view.
        val anchorOnScreen =
            anchorBounds.bottom > 0 && anchorBounds.top < screenHeight &&
                anchorBounds.right > 0 && anchorBounds.left < screenWidth

        if (clamp && anchorOnScreen) {
            // If the panel is wider than the room, the upper bound collapses to
            // the lower one and it pins flush at the leading edge — the edge
            // carrying the title. Same as the web's Math.min(Math.max(...)).
            x = x.coerceIn(padLeft, maxOf(padLeft, vw - pw - padRight))
            y = y.coerceIn(padTop, maxOf(padTop, vh - ph - padBottom))
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun MobText(node: MobNode, modifier: Modifier) {
    val text          = node.props["text"] as? String ?: ""
    val color         = colorProp(node.props, "text_color")
    val fontSize      = sizeProp(node.props, "text_size")
    val fontWeight    = fontWeightProp(node.props)
    val fontStyle     = if (boolProp(node.props, "italic") == true) FontStyle.Italic else FontStyle.Normal
    val textAlign     = textAlignProp(node.props)
    val letterSpacing = floatProp(node.props, "letter_spacing")
    val lineHeightMul = floatProp(node.props, "line_height")
    val fontFamily    = fontFamilyProp(node.props, LocalContext.current)
    // Mob.Renderer only ever sends a positive integer; the guard is for a
    // hand-built payload, since Compose rejects maxLines <= 0.
    val maxLines      = intProp(node.props, "max_lines")?.takeIf { it > 0 }
    val resolvedLineHeight = if (lineHeightMul != null && fontSize != TextUnit.Unspecified)
        (lineHeightMul * fontSize.value).sp else TextUnit.Unspecified

    // No clickable here. RenderNodeInner already installed one for on_tap (the
    // `tapHandle != null && node.type != "button"` arm), and `modifier` carries
    // it in. A second clickable appended here would be INNERMOST, so it won the
    // Main pass, consumed the down, and shadowed the outer one entirely — which
    // silently cost text nodes two things the outer arm provides:
    //
    //   * `enabled = !isDisabled`, so `<Text on_tap disabled: true>` still
    //     dispatched taps while the semantics block announced it disabled
    //   * the padded hit area and ripple, since nodeModifier's padding is
    //     applied AFTER the gesture modifier in `base` — iOS pads before
    //     .contentShape(Rectangle()).onTapGesture, so the inner clickable was
    //     also the thing making Android disagree with it
    //
    // It additionally swallowed the down before the outer combinedClickable's
    // long-press detector could see it, so on_long_press never fired on a text
    // node. That was the symptom; this redundancy was the cause.
    val tappableModifier = modifier

    // text_align is a no-op when the Text wraps to its content width — the
    // alignment only matters if the Text is wider than its content. Apply
    // fillMaxWidth in that case so center/right alignment behaves like iOS.
    val textModifier = if (textAlign != null && boolProp(node.props, "fill_width") != false &&
        floatProp(node.props, "width") == null) {
        tappableModifier.fillMaxWidth()
    } else tappableModifier

    Text(
        text          = text,
        modifier      = textModifier,
        color         = color,
        fontSize      = fontSize,
        fontWeight    = fontWeight,
        fontStyle     = fontStyle,
        textAlign     = textAlign,
        lineHeight    = resolvedLineHeight,
        letterSpacing = letterSpacing?.sp ?: TextUnit.Unspecified,
        fontFamily    = fontFamily,
        // Ellipsis only when a cap is set: Clip and Int.MAX_VALUE are the
        // Text defaults, so an unset node renders exactly as before. Ellipsis
        // rather than Clip to match iOS's .truncationMode(.tail).
        maxLines      = maxLines ?: Int.MAX_VALUE,
        overflow      = if (maxLines != null) TextOverflow.Ellipsis else TextOverflow.Clip,
    )
}

@Composable
private fun MobButton(node: MobNode, modifier: Modifier) {
    val label       = node.props["text"] as? String ?: ""
    val tapHandle   = intProp(node.props, "on_tap")
    val pressNode   = mobIsPressNode(node.props)
    val bgColor     = colorProp(node.props, "background")
    val cornerRad   = floatProp(node.props, "corner_radius") ?: 0f

    val fillWidth = boolProp(node.props, "fill_width") ?: false

    val colors = if (bgColor != Color.Unspecified)
        ButtonDefaults.buttonColors(containerColor = bgColor)
    else
        ButtonDefaults.buttonColors()

    // fill_width and corner_radius are driven by Elixir props (set in component
    // defaults but overridable per-node). Shape overrides M3's stadium default.
    Button(
        onClick  = { tapHandle?.let { MobBridge.sendTapFor(it, pressNode) } },
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
        colors   = colors,
        shape    = RoundedCornerShape(cornerRad.dp),
    ) {
        val textColor = colorProp(node.props, "text_color")
        val fontSize  = sizeProp(node.props, "text_size")
        Text(text = label, color = textColor, fontSize = fontSize,
             maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MobTextField(node: MobNode, modifier: Modifier) {
    val changeHandle  = intProp(node.props, "on_change")
    val focusHandle   = intProp(node.props, "on_focus")
    val blurHandle    = intProp(node.props, "on_blur")
    val submitHandle  = intProp(node.props, "on_submit")
    val placeholder   = node.props["placeholder"] as? String ?: ""
    val keyboardController = LocalSoftwareKeyboardController.current
    // The window this field renders in, for MobBridge.dismissKeyboard().
    val hostView = LocalView.current

    val isSecure = boolProp(node.props, "secure") ?: false
    // `secure: true` overrides any explicit `keyboard:` choice — Compose's
    // PasswordVisualTransformation pairs naturally with KeyboardType.Password
    // (autocorrect off, no suggestions strip). Apps wanting numeric PINs that
    // still mask the input should layer their own masking on a Number keyboard.
    val keyboardType = if (isSecure) {
        KeyboardType.Password
    } else when (node.props["keyboard"] as? String) {
        "number"  -> KeyboardType.Number
        "decimal" -> KeyboardType.Decimal
        "email"   -> KeyboardType.Email
        "phone"   -> KeyboardType.Phone
        "url"     -> KeyboardType.Uri
        else      -> KeyboardType.Text
    }
    // The input traits iOS's MobNode extension computes (MobInputEvents.swift),
    // from the same props. An address is typed literally, so the email and url
    // keyboards get neither capitals nor autocorrect; `uppercase` opens the
    // keyboard in caps and turns autocorrect off. Unset leaves Android's default.
    val uppercase = boolProp(node.props, "uppercase") == true
    val literalKeyboard = (node.props["keyboard"] as? String).let { it == "email" || it == "url" }
    val capitalization = when {
        uppercase -> KeyboardCapitalization.Characters
        literalKeyboard || node.props["autocapitalize"] == "none" -> KeyboardCapitalization.None
        else -> KeyboardCapitalization.Unspecified
    }
    val autoCorrectEnabled =
        if (uppercase || literalKeyboard || boolProp(node.props, "autocorrect") == false) false else null
    val accessibilityLabel = node.props["accessibility_label"] as? String

    // `lines: n` (n > 1) makes the field multi-line and n rows tall. Return
    // then inserts a newline, as on iOS, unless the screen asked for a
    // specific return key; on_submit is only meaningful single-line.
    val lines = intProp(node.props, "lines") ?: 1
    val multiline = lines > 1
    val imeAction = when (node.props["return_key"] as? String) {
        "next"   -> ImeAction.Next
        "go"     -> ImeAction.Go
        "search" -> ImeAction.Search
        "send"   -> ImeAction.Send
        "done"   -> ImeAction.Done
        else     -> if (multiline) ImeAction.Default else ImeAction.Done
    }

    // Elixir owns this value; the local copy exists only so typing feels instant.
    //
    // It used to be seeded with `remember(node.props["value"], slotEpoch)`,
    // which re-keys only when that string CHANGES or a navigation happens — so
    // a keystroke Elixir rejected was invisible, because the corrected value
    // equalled the previous one and the field went on showing what the BEAM
    // had already discarded. Clamping a number field to its max lands there.
    //
    // Adopting `incoming` on every recomposition is not the fix either: a
    // recomposition caused by local typing still carries the PREVIOUS tree's
    // props, so that would erase the keystroke that triggered it. The render
    // epoch advances exactly once per push from the BEAM, which is when its
    // value can be newer than ours.
    //
    // Can be, not is. Adopting every pushed value that disagreed with the field
    // rewound it during fast typing: each push carries the value as of the
    // keystroke that caused it, and the field is already further on. MobTextSync
    // tells those echoes apart from a value the BEAM actually changed (MOB-309).
    //
    // A field with no `value` prop is uncontrolled, and a render has nothing to
    // say about its text. Resyncing it to "" on every push erased each
    // character as soon as the screen re-rendered for any reason. iOS leaves
    // such a field alone too.
    //
    // State is keyed on the navigation epoch: the mount point survives
    // navigation (MOB-146), and without the key an uncontrolled field on the
    // next screen would inherit the text typed on this one.
    //
    // Saved, so text and selection survive an Activity recreate (MOB-620): the
    // BEAM keeps the screen, and an uncontrolled field's text exists only here.
    // See mobTextFieldSaver for what is saved and what a restore yields, and
    // MobBridge.savedStateScope for why the key carries more than the epoch.
    val controlled = node.props.containsKey("value")
    val incoming = node.props["value"] as? String ?: ""
    val epoch = LocalRenderEpoch.current
    val slotEpoch = MobBridge.LocalSlotEpoch.current
    val sync = remember(slotEpoch) { MobTextSync() }
    val editor = remember(slotEpoch) { MobTextEditor() }
    val fieldSaver = remember(isSecure, controlled, incoming) {
        mobTextFieldSaver(isSecure, incoming.takeIf { controlled })
    }
    var field by key(slotEpoch, MobBridge.savedStateScope) {
        rememberSaveable(saver = fieldSaver) {
            mutableStateOf(TextFieldValue(incoming, TextRange(incoming.length)))
        }
    }
    var seenEpoch by remember(slotEpoch) { mutableStateOf(epoch) }

    // Withholding on_change only stopped the BEAM hearing about edits: the
    // field stayed focusable and editable, looked live and went nowhere. The
    // Mishka number, OTP and mask inputs say `enabled: false`; `disabled: true`
    // is the spelling every other mob node uses. Either one disables it.
    val enabled = boolProp(node.props, "enabled") != false &&
        boolProp(node.props, "disabled") != true

    // Focus and the keyboard belong to the window, so a recreated Activity
    // starts with neither. `focus` follows the TextField's own focus. It is
    // not keyed on the epoch, because the TextField and its focus survive a
    // navigation (MOB-146). What a recreate should put back is a separate,
    // saved value: computed from `focus` and the window's IME insets when the
    // state is saved, FIELD_UNFOCUSED otherwise (mobFieldFocusSaver).
    val focus = remember { MobFieldFocus() }
    val focusSaver = remember(hostView, focus) { mobFieldFocusSaver(hostView, focus) }
    val restoredFocus = key(slotEpoch, MobBridge.savedStateScope) {
        rememberSaveable(saver = focusSaver) { FIELD_UNFOCUSED }
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(slotEpoch) {
        if (restoredFocus == FIELD_UNFOCUSED || !enabled) return@LaunchedEffect
        // Focusing starts an input session, which raises the keyboard. A field
        // the user had put the keyboard away from, or one typed into from a
        // hardware keyboard, gets it put away again once the session's show
        // has gone out; hidden in the same frame, the show lands after it.
        // Only while this field still has focus: the hide is the window's.
        focusRequester.requestFocus()
        if (restoredFocus == FIELD_FOCUSED) {
            repeat(KEYBOARD_SHOW_FRAMES) { withFrameNanos { } }
            if (focus.focused) keyboardController?.hide()
        }
    }

    if (epoch != seenEpoch) {
        seenEpoch = epoch
        if (controlled) {
            sync.rendered(incoming, field.text)?.let { adopted ->
                editor.reset()
                field = TextFieldValue(adopted, TextRange(adopted.length))
            }
        }
    }

    // Only fill width when explicitly asked. The unconditional fillMaxWidth
    // we used to apply broke layouts like ImperialInput's row of three
    // text_fields — the first field swallowed all the row's width and the
    // siblings got 0 px (silently invisible).
    val fillWidth = boolProp(node.props, "fill_width") ?: false
    val tfModifier = if (fillWidth) modifier.fillMaxWidth() else modifier

    // The web's `maxlength`, enforced in the field. A screen that truncates in
    // Elixir instead produces a value equal to the previous one, an unchanged
    // tree, and no repaint, so the field goes on showing what the BEAM threw
    // away (a 99/99/9999 mask accepting 999999999). Counted in UTF-16 units,
    // as the web and iOS count it.
    val maxLength = intProp(node.props, "max_length") ?: 0

    // `caret: "end"` pins the insertion point to the end of the text however
    // the field is tapped. A segmented code input draws its slots from the
    // value, so a tap on slot 1 that put the caret at index 0 sent the next
    // digits to the FRONT: typing 23 into "1" gave "231".
    val caretAtEnd = (node.props["caret"] as? String) == "end"

    // Material's indicator line under the text. `underline: false` removes it
    // for a field sitting inside someone else's box (the number field between
    // its steppers); a field that draws its own border loses it by default,
    // since the line would land inside the outline as a second border. iOS
    // never draws one.
    val drawsOwnBorder = longColorProp(node.props, "border_color") != null &&
        (floatProp(node.props, "border_width") ?: 0f) > 0f
    val underline = boolProp(node.props, "underline") ?: !drawsOwnBorder
    val indicator = if (underline) Color.Unspecified else Color.Transparent

    // Style props were serialised and ignored: no colors, shape or textStyle
    // were passed, so the theme's text_color, placeholder_color and
    // background never reached the field (MOB-197, MOB-237). An unset prop is
    // Color.Unspecified, which `copy` reads as "keep Material's default".
    val textColor = colorProp(node.props, "text_color")
    val placeholderColor = colorProp(node.props, "placeholder_color")
    val background = colorProp(node.props, "background")
    // The caret follows the text unless told otherwise, so a field with
    // transparent text (the OTP overlay) does not blink a cursor over the
    // slots drawn behind it.
    val caretColor = colorProp(node.props, "caret_color").takeOrElse { textColor }
    // A pinned caret also hides the selection handle: dragging it could not
    // move the caret anyway. Passed through the colors, not a
    // CompositionLocalProvider: M3's TextField re-provides
    // LocalTextSelectionColors from its colors, which would override ours.
    val selectionColors = if (caretAtEnd) {
        TextSelectionColors(handleColor = Color.Transparent, backgroundColor = Color.Transparent)
    } else {
        LocalTextSelectionColors.current
    }
    val fieldColors = TextFieldDefaults.colors(selectionColors = selectionColors).copy(
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        disabledTextColor = if (textColor.isSpecified) textColor.copy(alpha = textColor.alpha * 0.38f) else textColor,
        focusedContainerColor = background,
        unfocusedContainerColor = background,
        disabledContainerColor = background,
        cursorColor = caretColor,
        focusedIndicatorColor = indicator,
        unfocusedIndicatorColor = indicator,
        disabledIndicatorColor = indicator,
        focusedPlaceholderColor = placeholderColor,
        unfocusedPlaceholderColor = placeholderColor,
        disabledPlaceholderColor = placeholderColor,
    )

    // The same type props `:text` reads (MOB-237).
    val baseStyle = LocalTextStyle.current
    val fontSize = sizeProp(node.props, "text_size")
    val letterSpacing = floatProp(node.props, "letter_spacing")
    val fieldStyle = baseStyle.copy(
        textAlign = textAlignProp(node.props) ?: baseStyle.textAlign,
        fontSize = if (fontSize != TextUnit.Unspecified) fontSize else baseStyle.fontSize,
        fontWeight = fontWeightProp(node.props) ?: baseStyle.fontWeight,
        fontStyle = if (boolProp(node.props, "italic") == true) FontStyle.Italic else baseStyle.fontStyle,
        fontFamily = fontFamilyProp(node.props, LocalContext.current) ?: baseStyle.fontFamily,
        letterSpacing = letterSpacing?.sp ?: baseStyle.letterSpacing,
    )

    // M3's filled field rounds its top corners only; a node with its own
    // radius gets that radius on all four, matching the background
    // nodeModifier already painted behind it.
    val shape = floatProp(node.props, "corner_radius")?.let { RoundedCornerShape(it.dp) }
        ?: TextFieldDefaults.shape

    TextField(
        value         = field,
        onValueChange = onValueChange@{ raw ->
            // `uppercase` and `max_length` (MobTextEditor): an over-long edit
            // is rejected outright, as a web input with maxlength does.
            val text = editor.edit(field.text, raw.text, raw.composition != null, uppercase, maxLength)
                ?: return@onValueChange
            val new = if (text == raw.text) raw else
                TextFieldValue(text, TextRange(mobTextCaret(raw.selection.end, raw.text, text)))
            val textChanged = new.text != field.text
            field = if (caretAtEnd) new.copy(selection = TextRange(new.text.length)) else new
            // A caret move or an IME composition update is not an edit.
            if (textChanged) {
                changeHandle?.let {
                    sync.sent(new.text)
                    MobBridge.nativeSendChangeStr(it, new.text)
                }
            }
        },
        // In the field's own type and alignment, as iOS draws its prompt;
        // the colour comes from fieldColors' placeholder entries. Widened
        // only when aligned: the field sizes itself to its widest slot, so
        // a full-width placeholder would stretch every wrap-content field.
        placeholder   = {
            Text(
                placeholder,
                modifier = if (textAlignProp(node.props) != null) Modifier.fillMaxWidth() else Modifier,
                style = fieldStyle,
            )
        },
        modifier      = tfModifier
            .then(
                if (accessibilityLabel != null) Modifier.semantics { contentDescription = accessibilityLabel }
                else Modifier
            )
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                focus.focused = state.isFocused
                if (state.isFocused) {
                    // The tap that focused the field placed the caret too.
                    if (caretAtEnd) field = field.copy(selection = TextRange(field.text.length))
                    MobBridge.focusedFieldHost = WeakReference(hostView)
                    focusHandle?.let { MobBridge.nativeSendFocus(it) }
                } else {
                    blurHandle?.let { MobBridge.nativeSendBlur(it) }
                }
            },
        enabled         = enabled,
        textStyle       = fieldStyle,
        singleLine      = !multiline,
        minLines        = if (multiline) lines else 1,
        maxLines        = if (multiline) lines else 1,
        visualTransformation =
            if (isSecure) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            autoCorrectEnabled = autoCorrectEnabled,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onAny = {
            submitHandle?.let { MobBridge.nativeSendSubmit(it) }
            // dismiss for terminal actions; Next intentionally keeps keyboard open
            if (imeAction != ImeAction.Next) keyboardController?.hide()
        }),
        shape           = shape,
        colors          = fieldColors,
    )
}

/**
 * The text a field shows for the user's edit of [old] into [proposed], or null
 * to reject the edit and keep [old]: `uppercase` and `max_length` decided in
 * one pass, as iOS decides them (ios/MobTextEditRule.swift in mob).
 *
 * The text is uppercased first and [maxLength] measures the result, in UTF-16
 * units as the web counts, so a character that expands when uppercased
 * (ß → SS) and crosses the limit is rejected like any other over-long edit.
 * Only a lengthening edit is rejected: a longer value the screen set can still
 * be shortened. Values the screen sets never come through here; both props
 * apply to what the user types.
 */
internal fun mobTextEdit(old: String, proposed: String, uppercase: Boolean, maxLength: Int): String? {
    val text = if (uppercase) proposed.uppercase() else proposed
    if (maxLength > 0 && text.length > maxLength && text.length > old.length) return null
    return text
}

/**
 * Where the caret goes in [accepted], the text shown for [proposed], given its
 * offset [caret] in [proposed] (ios/MobTextEditRule.swift's `caret`).
 * Uppercased, it stays after the same character, even where characters before
 * or after it expanded (ß → SS); otherwise (an edit put back) it keeps its
 * distance from the end.
 */
internal fun mobTextCaret(caret: Int, proposed: String, accepted: String): Int {
    val at = caret.coerceIn(0, proposed.length)
    if (accepted == proposed.uppercase()) return proposed.substring(0, at).uppercase().length
    return (accepted.length - (proposed.length - at)).coerceAtLeast(0)
}

/**
 * Applies [mobTextEdit] to a field's edits around IME composition, as iOS
 * does. Composing text is not uppercased: rewriting it under the IME
 * duplicates or drops characters on some keyboards. The commit, which ends the
 * composition, is judged as one edit of the text before it, so a committed
 * `ß` that becomes `SS` past `max_length` puts that text back.
 */
internal class MobTextEditor {
    private var composeBase: String? = null

    /** The text to show for the user's edit of [shown] into [proposed], or null to ignore it. */
    fun edit(shown: String, proposed: String, composing: Boolean, uppercase: Boolean, maxLength: Int): String? {
        if (composing) {
            if (composeBase == null) composeBase = shown
            return mobTextEdit(shown, proposed, uppercase = false, maxLength = maxLength)
        }
        val base = composeBase ?: return mobTextEdit(shown, proposed, uppercase, maxLength)
        composeBase = null
        // Returned even when it is what the field shows, so a rejected commit
        // still ends the composition instead of being ignored with it.
        return mobTextEdit(base, proposed, uppercase, maxLength) ?: base
    }

    /** Forgets a composition the BEAM's value replaced. */
    fun reset() {
        composeBase = null
    }
}

/** Whether a text field's TextField has focus, as onFocusChanged last said. */
internal class MobFieldFocus(var focused: Boolean = false)

private const val KEYBOARD_SHOW_FRAMES = 2

private const val FIELD_UNFOCUSED = 0
private const val FIELD_FOCUSED = 1
private const val FIELD_FOCUSED_WITH_KEYBOARD = 2

/**
 * Saves what a recreated field should put back: nothing, focus, or focus with
 * the keyboard. The keyboard is read when the state is saved, not tracked:
 * only that moment matters, and tracking IME insets would recompose the field
 * whenever the keyboard came or went. The value a restore yields is the saved
 * one; a field that was never restored holds FIELD_UNFOCUSED.
 */
private fun mobFieldFocusSaver(view: View, focus: MobFieldFocus) = Saver<Int, Int>(
    save = {
        when {
            !focus.focused -> FIELD_UNFOCUSED
            ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true ->
                FIELD_FOCUSED_WITH_KEYBOARD
            else -> FIELD_FOCUSED
        }
    },
    restore = { it },
)

/**
 * Saves a text field's text and selection.
 *
 * A `secure` field saves nothing (null leaves it out of the saved state):
 * saved instance state leaves the process, and a password has no business
 * there. One saver for both, rather than `remember` for one and
 * `rememberSaveable` for the other, so a show/hide-password toggle keeps the
 * field's state instead of swapping it for a new one.
 *
 * [controlledValue] is the BEAM's current value for a controlled field, null
 * for an uncontrolled one. The BEAM can have moved on while the Activity was
 * gone, so a restored controlled field whose saved text differs takes the
 * BEAM's; the saved caret is kept only while the text still matches.
 */
private fun mobTextFieldSaver(secure: Boolean, controlledValue: String?) =
    Saver<MutableState<TextFieldValue>, Any>(
        save = { state -> if (secure) null else with(TextFieldValue.Saver) { save(state.value) } },
        restore = { saved ->
            val restored = TextFieldValue.Saver.restore(saved)
            val value = if (controlledValue != null && restored?.text != controlledValue) {
                TextFieldValue(controlledValue, TextRange(controlledValue.length))
            } else {
                restored ?: TextFieldValue()
            }
            mutableStateOf(value)
        },
    )

@Composable
private fun MobToggle(node: MobNode, modifier: Modifier) {
    val handle  = intProp(node.props, "on_change")
    val checked = boolProp(node.props, "value") ?: false
    val color   = colorProp(node.props, "color")
    val track   = colorProp(node.props, "track_color")
    // `color` tinted the THUMB alone, so a custom colour recoloured half the
    // control and left the track on the theme default — a two-tone switch nobody
    // asked for. `track_color` covers the other half. Each is applied only when
    // supplied, so an unset one keeps M3's default instead of being flattened to
    // Unspecified.
    val switchColors = when {
        color != Color.Unspecified && track != Color.Unspecified ->
            SwitchDefaults.colors(checkedThumbColor = color, checkedTrackColor = track)
        color != Color.Unspecified -> SwitchDefaults.colors(checkedThumbColor = color)
        track != Color.Unspecified -> SwitchDefaults.colors(checkedTrackColor = track)
        else -> SwitchDefaults.colors()
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        node.props["label"]?.let {
            Text(text = it as String, modifier = Modifier.weight(1f))
        }
        Switch(
            checked         = checked,
            onCheckedChange = { new -> handle?.let { MobBridge.nativeSendChangeBool(it, new) } },
            colors          = switchColors,
        )
    }
}

@Composable
private fun MobSlider(node: MobNode, modifier: Modifier) {
    val vertical = node.props["orientation"] as? String == "vertical"

    // A vertical slider is a horizontal one turned a quarter turn. `rotate`
    // transforms the drawing AND the pointer input, so the drag still tracks the
    // finger; it does not change the measured bounds, so the rotated control is
    // parked inside a Box that is as tall as the track is long.
    if (vertical) {
        val len = floatProp(node.props, "length") ?: 160f
        Box(
            modifier = modifier.height(len.dp).width(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            MobSliderBody(node, Modifier.width(len.dp).rotate(-90f))
        }
    } else {
        MobSliderBody(node, modifier.fillMaxWidth())
    }
}

@Composable
private fun MobSliderBody(node: MobNode, modifier: Modifier) {
    val handle   = intProp(node.props, "on_change")
    val minVal   = floatProp(node.props, "min") ?: 0f
    val maxVal   = floatProp(node.props, "max") ?: 1f
    val color    = colorProp(node.props, "color")
    // Compose snaps natively when `steps` is set, which is the only way a
    // stepped slider feels right: without it the control is continuous, the
    // screen snaps the value and writes it back, and the resync below then
    // yanks the thumb to the snap point WHILE THE FINGER IS STILL DOWN. That
    // is the jump. `steps` counts the positions BETWEEN the endpoints, so a
    // 1..5 rating is 3, and 0 means continuous.
    val steps = intProp(node.props, "steps")?.coerceAtLeast(0) ?: 0
    val colors = if (color != Color.Unspecified)
        SliderDefaults.colors(thumbColor = color, activeTrackColor = color)
    else
        SliderDefaults.colors()

    val range = floatListProp(node.props, "values")
    if (range != null) {
        MobRangeSlider(node, modifier, range, minVal, maxVal, steps, colors, handle)
        return
    }

    // The value the screen last told us, and the one under the finger.
    //
    // Accepting an incoming value DURING a drag is what made the thumb stutter:
    // every move sends a value to the BEAM, which re-renders the whole tree and
    // sends it back, and by the time that tree lands the finger has moved on —
    // so the "current" value in it is already stale and yanks the thumb
    // backwards. The next move pushes it forward again. Half a second of
    // fighting, once per frame, exactly like a controlled React input on a slow
    // round trip.
    //
    // So while `dragging` the thumb follows the finger alone. On release the
    // next render is accepted, which is when a screen that clamped, snapped or
    // rejected the value gets to move the thumb to the truth.
    val incomingVal = floatProp(node.props, "value") ?: minVal
    val epoch = LocalRenderEpoch.current
    var localVal by remember { mutableStateOf(incomingVal) }
    var seenEpoch by remember { mutableStateOf(-1) }
    var dragging by remember { mutableStateOf(false) }

    // Resync only between drags. Stamping the epoch mid-drag would consume the
    // one render that carries the BEAM's clamped/rejected final value, leaving
    // the thumb at the finger value until an unrelated push; reading `dragging`
    // here keeps this recomposing, so the release adopts it.
    if (!dragging && epoch != seenEpoch) {
        seenEpoch = epoch
        if (incomingVal != localVal) localVal = incomingVal
    }

    Slider(
        value         = localVal,
        onValueChange = { new ->
            dragging = true
            localVal = new
            handle?.let { MobBridge.nativeSendChangeFloat(it, new) }
        },
        onValueChangeFinished = { dragging = false },
        valueRange    = minVal..maxVal,
        steps         = steps,
        modifier      = modifier,
        colors        = colors,
    )
}

// Two thumbs, hand-built.
//
// Compose's RangeSlider cannot do push collision: it clamps the dragged thumb at
// the stationary one and then reports the CLAMPED value, so once they meet
// nothing says the finger is still pushing. This control owns its drag, so it
// always knows the pointer — which is the signal push needs, and is how the
// headless does it.
//
// The pair comes back as one `"lo,hi"` string; the change channel carries a
// single value otherwise.
@Composable
private fun MobRangeSlider(
    node: MobNode,
    modifier: Modifier,
    range: List<Float>,
    minVal: Float,
    maxVal: Float,
    steps: Int,
    colors: androidx.compose.material3.SliderColors,
    handle: Int?,
) {
    val gap = floatProp(node.props, "min_gap") ?: 0f
    val stop = (node.props["collision"] as? String) == "stop"
    val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f
    val stepSize = if (steps > 0) span / (steps + 1) else 0f

    val incoming = range[0] to range[1]
    val epoch = LocalRenderEpoch.current
    var local by remember { mutableStateOf(incoming) }
    var seenEpoch by remember { mutableStateOf(-1) }
    var dragging by remember { mutableStateOf(false) }
    var grabLo by remember { mutableStateOf(true) }

    // Between drags only — see MobSlider for why the epoch is not stamped
    // while a drag is in flight.
    if (!dragging && epoch != seenEpoch) {
        seenEpoch = epoch
        if (incoming != local) local = incoming
    }

    fun snap(v: Float): Float {
        val clamped = v.coerceIn(minVal, maxVal)
        if (stepSize <= 0f) return clamped
        return (minVal + Math.round((clamped - minVal) / stepSize) * stepSize)
            .coerceIn(minVal, maxVal)
    }

    // Apply the gap using the FINGER's target, not a clamped one — the whole
    // point of owning the drag.
    fun place(target: Float): Pair<Float, Float> {
        val (lo, hi) = local
        return if (grabLo) {
            val newLo = snap(target)
            if (hi - newLo >= gap) newLo to hi
            else if (stop) minOf(newLo, hi - gap).coerceAtLeast(minVal) to hi
            else {
                val pushedHi = (newLo + gap).coerceAtMost(maxVal)
                (pushedHi - gap) to pushedHi
            }
        } else {
            val newHi = snap(target)
            if (newHi - lo >= gap) lo to newHi
            else if (stop) lo to maxOf(newHi, lo + gap).coerceAtMost(maxVal)
            else {
                val pushedLo = (newHi - gap).coerceAtLeast(minVal)
                pushedLo to (pushedLo + gap)
            }
        }
    }

    val track = colors.disabledInactiveTrackColor
    val accent = colors.thumbColor

    // Every render re-registers handles; the pointerInput lambda is keyed on
    // geometry, not on the handle, so it must read the current one.
    val liveHandle by rememberUpdatedState(handle)

    Canvas(
        modifier = modifier
            .height(44.dp)
            .pointerInput(gap, stop, minVal, maxVal, steps) {
                fun toValue(x: Float) = minVal + (x / size.width.toFloat()) * span
                detectDragGestures(
                    onDragStart = { off ->
                        val v = toValue(off.x)
                        grabLo = kotlin.math.abs(v - local.first) <= kotlin.math.abs(v - local.second)
                        dragging = true
                        local = place(v)
                        liveHandle?.let {
                            MobBridge.nativeSendChangeStr(it, "${local.first},${local.second}")
                        }
                    },
                    onDrag = { change, _ ->
                        local = place(toValue(change.position.x))
                        liveHandle?.let {
                            MobBridge.nativeSendChangeStr(it, "${local.first},${local.second}")
                        }
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                )
            }
    ) {
        val y = size.height / 2f
        val loX = ((local.first - minVal) / span) * size.width
        val hiX = ((local.second - minVal) / span) * size.width
        drawLine(track, Offset(0f, y), Offset(size.width, y), strokeWidth = 10f, cap = StrokeCap.Round)
        drawLine(accent, Offset(loX, y), Offset(hiX, y), strokeWidth = 10f, cap = StrokeCap.Round)
        drawCircle(accent, radius = 22f, center = Offset(loX, y))
        drawCircle(accent, radius = 22f, center = Offset(hiX, y))
    }
}

private fun floatListProp(props: Map<String, Any?>, key: String): List<Float>? {
    val raw = when (val v = props[key]) {
        is List<*> -> v.mapNotNull { (it as? Number)?.toFloat() }
        is JSONArray -> (0 until v.length()).mapNotNull { (v.get(it) as? Number)?.toFloat() }
        else -> null
    }
    return raw?.takeIf { it.size >= 2 }?.let { listOf(it[0], it[1]) }
}

@Composable
private fun MobDivider(node: MobNode, modifier: Modifier) {
    val thickness = floatProp(node.props, "thickness") ?: 1f
    val color     = colorProp(node.props, "color")
    HorizontalDivider(
        modifier  = modifier,
        thickness = thickness.dp,
        color     = if (color != Color.Unspecified) color else DividerDefaults.color,
    )
}

// A row/column child's flex weight: an explicit `weight`, else 1 for a spacer
// without a positive `size`, which fills the free main-axis space as on iOS
// (MobRootView treats a spacer of size <= 0 as a flexible Spacer()).
private fun mobChildWeight(child: MobNode): Float? =
    floatProp(child.props, "weight")
        ?: if (child.type == "spacer" && mobSpacerSize(child) == null) 1f else null

private fun mobSpacerSize(node: MobNode): Float? = floatProp(node.props, "size")?.takeIf { it > 0f }

@Composable
private fun MobSpacer(node: MobNode, modifier: Modifier) {
    val size = mobSpacerSize(node)
    // size() sets both width and height so Spacer works as a gap in both Column and Row.
    Spacer(modifier = if (size != null) modifier.size(size.dp) else modifier)
}

@Composable
private fun MobProgress(node: MobNode, modifier: Modifier) {
    val value = floatProp(node.props, "value")
    val color = colorProp(node.props, "color")
    val trackColor = if (color != Color.Unspecified) color else Color.Unspecified

    if (value != null) {
        LinearProgressIndicator(
            progress    = { value },
            modifier    = modifier.fillMaxWidth(),
            color       = if (trackColor != Color.Unspecified) trackColor else Color.Unspecified,
            // Not in the mob_new template (mob_new#179): Material 3's new default isn't themed by MobTheme.
            trackColor  = MaterialTheme.colorScheme.surfaceVariant,
        )
    } else {
        LinearProgressIndicator(
            modifier = modifier.fillMaxWidth(),
            color    = if (trackColor != Color.Unspecified) trackColor else Color.Unspecified,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
private fun MobImage(node: MobNode, modifier: Modifier) {
    val src          = node.props["src"] as? String
    val contentScale = when (node.props["content_mode"] as? String) {
        "fill"    -> ContentScale.Crop
        "stretch" -> ContentScale.FillBounds
        else      -> ContentScale.Fit
    }
    val cornerRadius = floatProp(node.props, "corner_radius") ?: 0f
    val fixedWidth   = floatProp(node.props, "width")
    val fixedHeight  = floatProp(node.props, "height")

    // Coil's AsyncImage expects a URL string for remote images or a File object for
    // local paths. Passing a bare path string as a model causes it to treat it as a
    // relative URL and fail silently. Detect local paths and wrap in File.
    val model: Any? = when {
        src == null -> null
        src.startsWith("http://") || src.startsWith("https://") -> src
        else -> java.io.File(src)
    }

    var m = modifier
    if (fixedWidth  != null) m = m.width(fixedWidth.dp)
    if (fixedHeight != null) m = m.height(fixedHeight.dp)
    if (cornerRadius > 0f)   m = m.clip(RoundedCornerShape(cornerRadius.dp))

    if (boolProp(node.props, "zoomable") == true) {
        val maxZoom = (floatProp(node.props, "max_zoom") ?: 4f).coerceAtLeast(1f)
        val doubleTapZoom = (floatProp(node.props, "double_tap_zoom") ?: 2.5f).coerceIn(1f, maxZoom)
        MobZoomableImage(model, src, maxZoom, doubleTapZoom, imageColorFilter(node.props), m)
        return
    }

    AsyncImage(
        model              = model,
        contentDescription = null,
        contentScale       = contentScale,
        colorFilter        = imageColorFilter(node.props),
        modifier           = m,
    )
}

// `grayscale` and `tint` on :image, for both the plain and the zoomable one.
private fun imageColorFilter(props: Map<String, Any?>): ColorFilter? =
    mobImageColorMatrix(boolProp(props, "grayscale") == true, longColorProp(props, "tint"))
        ?.let { ColorFilter.colorMatrix(it) }

/**
 * `zoomable: true` on :image. Pinch zooms about the pinch (1x..maxZoom), a
 * double tap zooms to doubleTapZoom about the tapped point and a second one
 * goes back to 1x, one finger pans while zoomed in. All native: a gesture that
 * waited on the BEAM for every frame could not track a finger.
 *
 * The frame is the zoom viewport, so it fills the space it is offered (an
 * unbounded axis follows the picture's aspect ratio, as AsyncImage's own
 * sizing does); the picture is aspect-fitted inside it. The gesture detector
 * sits BEFORE graphicsLayer in the chain, so pointer positions are in the
 * frame's untransformed coordinates, and clipToBounds keeps the zoomed picture
 * inside the frame.
 *
 * Contract with a parent scroll or pager: one-finger moves are consumed only
 * while zoomed in, and only past touch slop, so at 1x a drag reaches the
 * parent untouched. Downs and ups are never consumed, so an on_tap on the
 * node or an ancestor (a clickable outside this one) still sees every tap,
 * both taps of a double tap included.
 */
@Composable
private fun MobZoomableImage(
    model: Any?,
    src: String?,
    maxZoom: Float,
    doubleTapZoom: Float,
    colorFilter: ColorFilter?,
    modifier: Modifier,
) {
    // Zoom belongs to one picture: a new src starts again at 1x.
    var scale by remember(src) { mutableStateOf(1f) }
    var offset by remember(src) { mutableStateOf(Offset.Zero) }
    // The decoded picture's size, for its aspect ratio. Unspecified until loaded.
    var picture by remember(src) { mutableStateOf(ComposeSize.Unspecified) }
    var frame by remember { mutableStateOf(IntSize.Zero) }
    var zoomAnimation by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Panning limit at zoom s: half of however far the zoomed, aspect-fitted
    // picture overhangs the frame on each axis, so its edge never comes inside
    // the frame's edge. Where it does not overhang, it stays centred.
    fun clamp(o: Offset, s: Float): Offset {
        val fw = frame.width.toFloat()
        val fh = frame.height.toFloat()
        if (fw <= 0f || fh <= 0f) return Offset.Zero
        // Size.width throws on Unspecified, so test that first. A picture not
        // loaded yet (or with no intrinsic size) clamps against the frame.
        val known = picture != ComposeSize.Unspecified && picture.width > 0f && picture.height > 0f
        val fit = if (known) minOf(fw / picture.width, fh / picture.height) else null
        val cw = if (fit != null) picture.width * fit else fw
        val ch = if (fit != null) picture.height * fit else fh
        val maxX = ((cw * s - fw) / 2f).coerceAtLeast(0f)
        val maxY = ((ch * s - fh) / 2f).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    // graphicsLayer scales about the frame's centre c, so a frame point p is
    // drawn at c + s * (p - c) + offset. Keeping the content under `focus`
    // fixed while going from scale s to s' = s * z gives
    // offset' = (focus - c) * (1 - z) + offset * z.
    fun offsetFor(focus: Offset, newScale: Float): Offset {
        val z = newScale / scale
        val c = Offset(frame.width / 2f, frame.height / 2f)
        return (focus - c) * (1f - z) + offset * z
    }

    fun toggleZoom(focus: Offset) {
        val fromScale = scale
        val fromOffset = offset
        val toScale = if (scale > 1f) 1f else doubleTapZoom
        val toOffset = if (toScale == 1f) Offset.Zero else clamp(offsetFor(focus, toScale), toScale)
        zoomAnimation?.cancel()
        zoomAnimation = scope.launch {
            animate(0f, 1f) { f, _ ->
                scale = fromScale + (toScale - fromScale) * f
                // Clamped at every step: the bound is not linear in the scale,
                // and an animation cut short by a new touch must leave the
                // picture in range.
                offset = clamp(fromOffset + (toOffset - fromOffset) * f, scale)
            }
        }
    }

    // Up to 4096 px on the long side, never upscaled (INEXACT): zooming in
    // needs more pixels than the frame, which is all AsyncImage would otherwise
    // decode, and 4096 x 4096 ARGB stays under the 100 MB a Canvas will draw.
    val request = remember(model) {
        ImageRequest.Builder(context)
            .data(model)
            .size(4096)
            .precision(Precision.INEXACT)
            .build()
    }

    AsyncImage(
        model              = request,
        contentDescription = null,
        contentScale       = ContentScale.Fit,
        colorFilter        = colorFilter,
        onSuccess          = {
            picture = it.painter.intrinsicSize
            offset = clamp(offset, scale)
        },
        modifier           = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged {
                frame = it
                offset = clamp(offset, scale)
            }
            .pointerInput(src, maxZoom, doubleTapZoom) {
                // Uptime of the previous tap's up; 0 when the next tap cannot
                // be the second of a double tap.
                var lastTapUp = 0L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    zoomAnimation?.cancel()
                    var travel = Offset.Zero
                    var panning = false
                    var tap = true
                    var upTime = down.uptimeMillis
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers >= 2) {
                            tap = false
                            val newScale = (scale * event.calculateZoom()).coerceIn(1f, maxZoom)
                            val focus = event.calculateCentroid(useCurrent = false)
                            offset = clamp(offsetFor(focus, newScale) + event.calculatePan(), newScale)
                            scale = newScale
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (fingers == 1) {
                            val pan = event.calculatePan()
                            if (!panning) {
                                travel += pan
                                panning = travel.getDistance() > viewConfiguration.touchSlop
                            }
                            if (panning) tap = false
                            if (panning && scale > 1f) {
                                offset = clamp(offset + pan, scale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                        upTime = event.changes.firstOrNull()?.uptimeMillis ?: upTime
                        // An up something else consumed, or the one Compose makes
                        // up for a cancelled gesture, is not a tap.
                        if (event.changes.any { !it.pressed && it.previousPressed && it.isConsumed }) tap = false
                    } while (event.changes.any { it.pressed })

                    val quick = upTime - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
                    lastTapUp = when {
                        !tap || !quick -> 0L
                        lastTapUp != 0L &&
                            down.uptimeMillis - lastTapUp <= viewConfiguration.doubleTapTimeoutMillis -> {
                            toggleZoom(down.position)
                            0L
                        }
                        else -> upTime
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
    )
}

@Composable
private fun MobIcon(node: MobNode, modifier: Modifier) {
    val name        = node.props["name"] as? String ?: "questionmark"
    val tint        = colorProp(node.props, "text_color")
    val fontSizeSp  = sizeProp(node.props, "text_size")
    val sizeDp      = if (fontSizeSp != androidx.compose.ui.unit.TextUnit.Unspecified)
        fontSizeSp.value.dp else 24.dp
    val description = node.props["text"] as? String

    // See MobText: RenderNodeInner already installed the on_tap clickable, and a
    // second one here would be innermost, shadowing it along with its `enabled`
    // handling and padded hit area, and swallowing the down that on_long_press
    // needs.
    val baseMod = modifier

    Icon(
        imageVector       = materialIconFor(name),
        contentDescription = description,
        // An unset tint has to be the content colour, not Unspecified: Icon
        // reads Unspecified as "no tint", and the Material vectors are filled
        // black, which vanishes on a dark theme like unstyled text did (MOB-120).
        tint              = tint.takeOrElse { LocalContentColor.current },
        modifier          = baseMod.size(sizeDp),
    )
}

// Logical icon name → Material icon. Names mirror MobRootView.swift's
// sfSymbolName/1 so the same `name:` prop renders an Apple-styled icon on iOS
// and a Material-styled icon on Android. Unknown names fall back to a "?".
private fun materialIconFor(logical: String): androidx.compose.ui.graphics.vector.ImageVector =
    when (logical) {
        "settings"        -> Icons.Filled.Settings
        "back"            -> Icons.Filled.ArrowBack
        "forward"         -> Icons.Filled.ArrowForward
        "close"           -> Icons.Filled.Close
        "add"             -> Icons.Filled.Add
        "remove"          -> Icons.Filled.Remove
        "edit"            -> Icons.Filled.Edit
        "check"           -> Icons.Filled.Check
        "chevron_right"   -> Icons.Filled.ChevronRight
        "chevron_left"    -> Icons.Filled.ChevronLeft
        "chevron_up"      -> Icons.Filled.KeyboardArrowUp
        "chevron_down"    -> Icons.Filled.ExpandMore
        "info"            -> Icons.Filled.Info
        "warning"         -> Icons.Filled.Warning
        "error"           -> Icons.Filled.Error
        "search"          -> Icons.Filled.Search
        "trash"           -> Icons.Filled.Delete
        "share"           -> Icons.Filled.Share
        "more"            -> Icons.Filled.MoreVert
        "menu"            -> Icons.Filled.Menu
        "refresh"         -> Icons.Filled.Refresh
        "favorite"        -> Icons.Filled.FavoriteBorder
        "favorite_filled" -> Icons.Filled.Favorite
        "star"            -> Icons.Filled.StarBorder
        "star_filled"     -> Icons.Filled.Star
        "user"            -> Icons.Filled.Person
        "home"            -> Icons.Filled.Home
        "expand_more"     -> Icons.Filled.ExpandMore
        "expand_less"     -> Icons.Filled.ExpandLess
        else              -> Icons.Filled.QuestionMark
    }

@Composable
private fun MobCameraPreview(node: MobNode, modifier: Modifier) {
    val facingStr  = (node.props["facing"] as? String) ?: "back"
    val cameraSelector = if (facingStr == "front")
        CameraSelector.DEFAULT_FRONT_CAMERA
    else
        CameraSelector.DEFAULT_BACK_CAMERA
    val context        = LocalContext.current
    val lifecycleOwner = context as LifecycleOwner

    // PreviewView is held in remember so the LaunchedEffect can rebind to
    // the same surface provider across recompositions. COMPATIBLE mode
    // uses TextureView so the preview renders inside the normal Compose
    // Z-order — PERFORMANCE (default) uses SurfaceView which punches
    // through above Compose and hides any overlay drawn on top of the
    // camera (e.g. bounding boxes, status text). FILL_CENTER center-crops
    // the camera image to fill the view.
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Bind in a LaunchedEffect keyed only on cameraSelector — NOT in
    // AndroidView's update block. The update block re-runs on every
    // recomposition, so wiring the bind there caused continual
    // unbindAll/bind cycles whenever any sibling state ticked (e.g. an
    // FPS counter), making the TextureView surface flicker and fight
    // with overlays.
    LaunchedEffect(cameraSelector) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val provider = providerFuture.get()
            MobBridge.previewCameraProvider = provider
            val preview = CameraPreview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val useCases = mutableListOf<UseCase>(preview)
            try {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, cameraSelector, *useCases.toTypedArray())
            } catch (e: Exception) {
                Log.e("MobCamera", "bindToLifecycle failed: ${e.message}")
            }
        }, context.mainExecutor)
    }

    // clipToBounds keeps the TextureView's surface texture from bleeding
    // past the AndroidView's declared layout bounds; without it, sibling
    // Compose nodes adjacent to the preview can be overdrawn by the
    // camera surface.
    AndroidView(modifier = modifier.clipToBounds(), factory = { previewView })
}

private val MOB_JS_SHIM = """
(function(){
  if(window.mob)return;
  var _h=[];
  window.mob={
    send:function(d){MobNative.postMessage(JSON.stringify(d));},
    onMessage:function(h){_h.push(h);return function(){_h=_h.filter(function(x){return x!==h;});};},
    _dispatch:function(j){try{var d=JSON.parse(j);_h.forEach(function(h){h(d);});}catch(e){}}
  };
})();
""".trimIndent()

// The JS bridge needs Android System WebView 83+ (WebViewCompat's web message
// listener). Checked once per process; on an older WebView pages load but
// can't message the screen.
private val mobWebMessageListenerSupported: Boolean by lazy {
    WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER).also { supported ->
        if (!supported) {
            Log.w("MobBridge", "webview: this WebView has no web message listener (needs 83+); window.mob.send is not connected")
        }
    }
}

@Composable
private fun MobWebView(node: MobNode, modifier: Modifier) {
    val request = MobWebViewRequest.from(
        url = node.props["url"] as? String,
        allow = node.props["allow"] as? String,
    )
    if (request.isIdle) return
    val title = node.props["title"] as? String

    key(request) {
        MobWebViewSlot(request, title, modifier)
    }
}

@Composable
private fun MobWebViewSlot(
    request: MobWebViewRequest,
    title: String?,
    modifier: Modifier,
) {
    val lifecycle = remember { MobWebViewLifecycle(request) }

    // File-chooser plumbing for HTML <input type="file"> inside the WebView
    // (e.g. Livebook's Upload import, attachments). Without a WebChromeClient
    // that handles onShowFileChooser, tapping a file input does nothing.
    val filePathCallback =
        remember { mutableStateOf<android.webkit.ValueCallback<Array<android.net.Uri>>?>(null) }
    val fileChooserLauncher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val uris =
                android.webkit.WebChromeClient.FileChooserParams.parseResult(
                    result.resultCode,
                    result.data,
                )
            filePathCallback.value?.onReceiveValue(uris)
            filePathCallback.value = null
        }

    Column(modifier = modifier) {
        if (title != null) {
            Text(text = title, fontSize = 12.sp,
                 modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
        AndroidView(
            modifier = Modifier.weight(1f),
            factory  = { ctx ->
                android.webkit.WebView(ctx).apply {
                    // Fill the AndroidView's allocated bounds. Without explicit
                    // MATCH_PARENT layout params the WebView defaults to
                    // wrap_content, so a full-viewport web app (CSS 100vh/100%,
                    // e.g. an xterm.js terminal) measures its container as 0px
                    // and collapses to nothing. useWideViewPort +
                    // loadWithOverviewMode make the WebView honour the page's
                    // viewport meta so vh units resolve correctly.
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    // window.mob.send → MobNative.postMessage. Injected into
                    // every frame (no origin rule fits `allow`'s URL prefixes),
                    // so the listener keeps only the main frame's messages, from
                    // an origin `allow` admits (MOB-634). Runs on the UI thread.
                    if (mobWebMessageListenerSupported) {
                        WebViewCompat.addWebMessageListener(this, "MobNative", setOf("*")) {
                                _, message, sourceOrigin, isMainFrame, _ ->
                            val origin = sourceOrigin.toString()
                            val json =
                                if (message.type == WebMessageCompat.TYPE_STRING) message.data else null
                            val drop = when {
                                !lifecycle.request.acceptsMessage(isMainFrame, origin) ->
                                    if (isMainFrame) "allow doesn't cover the page" else "it came from an iframe"
                                json == null -> "it isn't a string"
                                else -> null
                            }
                            if (drop == null && json != null) {
                                MobBridge.nativeDeliverWebViewMessage(0L, json)
                            } else {
                                Log.w("MobBridge", "webview: dropped a message from $origin: $drop")
                            }
                        }
                    }
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun onPageFinished(view: android.webkit.WebView, pageUrl: String) {
                            view.evaluateJavascript(MOB_JS_SHIM, null)
                        }
                        override fun shouldOverrideUrlLoading(
                            view: android.webkit.WebView,
                            request: android.webkit.WebResourceRequest
                        ): Boolean {
                            val reqUrl = request.url.toString()
                            if (lifecycle.request.allows(reqUrl)) return false
                            MobBridge.nativeDeliverWebViewBlocked(0L, reqUrl)
                            return true
                        }
                    }
                    webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onShowFileChooser(
                            webView: android.webkit.WebView?,
                            callback: android.webkit.ValueCallback<Array<android.net.Uri>>?,
                            params: android.webkit.WebChromeClient.FileChooserParams?,
                        ): Boolean {
                            // Cancel any in-flight chooser, then launch the picker the
                            // page asked for (params carries its accept/multiple flags).
                            filePathCallback.value?.onReceiveValue(null)
                            filePathCallback.value = callback
                            val intent = params?.createIntent()
                            return if (intent != null) {
                                try {
                                    fileChooserLauncher.launch(intent)
                                    true
                                } catch (e: Exception) {
                                    filePathCallback.value = null
                                    false
                                }
                            } else {
                                filePathCallback.value = null
                                false
                            }
                        }
                    }
                    MobBridge.webView = this
                }
            },
            update = { wv ->
                MobBridge.webView = wv
                lifecycle.apply { action ->
                    when (action) {
                        MobWebViewAction.IDLE -> Unit
                        MobWebViewAction.LOAD -> wv.loadUrl(lifecycle.request.requestedUrl)
                        MobWebViewAction.BLOCK -> {
                            MobBridge.nativeDeliverWebViewBlocked(
                                0L,
                                lifecycle.request.requestedUrl,
                            )
                        }
                    }
                }
            },
            onRelease = { wv ->
                lifecycle.release {
                    if (MobBridge.webView === wv) MobBridge.webView = null
                    filePathCallback.value?.onReceiveValue(null)
                    filePathCallback.value = null
                    if (mobWebMessageListenerSupported) {
                        WebViewCompat.removeWebMessageListener(wv, "MobNative")
                    }
                    wv.stopLoading()
                    wv.webViewClient = android.webkit.WebViewClient()
                    wv.webChromeClient = null
                    wv.destroy()
                }
            }
        )
    }
}

// ── Canvas (Mob.Canvas declarative draw spec) ───────────────────────────────
// Renders the node.props["draw"] list via Compose Canvas. Each op is a
// Map<String, Any?> with an "op" key plus op-specific fields, pre-resolved
// by the Elixir renderer (color tokens already converted to ARGB integers).
@Composable
private fun MobCanvas(node: MobNode, modifier: Modifier) {
    val width = floatProp(node.props, "width") ?: 0f
    val height = floatProp(node.props, "height") ?: 0f
    @Suppress("UNCHECKED_CAST")
    val ops: List<Map<String, Any?>> = when (val raw = node.props["draw"]) {
        is JSONArray -> (0 until raw.length()).map { i -> jsonObjectToMap(raw.getJSONObject(i)) }
        is List<*>   -> raw as List<Map<String, Any?>>
        else         -> emptyList()
    }

    val sized = if (width > 0f && height > 0f) {
        modifier.size(width.dp, height.dp)
    } else {
        modifier
    }

    // on_drag is canvas-only, matching iOS, where the DragGesture lives on the
    // canvas view and nowhere else.
    //
    // One sanctioned divergence: iOS uses DragGesture(minimumDistance: 0) so a
    // stationary tap registers as a zero-length began/ended pair (a dot on a
    // drawing canvas). detectDragGestures only starts after touch slop, so a
    // bare tap emits nothing here. The iOS source already documents this as the
    // expected Android behaviour rather than a defect.
    val dragHandle = intProp(node.props, "on_drag")
    ApplyThrottleConfig(node.props, dragHandle, "drag_config")
    // Deliberately NOT keyed on the handle. on_drag emits continuously, each
    // message re-renders the screen, and every render re-registers the tap
    // table with fresh handle ints. Keying on the handle therefore cancels the
    // gesture coroutine one sample into the drag: `began` and a single
    // `dragging` arrive, then onDragEnd never runs and the drag never closes.
    // Key on nothing and read the current handle through a snapshot instead.
    val liveDragHandle by rememberUpdatedState(dragHandle)
    val dragged = if (dragHandle == null) sized else {
        sized.pointerInput(Unit) {
            var startX = 0f
            var startY = 0f
            // Last reported position, so the closing event carries where the
            // finger actually ended and the total translation — iOS's onEnded
            // reads value.location/value.translation, not the drag origin.
            var curX = 0f
            var curY = 0f
            // Compose reports pixels; the canvas draws in dp and iOS reports
            // points. Emitting raw pixels would scale every coordinate by the
            // device's density and put the drag in a different space than the
            // drawing it is meant to steer.
            fun emit(px: Float, py: Float, phase: String) {
                val h = liveDragHandle ?: return
                MobBridge.nativeSendDrag(
                    h,
                    px.toDp().value.toDouble(), py.toDp().value.toDouble(),
                    (px - startX).toDp().value.toDouble(),
                    (py - startY).toDp().value.toDouble(),
                    phase
                )
            }
            detectDragGestures(
                onDragStart = { off ->
                    startX = off.x
                    startY = off.y
                    curX = off.x
                    curY = off.y
                    emit(off.x, off.y, "began")
                },
                onDragEnd = { emit(curX, curY, "ended") },
                // A cancelled drag still has to close, or a listener that opened
                // state on "began" never gets told to release it.
                onDragCancel = { emit(curX, curY, "ended") }
            ) { change, _ ->
                curX = change.position.x
                curY = change.position.y
                emit(curX, curY, "dragging")
                change.consume()
            }
        }
    }

    // clipToBounds so canvas ops that draw outside the declared width/height
    // don't paint over sibling nodes stacked below (MOB-256). SwiftUI's
    // Canvas clips by default; Compose's does not. MishkaSemiCircleProgress
    // is one composite that relies on the clip: its `Mob.Canvas.arc(cx, cy,
    // r, 180, 360)` draws a full-radius arc centred at (size/2, size/2)
    // inside a Box whose height is only `size * 0.54`, so the bottom half of
    // the arc is meant to be cropped away. Without clipping on Android, the
    // full circle draws through the caption Text below the gauge.
    Canvas(modifier = dragged.clipToBounds()) {
        ops.forEach { op -> drawCanvasOp(op) }
    }
}

private fun DrawScope.drawCanvasOp(op: Map<String, Any?>) {
    val opName = op["op"] as? String ?: return
    val color = canvasColor(op["color"])
    val opacity = (op["opacity"] as? Double)?.toFloat() ?: 1f
    val isFill = (op["fill"] as? Boolean) ?: false
    val stroke = canvasStroke(op)

    when (opName) {
        "line" -> drawLine(
            color = color,
            start = Offset(canvasFloat(op["x1"]), canvasFloat(op["y1"])),
            end = Offset(canvasFloat(op["x2"]), canvasFloat(op["y2"])),
            strokeWidth = stroke.width,
            cap = stroke.cap,
            pathEffect = stroke.pathEffect,
            alpha = opacity
        )

        "circle" -> {
            val center = Offset(canvasFloat(op["x"]), canvasFloat(op["y"]))
            val radius = canvasFloat(op["r"])
            if (isFill) {
                drawCircle(color = color, radius = radius, center = center, alpha = opacity)
            } else {
                drawCircle(color = color, radius = radius, center = center, alpha = opacity, style = stroke)
            }
        }

        "ellipse" -> {
            val cx = canvasFloat(op["x"])
            val cy = canvasFloat(op["y"])
            val rx = canvasFloat(op["rx"])
            val ry = canvasFloat(op["ry"])
            val topLeft = Offset(cx - rx, cy - ry)
            val size = ComposeSize(rx * 2, ry * 2)
            if (isFill) {
                drawOval(color = color, topLeft = topLeft, size = size, alpha = opacity)
            } else {
                drawOval(color = color, topLeft = topLeft, size = size, alpha = opacity, style = stroke)
            }
        }

        "arc" -> {
            // Mob.Canvas arc: degrees, 0° to the right, sweeping clockwise.
            // Compose drawArc uses the same convention, so pass through.
            // start_deg / end_deg are ANGLES — do NOT run them through
            // canvasFloat, which converts dp to px and scales by device
            // density (e.g. 180° × 1.75 = 315 on a 2.75x screen).
            val cx = canvasFloat(op["x"])
            val cy = canvasFloat(op["y"])
            val r = canvasFloat(op["r"])
            val startDeg = numberFloat(op["start_deg"])
            val endDeg = numberFloat(op["end_deg"])
            drawArc(
                color = color,
                startAngle = startDeg,
                sweepAngle = endDeg - startDeg,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = ComposeSize(r * 2, r * 2),
                alpha = opacity,
                style = stroke
            )
        }

        "rect" -> {
            val topLeft = Offset(canvasFloat(op["x"]), canvasFloat(op["y"]))
            val size = ComposeSize(canvasFloat(op["w"]), canvasFloat(op["h"]))
            val radius = canvasFloat(op["radius"])
            if (radius > 0f) {
                val cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                if (isFill) {
                    drawRoundRect(color = color, topLeft = topLeft, size = size,
                        cornerRadius = cornerRadius, alpha = opacity)
                } else {
                    drawRoundRect(color = color, topLeft = topLeft, size = size,
                        cornerRadius = cornerRadius, alpha = opacity, style = stroke)
                }
            } else {
                if (isFill) {
                    drawRect(color = color, topLeft = topLeft, size = size, alpha = opacity)
                } else {
                    drawRect(color = color, topLeft = topLeft, size = size, alpha = opacity, style = stroke)
                }
            }
        }

        "path" -> {
            @Suppress("UNCHECKED_CAST")
            val pts = op["points"] as? List<List<Any?>> ?: return
            if (pts.isEmpty()) return
            val closed = (op["closed"] as? Boolean) ?: false
            val path = Path().apply {
                moveTo(canvasFloat(pts[0].getOrNull(0)), canvasFloat(pts[0].getOrNull(1)))
                for (i in 1 until pts.size) {
                    lineTo(canvasFloat(pts[i].getOrNull(0)), canvasFloat(pts[i].getOrNull(1)))
                }
                if (closed || isFill) close()
            }
            if (isFill) {
                drawPath(path = path, color = color, alpha = opacity)
            } else {
                drawPath(path = path, color = color, alpha = opacity, style = stroke)
            }
        }

        "text" -> {
            val str = op["text"] as? String ?: return
            val size = canvasFloat(op["size"])
            val anchor = op["anchor"] as? String ?: "start"
            val weight = op["weight"] as? String
            // Compose has no DrawScope text primitive prior to TextMeasurer; the
            // simplest cross-version path is the platform Canvas via drawIntoCanvas.
            // Anchor is handled by measuring with Paint and offsetting x.
            drawIntoCanvas { canvas ->
                val paint = Paint().apply {
                    isAntiAlias = true
                    textSize = size
                    this.color = color.toArgb()
                    alpha = (opacity * 255).toInt().coerceIn(0, 255)
                    typeface = canvasTypeface(weight)
                }
                val measured = paint.measureText(str)
                val x = canvasFloat(op["x"])
                val y = canvasFloat(op["y"])
                val drawX = when (anchor) {
                    "center" -> x - measured / 2f
                    "end"    -> x - measured
                    else     -> x
                }
                // Compose Canvas positions text by baseline; offset by font ascent
                // so y is the top edge (matches SwiftUI Canvas convention).
                val baseline = y - paint.fontMetrics.ascent
                canvas.nativeCanvas.drawText(str, drawX, baseline, paint)
            }
        }

        "image" -> {
            // Image asset rendering deferred — needs context-aware loading from the
            // app's drawable resources or asset catalog. Tracked separately.
        }
    }
}

// Canvas coordinates from BEAM are in dp (matching the canvas's declared
// width/height). Compose's DrawScope works in pixels, so convert dp→px here.
private fun DrawScope.canvasFloat(v: Any?): Float {
    val dp = when (v) {
        is Float  -> v
        is Double -> v.toFloat()
        is Int    -> v.toFloat()
        is Long   -> v.toFloat()
        else      -> 0f
    }
    return dp.dp.toPx()
}

// Plain Float — for values that are NOT screen coordinates (e.g. degrees).
// Skips the dp→px conversion; passing 180° through canvasFloat scales it by
// the device density (180 × 1.75 = 315 px "degrees" — a real bug we hit).
private fun numberFloat(v: Any?): Float = when (v) {
    is Float  -> v
    is Double -> v.toFloat()
    is Int    -> v.toFloat()
    is Long   -> v.toFloat()
    else      -> 0f
}

private fun canvasColor(v: Any?): Color = when (v) {
    is Long   -> Color(v.toInt())
    is Int    -> Color(v)
    is Double -> Color(v.toLong().toInt())
    is String -> {
        // Hex string fallback ("#rrggbb"). Pre-resolved ARGB integers are the
        // hot path; this is for raw color strings that bypass theme resolution.
        if (v.startsWith("#") && v.length == 7) {
            val rgb = v.substring(1).toLong(16)
            val r = ((rgb shr 16) and 0xFF).toInt()
            val g = ((rgb shr 8) and 0xFF).toInt()
            val b = (rgb and 0xFF).toInt()
            Color(red = r, green = g, blue = b)
        } else Color.Black
    }
    else      -> Color.Black
}

private fun DrawScope.canvasStroke(op: Map<String, Any?>): Stroke {
    val width = canvasFloat(op["width"]).let { if (it > 0f) it else 1f }
    val cap = when (op["cap"] as? String) {
        "round"  -> StrokeCap.Round
        "square" -> StrokeCap.Square
        else     -> StrokeCap.Butt
    }
    val join = when (op["join"] as? String) {
        "round" -> StrokeJoin.Round
        "bevel" -> StrokeJoin.Bevel
        else    -> StrokeJoin.Miter
    }
    @Suppress("UNCHECKED_CAST")
    val dashList = (op["dash"] as? List<Any?>)?.map { canvasFloat(it) }?.toFloatArray()
    val pathEffect = if (dashList != null && dashList.isNotEmpty()) {
        PathEffect.dashPathEffect(dashList, 0f)
    } else null
    return Stroke(width = width, cap = cap, join = join, pathEffect = pathEffect)
}

private fun canvasTypeface(weight: String?): Typeface = when (weight) {
    "bold", "semibold", "medium" -> Typeface.DEFAULT_BOLD
    else -> Typeface.DEFAULT
}

// ── GpuView ──────────────────────────────────────────────────────────────
//
// Fragment-shader-driven GPU surface: a TextureView drawn with GLES 3.0
// (see MobGpuTextureView for why not a GLSurfaceView).
// Mirrors the iOS Mob.GpuView (MTKView + Metal) — same component API on
// the BEAM side; the shader source is GLSL ES 3.0 instead of MSL.
//
// The host owns the vertex shader (a passthrough that emits a full-screen
// quad with a varying v_uv in (0..1)). The user supplies a fragment
// shader that declares:
//
//   #version 300 es
//   precision highp float;
//   in vec2 v_uv;
//   out vec4 frag_color;
//   layout(std140) uniform Uniforms { ... };
//
// Uniforms arrive as a positional list packed by BEAM in the order the
// user wrote them. We std140-pack into a UBO at GL_BIND_BUFFER_BASE
// index 0, which the shader reads as a Uniforms block.

@Composable
private fun MobGpuView(node: MobNode, modifier: Modifier) {
    val width = floatProp(node.props, "width") ?: 0f
    val height = floatProp(node.props, "height") ?: 0f

    val shaderSrc: String = when (val raw = node.props["shader"]) {
        is String -> raw
        is JSONObject -> raw.optString("android", "")
        is Map<*, *> -> (raw["android"] as? String) ?: ""
        else -> ""
    }

    val uniformBytes: ByteArray = packGpuUniforms(node.props["uniforms"])

    val sized = if (width > 0f && height > 0f) {
        modifier.size(width.dp, height.dp)
    } else {
        modifier
    }

    // Surface the GL renderer's compile-error state to Compose so we can
    // overlay it on the failed view (parity with iOS MobGpuView). The
    // renderer runs on MobGpuRenderThread; the callback bounces
    // back to the main thread via mutableStateOf to keep Compose happy.
    val compileError = remember { mutableStateOf<String?>(null) }

    Box(modifier = sized) {
        AndroidView(
            factory = { ctx ->
                MobGpuTextureView(ctx) { err ->
                    ctx.mainExecutor.execute { compileError.value = err }
                }.also { v ->
                    v.applyShader(shaderSrc)
                    v.applyUniforms(uniformBytes)
                }
            },
            update = { view ->
                view.applyShader(shaderSrc)
                view.applyUniforms(uniformBytes)
            }
        )
        compileError.value?.let { err ->
            // Translucent red overlay matches the iOS MobGpuView contract:
            // a broken shader stays visible (not invisible) and the error
            // text is right on top of the offending view.
            Text(
                text = err,
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0xC0FF0000))
                    .padding(8.dp),
                color = androidx.compose.ui.graphics.Color.White,
                fontSize = 12.sp
            )
        }
    }
}

// MobSheet — native modal bottom sheet backed by Material 3 ModalBottomSheet.
// Presentation is owned by `visible`, a Compose-`remember`ed boolean. The
// dispatch site keys this whole composable by the sheet's stable node id so a
// different sheet rendered into the same tree slot gets fresh presentation
// state. Without that boundary, a late dismiss callback from the old sheet can
// hide its replacement and its `dismissSent` flag can suppress the new
// sheet's callback. Sheets without an id keep the former slot-based behavior
// through the constant Unit fallback.
//
// Deliberately does NOT take the `m` (nodeModifier(node.props)-derived)
// modifier every other composable receives from RenderNodeInner — that
// modifier already has `background`/`corner_radius` baked in as
// `.background()`/`.clip()`, which would double up against
// ModalBottomSheet's own `containerColor`/`shape` params (it owns its
// container paint the same way M3's Button does, and can't take those
// via a modifier chain). Content-area props are read directly off
// `node.props` with those two keys stripped instead.
// Node types that install their own scrollable container. A sheet must not
// wrap these in another vertical scroll: Compose throws on a scrollable
// measured with infinite max height.
private fun isScrollableNode(node: MobNode): Boolean =
    node.type == "scroll" || node.type == "lazy_list" || node.children.any(::isScrollableNode)

internal class MobSheetPresentationState {
    var visible by mutableStateOf(true)
        private set

    private var active = true
    private var dismissSent = false

    fun deactivate() {
        active = false
    }

    fun dismiss(sendDismiss: () -> Unit) {
        if (!active) return

        visible = false
        if (!dismissSent) {
            dismissSent = true
            sendDismiss()
        }
    }
}

@Composable
internal fun MobSheetSlot(
    node: MobNode,
    content: @Composable (MobSheetPresentationState) -> Unit
) {
    val identityKey = MobNodeIdentity.keyFor(node)
    // The epoch joins the identity key for the same reason: an id-less sheet
    // dismissed on the outgoing screen would otherwise carry visible=false and
    // dismissSent=true into the incoming screen's sheet, which would then never
    // show and never fire :on_dismiss.
    key(identityKey ?: Unit, MobBridge.LocalSlotEpoch.current) {
        val presentation = remember { MobSheetPresentationState() }
        DisposableEffect(presentation) {
            onDispose { presentation.deactivate() }
        }
        content(presentation)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobSheet(node: MobNode, presentation: MobSheetPresentationState) {
    val rawDetents = sheetDetentsProp(node.props)
    val contentDetent = rawDetents.filterIsInstance<JSONObject>()
        .firstOrNull { detent -> detent.optString("type") == "content" }
    val detents = rawDetents.filterIsInstance<String>()
        .filter { detent -> detent == "medium" || detent == "large" }
        .ifEmpty { if (contentDetent == null) listOf("medium", "large") else emptyList() }
    val contentOnly = contentDetent != null
    val allowsMedium = "medium" in detents
    val allowsLarge = "large" in detents || contentOnly
    val mediumOnly = allowsMedium && !allowsLarge

    val dismissHandle = intProp(node.props, "on_dismiss")

    if (!presentation.visible) return

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = !allowsMedium,
        confirmValueChange = { value ->
            allowsLarge || value != SheetValue.Expanded
        }
    )

    LaunchedEffect(sheetState) { sheetState.show() }

    val containerColor = colorProp(node.props, "background")
        .takeIf { it != Color.Unspecified } ?: BottomSheetDefaults.ContainerColor
    val cornerRadius = floatProp(node.props, "corner_radius") ?: 0f
    val shape = if (cornerRadius > 0f) {
        RoundedCornerShape(topStart = cornerRadius.dp, topEnd = cornerRadius.dp)
    } else {
        BottomSheetDefaults.ExpandedShape
    }
    val scrimColor = colorProp(node.props, "scrim")
        .takeIf { it != Color.Unspecified } ?: BottomSheetDefaults.ScrimColor

    // Custom drag indicator requires all four geometry props together —
    // Mob.UI.sheet/2 already enforces this; check defensively here too
    // since a hand-built node map (bypassing that validation) is possible.
    val indicatorColor = colorProp(node.props, "drag_indicator_color")
    val indicatorWidth = floatProp(node.props, "drag_indicator_width")
    val indicatorHeight = floatProp(node.props, "drag_indicator_height")
    val indicatorRailHeight = floatProp(node.props, "drag_indicator_rail_height")
    val hasCustomIndicator = indicatorColor != Color.Unspecified &&
        indicatorWidth != null && indicatorHeight != null && indicatorRailHeight != null

    // background/corner_radius belong to ModalBottomSheet's own
    // containerColor/shape above — not the child content's modifier.
    val contentProps = node.props - listOf("background", "corner_radius")
    val contentModifier = nodeModifier(contentProps)

    ModalBottomSheet(
        onDismissRequest = {
            presentation.dismiss {
                // {:dismiss, tag}, not {:tap, tag} — matches what Mob.UI.sheet/2
                // documents and what iOS sends. See MOB-104.
                dismissHandle?.let { MobBridge.nativeSendDismiss(it) }
            }
        },
        sheetState = sheetState,
        containerColor = containerColor,
        scrimColor = scrimColor,
        shape = shape,
        dragHandle = if (hasCustomIndicator) {
            {
                Box(
                    modifier = Modifier.fillMaxWidth().height(indicatorRailHeight!!.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(indicatorWidth!!.dp)
                            .height(indicatorHeight!!.dp)
                            .background(indicatorColor, RoundedCornerShape(50))
                    )
                }
            }
        } else {
            { BottomSheetDefaults.DragHandle() }
        }
    ) {
        // MOB-follow-up (mob_new-e30-5): Material 3 can omit the
        // PartiallyExpanded anchor when content is shorter than half the
        // viewport. A medium-only sheet rejects Expanded (confirmValueChange
        // above), so a too-short sheet would otherwise never get a valid
        // anchor to land on and stay hidden. Force content to slightly over
        // half the measured viewport height in that case only — full
        // medium+large sheets size to their natural content height as usual.
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val configuredMaximumHeight = contentDetent
                ?.takeIf { detent -> detent.has("max_height") }
                ?.optDouble("max_height")
                ?.toFloat()
                ?.dp
            val contentMaximumHeight = configuredMaximumHeight
                ?.let(maxHeight::coerceAtMost)
                ?: maxHeight
            val mediumDetentModifier = if (mediumOnly) {
                Modifier.heightIn(min = maxHeight * 0.5f + 1.dp)
            } else {
                Modifier
            }

            // Only add our own scroll when the content doesn't already
            // contain one. Compose's checkScrollableContainerConstraints
            // THROWS when a scrollable is measured with an infinite max
            // height, which is exactly what wrapping verticalScroll around a
            // `scroll` or `lazy_list` child does — so an intrinsic sheet
            // containing a list (the most natural use of one) crashed at first
            // measure. iOS survives the equivalent nesting because SwiftUI
            // tolerates it; Compose does not. Cap the height either way; let
            // the child own the scrolling when it has its own.
            val hasScrollableChild = node.children.any(::isScrollableNode)
            val contentDetentModifier = when {
                contentOnly && hasScrollableChild ->
                    Modifier.heightIn(max = contentMaximumHeight)

                contentOnly ->
                    Modifier
                        .heightIn(max = contentMaximumHeight)
                        .verticalScroll(rememberScrollState())

                else -> Modifier
            }

            Column(
                // Cap BEFORE the node's own padding, so padding counts against
                // max_height instead of being added outside it — otherwise a
                // sheet with padding overshoots the documented cap, and
                // disagrees with iOS, which caps the already-padded body.
                modifier = mediumDetentModifier
                    .then(contentDetentModifier)
                    .then(contentModifier)
                    .fillMaxWidth()
            ) {
                // The sheet is its own window: the screen slot's fold band
                // doesn't apply to it (MOB-636).
                CompositionLocalProvider(LocalMobScreenFold provides null) {
                    mobChildKeys(node.children).let { keys ->
                        node.children.forEachIndexed { i, child -> key(keys[i]) { RenderNode(child) } }
                    }
                }
            }
        }
    }
}

private fun packGpuUniforms(raw: Any?): ByteArray {
    val list: List<Any?> = when (raw) {
        is JSONArray -> (0 until raw.length()).map { raw.get(it) }
        is List<*> -> raw
        else -> return ByteArray(0)
    }

    // std140-ish packing — matches the iOS-side Swift packer:
    //   number (Double/Long/Int) -> 4 bytes at 4-byte align
    //   JSONArray/List of 2      -> 8 bytes (float2) at 8-byte align
    //   JSONArray/List of 4      -> 16 bytes (float4) at 16-byte align
    //   float3 not supported in v1.
    //
    // The shader-side std140 Uniforms block reads members in the same
    // order. User is responsible for declaring matching positions.
    val sink = java.io.ByteArrayOutputStream()

    fun alignTo(n: Int) {
        val pad = (n - sink.size() % n) % n
        repeat(pad) { sink.write(0) }
    }

    fun writeF32(f: Float) {
        val bb = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder())
        bb.putFloat(f)
        sink.write(bb.array())
    }

    fun writeI32(i: Int) {
        val bb = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder())
        bb.putInt(i)
        sink.write(bb.array())
    }

    for (v in list) {
        when (v) {
            is Long -> {
                alignTo(4)
                writeI32(v.toInt())
            }
            is Int -> {
                alignTo(4)
                writeI32(v)
            }
            is Number -> {
                alignTo(4)
                writeF32(v.toFloat())
            }
            is JSONArray -> {
                val n = v.length()
                if (n == 2) {
                    alignTo(8)
                    writeF32(v.getDouble(0).toFloat())
                    writeF32(v.getDouble(1).toFloat())
                } else if (n == 4) {
                    alignTo(16)
                    for (i in 0 until 4) writeF32(v.getDouble(i).toFloat())
                }
            }
            is List<*> -> {
                val n = v.size
                if (n == 2) {
                    alignTo(8)
                    for (i in 0 until 2) writeF32((v[i] as Number).toFloat())
                } else if (n == 4) {
                    alignTo(16)
                    for (i in 0 until 4) writeF32((v[i] as Number).toFloat())
                }
            }
        }
    }
    return sink.toByteArray()
}

// GpuView draws into a TextureView, not a GLSurfaceView (MOB-559). A
// SurfaceView's frames sit on their own compositor layer beneath the
// window, so it punches a hole through the window to show them: attaching
// one switches the whole window to a translucent pixel format, and the view
// draws a transparent CLEAR where it sits. Drawn through Compose's
// AndroidView, that clear wiped everything the window had drawn before the
// view, not just the view's rectangle: a moto g power (Android 11) showed
// black except for the GL rectangle and the elements after it, a moto e
// (Android 10) only the GL rectangle, and an API 29 emulator lost the
// elements before it.
// A TextureView's frames are composited by the view renderer like any other
// view: the window stays opaque, nothing is cleared, and Compose can clip,
// layer and animate it.
//
// TextureView has no GL thread of its own, so MobGpuRenderThread owns the
// EGL context and draws on vsync while the view is shown.
private class MobGpuTextureView(
    context: android.content.Context,
    private val onCompileError: (String?) -> Unit = {}
) : TextureView(context), TextureView.SurfaceTextureListener {
    // Latest props, kept here so each render thread starts from them. Every
    // thread gets its own renderer: its GL state belongs to that thread's
    // context, and an old thread may still be finishing a frame when a
    // re-attached view starts the next one.
    private var source = ""
    private var uniformBytes = ByteArray(0)
    private var renderer: MobGpuRenderer? = null
    private var thread: MobGpuRenderThread? = null
    private var shown = false

    init {
        surfaceTextureListener = this
    }

    fun applyShader(source: String) {
        this.source = source
        renderer?.source = source
    }

    fun applyUniforms(bytes: ByteArray) {
        uniformBytes = bytes
        renderer?.uniformBytes = bytes
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        val r = MobGpuRenderer(onCompileError).also {
            it.source = source
            it.uniformBytes = uniformBytes
        }
        renderer = r
        thread = MobGpuRenderThread(surface, width, height, r, onCompileError).also {
            it.begin(shown)
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        thread?.resize(width, height)
    }

    // Returning false hands the SurfaceTexture to the render thread, which
    // releases it after tearing down the EGL surface drawing into it, so a
    // frame still in flight never draws into a released SurfaceTexture.
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        thread?.finish()
        thread = null
        renderer = null
        return false
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}

    // Called when this view, an ancestor, or the window changes visibility.
    // A hidden view stops drawing, as a GLSurfaceView did when its surface
    // went away.
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        shown = isVisible
        thread?.setShown(isVisible)
    }
}

private class MobGpuRenderThread(
    private val surfaceTexture: SurfaceTexture,
    private var width: Int,
    private var height: Int,
    private val renderer: MobGpuRenderer,
    private val onError: (String?) -> Unit
) : HandlerThread("MobGpuView"), android.view.Choreographer.FrameCallback {
    private lateinit var handler: Handler
    private var display = EGL14.EGL_NO_DISPLAY
    private var context = EGL14.EGL_NO_CONTEXT
    private var eglSurface = EGL14.EGL_NO_SURFACE
    private var shown = false
    private var frameScheduled = false

    fun begin(initiallyShown: Boolean) {
        start()
        handler = Handler(looper)
        handler.post {
            shown = initiallyShown
            if (setUp()) scheduleFrame() else tearDown()
        }
    }

    fun resize(w: Int, h: Int) {
        handler.post {
            width = w
            height = h
            if (eglSurface != EGL14.EGL_NO_SURFACE) renderer.onSurfaceChanged(w, h)
        }
    }

    fun setShown(visible: Boolean) {
        handler.post {
            shown = visible
            if (visible) scheduleFrame()
        }
    }

    fun finish() {
        handler.post {
            tearDown()
            surfaceTexture.release()
            quit()
        }
    }

    private fun setUp(): Boolean {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) {
            display = EGL14.EGL_NO_DISPLAY
            return fail("eglInitialize")
        }
        val attribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        if (!EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, count, 0) || count[0] == 0) {
            return fail("eglChooseConfig")
        }
        val config = configs[0]
        context = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0
        )
        if (context == EGL14.EGL_NO_CONTEXT) return fail("eglCreateContext")
        eglSurface = EGL14.eglCreateWindowSurface(
            display, config, surfaceTexture, intArrayOf(EGL14.EGL_NONE), 0
        )
        if (eglSurface == EGL14.EGL_NO_SURFACE) return fail("eglCreateWindowSurface")
        if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)) {
            return fail("eglMakeCurrent")
        }
        renderer.onSurfaceCreated()
        renderer.onSurfaceChanged(width, height)
        // Clears an EGL error shown by an earlier attach; a compile error
        // comes back from the first frame if the shader still fails.
        onError(null)
        return true
    }

    // An EGL failure is shown on the view the same way a shader compile
    // error is, instead of leaving a silent black rectangle.
    private fun fail(call: String): Boolean {
        onError("$call failed: EGL error 0x${Integer.toHexString(EGL14.eglGetError())}")
        return false
    }

    private fun scheduleFrame() {
        if (frameScheduled || eglSurface == EGL14.EGL_NO_SURFACE) return
        frameScheduled = true
        android.view.Choreographer.getInstance().postFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        frameScheduled = false
        if (!shown || eglSurface == EGL14.EGL_NO_SURFACE) return
        renderer.onDrawFrame()
        if (!EGL14.eglSwapBuffers(display, eglSurface)) {
            val err = EGL14.eglGetError()
            Log.w("MobGpuView", "eglSwapBuffers: EGL error 0x${Integer.toHexString(err)}")
            // A lost context (power event, driver reset) is rebuilt on the
            // same SurfaceTexture, as GLSurfaceView did. Any other failure
            // means the consumer went away (view detached mid-frame, with
            // finish() queued behind this frame): stop until shown again.
            if (err == EGL14.EGL_CONTEXT_LOST) {
                tearDown()
                if (setUp()) scheduleFrame() else tearDown()
            }
            return
        }
        scheduleFrame()
    }

    private fun tearDown() {
        if (frameScheduled) {
            android.view.Choreographer.getInstance().removeFrameCallback(this)
            frameScheduled = false
        }
        if (display == EGL14.EGL_NO_DISPLAY) return
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, eglSurface)
        if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
        // Android reference-counts eglInitialize/eglTerminate per display,
        // so this doesn't pull the display out from under the UI renderer.
        EGL14.eglTerminate(display)
        eglSurface = EGL14.EGL_NO_SURFACE
        context = EGL14.EGL_NO_CONTEXT
        display = EGL14.EGL_NO_DISPLAY
    }
}

// Drawn on MobGpuRenderThread. `source` and `uniformBytes` are written from
// the main thread by AndroidView's update block; onDrawFrame reads each once
// into a local, so a write mid-frame can't mix two arrays. Everything else
// belongs to the render thread.
private class MobGpuRenderer(private val onCompileError: (String?) -> Unit) {
    @Volatile
    var source: String = ""

    @Volatile
    var uniformBytes: ByteArray = ByteArray(0)

    private var program = 0
    private var ubo = 0
    private var vbo = 0
    private var vao = 0
    // The source `program` was built from (or failed to build from); null
    // forces a compile, which a new EGL context needs since its programs
    // don't carry over.
    private var compiledSource: String? = null
    private var compileError: String? = null
    private var viewportW = 1
    private var viewportH = 1

    private fun setCompileError(err: String?) {
        if (err == compileError) return
        compileError = err
        onCompileError(err)
    }

    private val passthroughVertex = """
        #version 300 es
        in vec2 a_pos;
        out vec2 v_uv;
        void main() {
            gl_Position = vec4(a_pos, 0.0, 1.0);
            v_uv = a_pos * 0.5 + 0.5;
        }
    """.trimIndent()

    fun onSurfaceCreated() {
        program = 0
        compiledSource = null
        // A new context (first attach or after EGL_CONTEXT_LOST) clears the
        // overlay in setUp(), so a shader that still fails must report again.
        compileError = null
        // Full-screen quad as a triangle strip in NDC.
        val verts = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f
        )
        val bb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(verts).position(0)

        val vbos = IntArray(1); GLES30.glGenBuffers(1, vbos, 0); vbo = vbos[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)

        val vaos = IntArray(1); GLES30.glGenVertexArrays(1, vaos, 0); vao = vaos[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 0, 0)

        val ubos = IntArray(1); GLES30.glGenBuffers(1, ubos, 0); ubo = ubos[0]
    }

    fun onSurfaceChanged(width: Int, height: Int) {
        viewportW = width; viewportH = height
        GLES30.glViewport(0, 0, width, height)
    }

    fun onDrawFrame() {
        val src = source
        if (src !== compiledSource) {
            if (src != compiledSource) compileNow(src)
            compiledSource = src
        }

        GLES30.glClearColor(0f, 0f, 0f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)

        if (program == 0) return

        GLES30.glUseProgram(program)

        // Upload uniforms as UBO contents bound at binding point 0.
        val uniforms = uniformBytes
        if (uniforms.isNotEmpty()) {
            GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, ubo)
            val bb = ByteBuffer.wrap(uniforms)
            GLES30.glBufferData(GLES30.GL_UNIFORM_BUFFER, uniforms.size, bb, GLES30.GL_DYNAMIC_DRAW)
            GLES30.glBindBufferBase(GLES30.GL_UNIFORM_BUFFER, 0, ubo)
        }

        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun compileNow(source: String) {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, passthroughVertex) ?: return
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, source) ?: run {
            GLES30.glDeleteShader(vs)
            return
        }

        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glBindAttribLocation(prog, 0, "a_pos")
        GLES30.glLinkProgram(prog)
        val status = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            setCompileError("link: " + GLES30.glGetProgramInfoLog(prog))
            GLES30.glDeleteProgram(prog)
            GLES30.glDeleteShader(vs); GLES30.glDeleteShader(fs)
            program = 0
            return
        }

        // Bind the shader's `Uniforms` block to binding point 0.
        val blockIdx = GLES30.glGetUniformBlockIndex(prog, "Uniforms")
        if (blockIdx != GLES30.GL_INVALID_INDEX) {
            GLES30.glUniformBlockBinding(prog, blockIdx, 0)
        }

        if (program != 0) GLES30.glDeleteProgram(program)
        program = prog
        setCompileError(null)
        GLES30.glDeleteShader(vs); GLES30.glDeleteShader(fs)
    }

    private fun compileShader(type: Int, source: String): Int? {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, source)
        GLES30.glCompileShader(s)
        val status = IntArray(1)
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            setCompileError(GLES30.glGetShaderInfoLog(s))
            GLES30.glDeleteShader(s)
            return null
        }
        return s
    }
}

@Composable
private fun MobVideoPlayer(node: MobNode, modifier: Modifier) {
    val src = node.props["src"] as? String ?: return
    val autoplay = boolProp(node.props, "autoplay") ?: false
    val context = LocalContext.current
    // ExoPlayer / Media3 video player. build.gradle declares media3-exoplayer
    // and media3-ui, but this is still a placeholder: replace the Box with the
    // player implementation.
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .background(Color.Black),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text("Video: $src", color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun MobLazyList(node: MobNode, modifier: Modifier) {
    val handle    = intProp(node.props, "on_end_reached")
    val stateKey = MobLazyListStateIdentity.keyFor(node, handle, currentCompositeKeyHash)
    // Persist by stable node/slot identity so render-generation changes do not
    // reset scroll position or leak one LazyListState per frame. The identity
    // is scoped to this list's place in the composition (see
    // MobLazyListStateKey): since mob #305 every :list keeps its :id, and two
    // lists with the same id under different parents must not scroll together.
    // Keyed on the slot epoch as well as the identity.
    //
    // `setRootJson` clears `lazyListStates` on navigation, and says why: old
    // list state would scroll the wrong list to a stale position. That clear
    // used to stick because the composition was disposed with it. It is not
    // any more (MOB-146), so a list landing in the same composition slot keeps
    // the remembered LazyListState OBJECT and never looks at the map again —
    // the clear becomes a no-op and a push to a structurally similar screen
    // opens it mid-scroll. An id-less list with no `on_end_reached` has a null
    // identity, so without the epoch it would retain across every navigation.
    //
    // A list with no identity is not in the map. Its state is saveable
    // instead, so an Activity recreate keeps its position too (MOB-620), while
    // a tab switch, which disposes it, still drops it.
    val slotEpoch = MobBridge.LocalSlotEpoch.current
    val listState = if (stateKey != null) {
        remember(stateKey, slotEpoch) { MobBridge.getOrCreateLazyListState(stateKey) }
    } else {
        key(slotEpoch, MobBridge.savedStateScope) {
            rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
        }
    }

    // Register by :id so Mob.Test.scroll_info/scroll_to can address this list.
    (node.props["id"] as? String)?.let { id ->
        MobBridge.scrollHandle(id).lazyState = listState
    }

    val reachedEnd by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total       = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 1
        }
    }

    LaunchedEffect(reachedEnd) {
        if (reachedEnd) handle?.let { MobBridge.nativeSendTap(it) }
    }

    // Hoisted out of the LazyColumn: its trailing lambda is a LazyListScope
    // builder, not a composable, so remember/1 cannot be called inside it.
    val keys = mobChildKeys(node.children)

    LazyColumn(state = listState, modifier = modifier.fillMaxWidth()) {
        itemsIndexed(node.children, key = { index, _ -> keys[index] }) { _, child ->
            RenderNode(child)
        }
    }
}

@Composable
private fun MobTabBar(node: MobNode, modifier: Modifier) {
    val tabs     = tabDefsProp(node.props)
    val activeId = (node.props["active"] as? String) ?: tabs.firstOrNull()?.get("id") ?: ""
    val handle   = intProp(node.props, "on_tab_select")
    val activeIdx = tabs.indexOfFirst { it["id"] == activeId }.coerceAtLeast(0)

    Scaffold(
        modifier  = modifier,
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = index == activeIdx,
                        onClick  = { handle?.let { MobBridge.nativeSendChangeStr(it, tab["id"] ?: "") } },
                        label    = { Text(tab["label"] ?: "") },
                        icon     = { Icon(materialIconForLogical(tab["icon"] ?: ""), contentDescription = tab["label"]) }
                    )
                }
            }
        }
    ) { innerPadding ->
        if (activeIdx < node.children.size) {
            // Keyed on the tab, so each tab's content is its own composition
            // subtree: unkeyed, every tab rendered into the same slot and
            // inherited the previous tab's remembered state, a list's scroll
            // position among it.
            key(activeId) {
                RenderNode(node.children[activeIdx], Modifier.padding(innerPadding))
            }
        }
    }
}

// ── Modifier helpers ──────────────────────────────────────────────────────────

// The open side of a fraction clip: far enough out that whatever the node draws
// past its bounds there stays visible, finite so it survives the canvas
// transforms (Float.MAX_VALUE times a layer scale is infinity).
private const val MOB_CLIP_UNBOUNDED = 1_000_000f

// clip_width / clip_height: the fraction f (0..1) of the node's own laid-out
// width / height that stays visible. Each cuts at one line only: clip_width at
// leading edge + f * width (leading = left in LTR, right in RTL), keeping
// everything on the leading side of it, including what the node draws past its
// leading bound; clip_height at top + f * height, keeping everything above it.
// An axis with no prop is open on both sides. Both set: the intersection.
// Absent or >= 1 adds nothing to the chain; <= 0 draws nothing.
//
// A clipRect around drawContent, not a layout change: the node still measures
// and places at full size, so its parent and siblings are unaffected, and only
// its drawing is cut (Android's RatingBar ClipDrawable does the same). It must
// be first in nodeModifier so the content it wraps includes the background,
// border and children. Draw-only, so hit testing is unchanged. layoutDirection
// is the DrawScope's, which Compose takes from LocalLayoutDirection for the
// node; nodeModifier is not composable and cannot read the local itself.
private fun mobFractionClip(props: Map<String, Any?>): Modifier {
    val keepWidth = floatProp(props, "clip_width")?.coerceIn(0f, 1f) ?: 1f
    val keepHeight = floatProp(props, "clip_height")?.coerceIn(0f, 1f) ?: 1f
    if (keepWidth >= 1f && keepHeight >= 1f) return Modifier
    return Modifier.drawWithContent {
        if (keepWidth <= 0f || keepHeight <= 0f) return@drawWithContent
        var left = -MOB_CLIP_UNBOUNDED
        var right = MOB_CLIP_UNBOUNDED
        if (keepWidth < 1f) {
            val visibleWidth = size.width * keepWidth
            if (layoutDirection == LayoutDirection.Rtl) {
                left = size.width - visibleWidth
            } else {
                right = visibleWidth
            }
        }
        val bottom = if (keepHeight < 1f) size.height * keepHeight else MOB_CLIP_UNBOUNDED
        clipRect(left = left, top = -MOB_CLIP_UNBOUNDED, right = right, bottom = bottom) {
            this@drawWithContent.drawContent()
        }
    }
}

private fun nodeModifier(props: Map<String, Any?>): Modifier {
    var m: Modifier = mobFractionClip(props)
    val cornerRadius = floatProp(props, "corner_radius") ?: 0f
    val shape = if (cornerRadius > 0f) RoundedCornerShape(cornerRadius.dp) else null

    // Background must come before padding so it fills the full area (including
    // padding space). If background were applied after padding, it would only
    // draw behind the inner content area — making empty boxes invisible.
    // When a corner radius is present, clip the background to that shape so
    // rectangular bleed doesn't show through the rounded corners.
    longColorProp(props, "background")?.let { bg ->
        m = if (shape != null) m.background(bg, shape) else m.background(bg)
    }

    // Border (opt-in: requires both border_color and border_width). Drawn on
    // the same shape as the background so rounded boxes get a proper outline.
    val borderColor = longColorProp(props, "border_color")
    val borderWidth = floatProp(props, "border_width") ?: 0f
    if (borderColor != null && borderWidth > 0f) {
        m = if (shape != null) m.border(borderWidth.dp, borderColor, shape)
            else m.border(borderWidth.dp, borderColor)
    }

    // Clip children to the shape BEFORE padding, so the rounded mask is the
    // node's outer edge, where iOS clips buttons and images (.clipShape after
    // .padding). Clipping after padding rounded the inner content rect with
    // the full radius and shaved the glyphs that sit in its corners.
    if (shape != null) m = m.clip(shape)

    val uniform = intProp(props, "padding")
    val top     = intProp(props, "padding_top")
    val right   = intProp(props, "padding_right")
    val bottom  = intProp(props, "padding_bottom")
    val left    = intProp(props, "padding_left")
    val hasEdge = top != null || right != null || bottom != null || left != null
    m = when {
        hasEdge  -> m.padding(
            top    = (top    ?: uniform ?: 0).dp,
            end    = (right  ?: uniform ?: 0).dp,
            bottom = (bottom ?: uniform ?: 0).dp,
            start  = (left   ?: uniform ?: 0).dp,
        )
        uniform != null -> m.padding(uniform.dp)
        else            -> m
    }

    val fixedWidth = floatProp(props, "width")?.takeIf { it > 0f }
    val fixedHeight = floatProp(props, "height")?.takeIf { it > 0f }
    val fillWidth = boolProp(props, "fill_width") == true
    val fillHeight = boolProp(props, "fill_height") == true

    // Constraint modifiers are nested in declaration order. Keep an authored
    // dimension outside the fill on the other axis: fillMaxHeight().width()
    // triggered a Compose measure/recompose loop for a fixed-width Column with
    // a weighted vertical scroll, eventually exhausting the device heap.
    // Fixed dimensions also win over a same-axis fill, matching iOS.
    fixedWidth?.let  { w -> m = m.width(w.dp) }
    fixedHeight?.let { h -> m = m.height(h.dp) }
    if (fillWidth && fixedWidth == null) m = m.fillMaxWidth()
    if (fillHeight && fixedHeight == null) m = m.fillMaxHeight()

    // aspect_ratio: lock a node to width:height = ratio. Common use is
    // <Box fill_width={true} aspect_ratio={1.0}> to make a square area
    // (e.g. camera preview + overlay canvas that need to match the
    // model's center-cropped square frame so coords align).
    floatProp(props, "aspect_ratio")?.let { r -> if (r > 0f) m = m.aspectRatio(r) }

    // Per-node offset is NOT applied here. Compose's Modifier.offset on the
    // node's own modifier chain didn't displace siblings reliably when stacking
    // multiple offset boxes inside a parent Box. RenderNode wraps the whole
    // node in an outer Box(Modifier.offset(...)) instead — see RenderNode.
    return m
}

// ── Typography helpers ────────────────────────────────────────────────────────

private fun fontWeightProp(props: Map<String, Any?>): FontWeight? =
    when (props["font_weight"] as? String) {
        "bold"     -> FontWeight.Bold
        "semibold" -> FontWeight.SemiBold
        "medium"   -> FontWeight.Medium
        "light"    -> FontWeight.Light
        "thin"     -> FontWeight.Thin
        else       -> null
    }

private fun textAlignProp(props: Map<String, Any?>): TextAlign? =
    when (props["text_align"] as? String) {
        "center" -> TextAlign.Center
        "right"  -> TextAlign.End
        else     -> null
    }

// Recursively convert org.json.JSONObject/JSONArray trees to plain Kotlin
// Map<String, Any?> / List<Any?> so they're usable by code that expects
// Kotlin collections (e.g. MobCanvas's "draw" op list).
private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
    val result = mutableMapOf<String, Any?>()
    for (key in obj.keys()) {
        result[key] = jsonValueToKotlin(obj.get(key))
    }
    return result
}

private fun jsonValueToKotlin(v: Any?): Any? = when (v) {
    is JSONObject -> jsonObjectToMap(v)
    is JSONArray  -> (0 until v.length()).map { i -> jsonValueToKotlin(v.get(i)) }
    JSONObject.NULL -> null
    else -> v
}

// Tries `name` as a bundled custom font (res/font/, build-copied from
// priv/fonts/ + plugin assets.fonts) then as a system family name
// (sans-serif, monospace, …). Returns null if neither resolves — the
// caller (fontFamilyProp) walks the fallback chain, this is just the
// single-name resolution step.
private fun resolveOneFontName(name: String, context: android.content.Context?): FontFamily? {
    if (context != null) {
        var resName = name.lowercase().replace(Regex("[^a-z0-9_]"), "_")
        if (!resName.matches(Regex("^[a-z].*"))) resName = "f_$resName"
        val resId = context.resources.getIdentifier(resName, "font", context.packageName)
        if (resId != 0) {
            try {
                val tf = androidx.core.content.res.ResourcesCompat.getFont(context, resId)
                if (tf != null) return FontFamily(tf)
            } catch (e: Exception) {
                android.util.Log.w("MobBridge", "font resource \"$resName\" failed to load: ${e.message}")
            }
        }
    }
    // A generic family must stay a Compose GenericFontFamily: that resolves
    // every weight and style from the system's own faces. Wrapped as one
    // NORMAL Typeface, as other system names are below, the family has only
    // that face, so `font_weight: bold` and `italic` were dropped (MOB-375).
    genericFontFamily(name)?.let { return it }
    // Typeface.create(String, Int) never returns null and rarely throws for an
    // unrecognized family name — per its own docs, it silently substitutes
    // Typeface.DEFAULT. Reference-equality against that singleton is the
    // standard (if slightly unfortunate) way to detect "this name didn't
    // resolve to anything real" — without it, every candidate after the
    // first "succeeds" trivially and the fallback chain never gets walked.
    return try {
        val tf = Typeface.create(name, Typeface.NORMAL)
        if (tf == Typeface.DEFAULT) {
            android.util.Log.w("MobBridge", "font \"$name\" not found (Typeface substituted the default)")
            null
        } else {
            FontFamily(tf)
        }
    } catch (e: Exception) {
        android.util.Log.w("MobBridge", "font \"$name\" not found: ${e.message}")
        null
    }
}

private fun genericFontFamily(name: String): FontFamily? =
    when (name) {
        "monospace"  -> FontFamily.Monospace
        "serif"      -> FontFamily.Serif
        "sans-serif" -> FontFamily.SansSerif
        "cursive"    -> FontFamily.Cursive
        else         -> null
    }

// Walks [the node's own font, ...MobBridge.fontFallback] (the ordered list
// from the last Mob.Theme.set/1 — see MOB_FONTS.md), returning the first
// name that actually resolves. Logs when the primary choice misses so a
// missing/misnamed font is diagnosable instead of silently looking like the
// wrong font. Returns null (system default) if nothing in the chain resolves
// — same as today's no-font-set behavior.
private fun fontFamilyProp(props: Map<String, Any?>, context: android.content.Context?): FontFamily? {
    val primary = props["font"] as? String ?: return null
    val candidates = (listOf(primary) + MobBridge.fontFallback).filter { it.isNotEmpty() }

    candidates.forEachIndexed { index, name ->
        resolveOneFontName(name, context)?.let { family ->
            if (index > 0) {
                android.util.Log.w("MobBridge", "font \"$primary\" not found — fell back to \"$name\"")
            }
            return family
        }
    }

    android.util.Log.w("MobBridge", "none of $candidates resolved — using system font")
    return null
}

// ── Tab bar helpers ───────────────────────────────────────────────────────────

// Logical icon name → Material Icon. Mirrors the iOS sfSymbolName/2 lookup so
// the same Elixir tab declaration ("history", "qr_code", etc.) renders a
// platform-native icon on each side. Falls back to a visible Star for unknown
// names so missing mappings show up in the UI rather than failing silently.
private fun materialIconForLogical(logical: String): androidx.compose.ui.graphics.vector.ImageVector =
    when (logical) {
        "home"      -> Icons.Filled.Home
        "history"   -> Icons.Filled.History
        "list"      -> Icons.Filled.List
        "qr_code"   -> Icons.Filled.QrCode
        "link"      -> Icons.Filled.Link
        "snowflake" -> Icons.Filled.AcUnit
        "star"      -> Icons.Filled.Star
        "settings"  -> Icons.Filled.Settings
        "search"    -> Icons.Filled.Search
        "user"      -> Icons.Filled.Person
        else        -> Icons.Filled.Star
    }

private fun tabDefsProp(props: Map<String, Any?>): List<Map<String, String>> {
    return when (val raw = props["tabs"]) {
        is JSONArray -> (0 until raw.length()).map { i ->
            val obj = raw.getJSONObject(i)
            mapOf("id" to obj.optString("id"), "label" to obj.optString("label"), "icon" to obj.optString("icon"))
        }
        else -> emptyList()
    }
}

// MobNode's parser hands array-valued props through as org.json.JSONArray,
// not Kotlin List — `as? List<*>` silently fails and falls through to the
// default on every real BEAM-sent tree (see tabDefsProp above for the same
// pattern). The `is List<*>` branch stays as a fallback purely so a
// directly-constructed MobNode (e.g. an instrumentation test building props
// by hand instead of through JSON parsing) still works.
private fun sheetDetentsProp(props: Map<String, Any?>): List<Any?> =
    when (val raw = props["detents"]) {
        is JSONArray -> (0 until raw.length()).map { raw.get(it) }
        is List<*> -> raw
        else -> listOf("medium", "large")
    }

// ── Prop extraction ───────────────────────────────────────────────────────────

// Vertical alignment for Row from the `align:` prop — :top / :center / :bottom
// (atom from Elixir arrives as a String). Defaults to CenterVertically because
// that matches the most common visual expectation (e.g. icon next to title);
// opt back into Top with align: :top.
private fun rowAlignProp(props: Map<String, Any?>): Alignment.Vertical =
    when (props["align"] as? String) {
        "top"    -> Alignment.Top
        "bottom" -> Alignment.Bottom
        else     -> Alignment.CenterVertically
    }

/**
 * The screen's root Column (`vertical`) or Row: the same stack, laid out by
 * MobFoldStack (MOB-636, MobFoldLayout.kt), which keeps its children off an
 * active fold and reads each child's weight from Modifier.mobFoldChild.
 */
@Composable
private fun MobRootStack(node: MobNode, modifier: Modifier, vertical: Boolean) {
    MobFoldStack(
        vertical = vertical,
        spacingDp = floatProp(node.props, "gap") ?: 0f,
        crossBias = if (vertical) -1f else rowAlignBias(node.props),
        respectsFold = mobRespectsFold(node.props),
        modifier = modifier,
    ) {
        val keys = mobChildKeys(node.children)
        node.children.forEachIndexed { i, child ->
            val childModifier = Modifier.mobFoldChild(child, mobChildWeight(child))
            key(keys[i]) { RenderNode(child, childModifier) }
        }
    }
}

// rowAlignProp's bias, for the screen root's MobFoldStack.
private fun rowAlignBias(props: Map<String, Any?>): Float =
    when (props["align"] as? String) {
        "top"    -> -1f
        "bottom" -> 1f
        else     -> 0f
    }

/**
 * A box's `accessibility_actions` (MOB-608): `[{"label", "on_action"}, …]` from
 * Mob.Renderer. Each becomes a TalkBack custom action that sends its handle as
 * a tap, as VoiceOver's actions rotor does on iOS. Malformed entries are
 * skipped.
 */
internal fun boxAccessibilityActions(props: Map<String, Any?>): List<CustomAccessibilityAction> {
    val raw = props["accessibility_actions"] as? JSONArray ?: return emptyList()
    return (0 until raw.length()).mapNotNull { i ->
        val entry = raw.optJSONObject(i) ?: return@mapNotNull null
        val label = entry.optString("label").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        if (!entry.has("on_action")) return@mapNotNull null
        val handle = entry.optInt("on_action")
        CustomAccessibilityAction(label) { MobBridge.nativeSendTap(handle); true }
    }
}

// 2D alignment for Box content — same string keys as iOS so the
// renderer doesn't have to discriminate per platform.
private fun boxAlignProp(props: Map<String, Any?>): Alignment =
    when (props["align"] as? String) {
        "center"          -> Alignment.Center
        "top"             -> Alignment.TopCenter
        "top_center"      -> Alignment.TopCenter
        "top_trailing"    -> Alignment.TopEnd
        "leading"         -> Alignment.CenterStart
        "trailing"        -> Alignment.CenterEnd
        "bottom"          -> Alignment.BottomCenter
        "bottom_leading"  -> Alignment.BottomStart
        "bottom_center"   -> Alignment.BottomCenter
        "bottom_trailing" -> Alignment.BottomEnd
        else              -> Alignment.TopStart
    }

private fun colorProp(props: Map<String, Any?>, key: String): Color =
    longColorProp(props, key) ?: Color.Unspecified

private fun longColorProp(props: Map<String, Any?>, key: String): Color? =
    when (val v = props[key]) {
        is Long   -> Color(v.toInt())
        is Int    -> Color(v)
        is Double -> Color(v.toLong().toInt())
        else      -> null
    }

/**
 * The colour MainActivity paints behind the status and navigation bars for a
 * screen's root (MOB-604): a Scroll's, or a square Column or Row's, opaque `background`, the
 * one iOS also draws under the status bar (SwiftUI's `.background(Color)`
 * reaches into the safe area). Null for any other root; the theme background
 * shows there instead. Mob.Renderer (`@bar_backed_roots`) picks the bars'
 * `system_bars` content against this same colour, so the two must agree.
 */
internal fun rootBarBackground(node: MobNode): Color? {
    if (node.type != "scroll" && node.type != "column" && node.type != "row") return null
    // A Scroll ignores corner_radius, so its background always reaches the bars.
    if (node.type != "scroll" && (floatProp(node.props, "corner_radius") ?: 0f) > 0f) return null
    return longColorProp(node.props, "background")?.takeIf { it.alpha == 1f }
}

private fun sizeProp(props: Map<String, Any?>, key: String): TextUnit =
    when (val v = props[key]) {
        is Double -> v.toFloat().sp
        is Float  -> v.sp
        is Int    -> v.sp
        is Long   -> v.toFloat().sp
        else      -> TextUnit.Unspecified
    }

private fun intProp(props: Map<String, Any?>, key: String): Int? =
    when (val v = props[key]) {
        is Int    -> v
        is Long   -> v.toInt()
        is Double -> v.toInt()
        else      -> null
    }

private fun floatProp(props: Map<String, Any?>, key: String): Float? =
    when (val v = props[key]) {
        is Double -> v.toFloat()
        is Float  -> v
        is Int    -> v.toFloat()
        is Long   -> v.toFloat()
        else      -> null
    }

private fun boolProp(props: Map<String, Any?>, key: String): Boolean? =
    when (val v = props[key]) {
        is Boolean -> v
        is String  -> v == "true"
        else       -> null
    }

// ── Notification broadcast receiver ─────────────────────────────────────────
// Receives alarms from AlarmManager and posts the notification to the system
// tray. If the app is in the foreground it also tells the BEAM the notification
// arrived, as iOS does; the tap reaches it through MainActivity.
class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
        val title   = intent.getStringExtra("title") ?: ""
        val body    = intent.getStringExtra("body")  ?: ""
        val id      = intent.getStringExtra("id")    ?: "mob"
        val dataStr = intent.getStringExtra("data")  ?: "{}"

        if (MainActivity.foreground) {
            MobBridge.nativeDeliverNotification(
                io.mob.plugin.MobNotifyHub.notifyPid,
                envelope(id, title, body, dataStr, "foreground"))
        }

        // Tap action: bring MainActivity (singleTop) to the foreground carrying
        // the payload. Without a content intent the tap is a no-op.
        val tapIntent = android.content.Intent(context, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("mob_notification_json", envelope(id, title, body, dataStr, "tap"))
        }
        val contentPi = PendingIntent.getActivity(
            context, id.hashCode(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notif = NotificationCompat.Builder(context, io.mob.plugin.MobNotifyHub.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()
        postIfPermitted(context, id.hashCode(), notif)
    }

    // POST_NOTIFICATIONS comes from the mob_notify plugin (the one that
    // schedules these alarms), merged into the manifest only when it's
    // installed; without it lint's NotificationPermission fires here. The
    // runtime check makes the post run only with the grant on API 33+, where
    // the system would drop it otherwise anyway.
    @android.annotation.SuppressLint("NotificationPermission")
    private fun postIfPermitted(context: android.content.Context, id: Int, notif: android.app.Notification) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notif)
    }

    // Mob.Notification's JSON envelope (see mob's guides/push_notifications.md).
    // Built with JSONObject, not string interpolation: a quote in a title once
    // made the payload unparseable and the tap arrived with no data.
    private fun envelope(id: String, title: String, body: String, dataStr: String,
                         presentation: String): String {
        val data = try {
            JSONObject(dataStr)
        } catch (e: org.json.JSONException) {
            JSONObject()
        }
        return JSONObject().apply {
            put("id", id)
            put("title", title)
            put("body", body)
            put("source", "local")
            put("presentation", presentation)
            if (presentation == "tap") put("action", "default")
            put("data", data)
        }.toString()
    }
}
