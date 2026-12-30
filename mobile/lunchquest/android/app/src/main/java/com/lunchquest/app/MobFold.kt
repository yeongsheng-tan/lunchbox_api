package com.example.lunchquest

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowMetricsCalculator
import kotlinx.coroutines.launch

/**
 * A foldable's fold, reported to mob (MOB-635): Jetpack WindowManager's
 * FoldingFeatures for this window, and the hinge-angle sensor where the
 * device has one. mob turns them into `assigns.reserved_regions` and
 * `Mob.Hinge` (android/jni/fold_mapping.zig in mob); this only forwards what
 * Android reports. A device without a fold reports no folds, and one without
 * the sensor never calls nativeNotifyHingeAngle. After each report it reads
 * back the window's active division, which the renderer keeps clear of
 * (MOB-636, MobFoldLayout.kt).
 *
 * MainActivity creates one in onCreate, forwards onStart, onStop and
 * onConfigurationChanged, and calls start() once.
 */
internal class MobFold(private val activity: ComponentActivity) : SensorEventListener {
    private var folds: List<MobFoldFeature> = emptyList()
    private val sensorManager = activity.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    // Sensor.TYPE_HINGE_ANGLE is API 30.
    private val hingeSensor: Sensor? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sensorManager?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        } else {
            null
        }

    /** Follow the window's layout while the activity is started. */
    fun start() {
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
                    folds = info.displayFeatures.filterIsInstance<FoldingFeature>().map(MobFoldFeature::of)
                    report()
                }
            }
        }
    }

    /**
     * The sensor is on-change: it reports the current angle when registered,
     * then only when the hinge moves, at most once per sampling period. 16 ms
     * is the fastest `Mob.Hinge.subscribe/2` throttle, so nothing faster is
     * of use; SENSOR_DELAY_UI (66 ms) would cap every screen at 15 a second.
     */
    fun onStart() {
        val sensor = hingeSensor ?: return
        if (sensorManager?.registerListener(this, sensor, MOB_HINGE_SAMPLING_US) != true) {
            Log.w("MobFold", "hinge-angle sensor did not register; no hinge reading")
        }
    }

    /** NaN tells mob the angle is unknown until the sensor reports again. */
    fun onStop() {
        val sensor = hingeSensor ?: return
        sensorManager?.unregisterListener(this, sensor)
        MobBridge.nativeNotifyHingeAngle(Double.NaN)
    }

    /**
     * A resize, a rotation or a move to split screen changes whether the window
     * fills its display, which is how a fold-less window tells the cover
     * display of a closed foldable from a window beside the fold.
     */
    fun onConfigurationChanged() = report()

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_HINGE_ANGLE) {
            MobBridge.nativeNotifyHingeAngle(event.values[0].toDouble())
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun report() {
        val calculator = WindowMetricsCalculator.getOrCreate()
        val current = calculator.computeCurrentWindowMetrics(activity).bounds
        val maximum = calculator.computeMaximumWindowMetrics(activity).bounds
        MobBridge.nativeNotifyWindowLayout(
            mobFoldInts(folds),
            activity.resources.displayMetrics.density.toDouble(),
            mobFillsDisplay(
                intArrayOf(current.left, current.top, current.right, current.bottom),
                intArrayOf(maximum.left, maximum.top, maximum.right, maximum.bottom),
                onDefaultDisplay(),
            ),
            current.width(),
            current.height(),
        )
        // The band the screen root and <Arrangement> keep clear of (MOB-636),
        // as mob now reports it.
        MobBridge.refreshActiveDivision()
    }

    // Activity.getDisplay() is API 30; below that the hinge sensor doesn't
    // exist either, so there is no hinge reading for this to decide.
    private fun onDefaultDisplay(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
            activity.display?.displayId == Display.DEFAULT_DISPLAY
}

/** The hinge sensor's sampling period: mob's fastest hinge throttle, 16 ms. */
internal const val MOB_HINGE_SAMPLING_US = 16_000

/** One FoldingFeature: its bounds in window pixels, and what mob reads of it. */
internal data class MobFoldFeature(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val separating: Boolean,
    val halfOpened: Boolean,
) {
    companion object {
        fun of(feature: FoldingFeature): MobFoldFeature {
            val b = feature.bounds
            return MobFoldFeature(
                b.left, b.top, b.right, b.bottom,
                feature.isSeparating,
                feature.state == FoldingFeature.State.HALF_OPENED,
            )
        }
    }
}

/**
 * The array mob_notify_window_layout reads: six ints per fold, its bounds
 * (left, top, right, bottom), isSeparating and HALF_OPENED as 0/1.
 */
internal fun mobFoldInts(folds: List<MobFoldFeature>): IntArray {
    val out = IntArray(folds.size * 6)
    folds.forEachIndexed { i, f ->
        val at = i * 6
        out[at] = f.left
        out[at + 1] = f.top
        out[at + 2] = f.right
        out[at + 3] = f.bottom
        out[at + 4] = if (f.separating) 1 else 0
        out[at + 5] = if (f.halfOpened) 1 else 0
    }
    return out
}

/**
 * Whether the window covers its whole display, and that display is the
 * default one: not split screen, not letterboxed, not an external display.
 * Bounds are left, top, right, bottom.
 */
internal fun mobFillsDisplay(window: IntArray, maximum: IntArray, onDefaultDisplay: Boolean): Boolean =
    onDefaultDisplay && window.contentEquals(maximum)
