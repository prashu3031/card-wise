package com.example.ui.theme

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.util.Log
import android.view.Display
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.BuildConfig

/**
 * Provides the active display refresh rate (Hz) to Composables so timing/telemetry can adapt
 * cleanly across 60Hz, 90Hz, 120Hz, and 144Hz panels without hardcoding 60 FPS assumptions.
 */
val LocalDisplayRefreshRateHz = staticCompositionLocalOf { 60f }

/**
 * Computes the per-frame budget in milliseconds for the given refresh rate
 * (e.g., ~8.33ms at 120Hz, ~11.11ms at 90Hz, ~16.67ms at 60Hz).
 */
fun frameBudgetMsFor(refreshRateHz: Float): Double {
    val safeHz = if (refreshRateHz.isFinite() && refreshRateHz >= 30f) refreshRateHz.toDouble() else 60.0
    return 1000.0 / safeHz
}

/**
 * Reads the current display refresh rate via [DisplayManager], compatible across API 24-37+.
 */
fun detectActiveRefreshRateHz(context: Context): Float {
    val dm = context.getSystemService(DisplayManager::class.java)
    val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
    val hz = display?.refreshRate ?: 60f
    return if (hz.isFinite() && hz >= 30f) hz else 60f
}

/**
 * Requests the highest supported refresh rate matching the current display resolution via
 * Android's official [Display.Mode] preference API, while strictly respecting system
 * battery-saving mode and never forcing unsupported modes or changing resolution.
 *
 * Returns the target refresh rate in Hz that is currently active or requested.
 */
fun applyOptimalDisplayRefreshRate(activity: Activity): Float {
    val window = activity.window ?: return 60f
    val pm = activity.getSystemService(PowerManager::class.java)
    val dm = activity.getSystemService(DisplayManager::class.java)
    val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 60f

    val params = window.attributes
    // Respect system battery saver: clear preferred display mode so Android chooses efficiently.
    if (pm?.isPowerSaveMode == true) {
        if (params.preferredDisplayModeId != 0) {
            params.preferredDisplayModeId = 0
            window.attributes = params
        }
        return display.refreshRate.takeIf { it.isFinite() && it >= 30f } ?: 60f
    }

    val activeMode = display.mode ?: return display.refreshRate.takeIf { it.isFinite() && it >= 30f } ?: 60f
    val supportedModes = display.supportedModes ?: return activeMode.refreshRate

    // Match the active physical resolution strictly so we never trigger resolution scaling flicker.
    val bestMode = supportedModes
        .filter {
            it.physicalWidth == activeMode.physicalWidth &&
                it.physicalHeight == activeMode.physicalHeight
        }
        .maxByOrNull { it.refreshRate }
        ?: activeMode

    if (params.preferredDisplayModeId != bestMode.modeId) {
        params.preferredDisplayModeId = bestMode.modeId
        window.attributes = params
    }
    return bestMode.refreshRate.takeIf { it.isFinite() && it >= 30f } ?: 60f
}

/**
 * Lifecycle-aware controller owned by [MainActivity] that keeps display refresh-rate preference
 * synchronized with display changes and battery-saver state, and attaches a lightweight zero-dependency
 * [FrameMetrics] jank monitor in debug builds only.
 */
class DisplayPerformanceController(
    private val activity: Activity,
    private val onRefreshRateChanged: (Float) -> Unit
) {
    private val displayManager = activity.getSystemService(DisplayManager::class.java)
    private var registered = false
    private var metricsThread: HandlerThread? = null
    private var metricsListener: Window.OnFrameMetricsAvailableListener? = null

    private var frameCount = 0L
    private var jankyFrameCount = 0L
    private var maxFrameMs = 0.0
    private var currentBudgetMs = 16.67

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                refresh()
            }
        }
    }

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                refresh()
            }
        }
    }

    fun start() {
        refresh()
        if (!registered) {
            registered = true
            displayManager?.registerDisplayListener(displayListener, null)
            val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.registerReceiver(powerSaveReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                activity.registerReceiver(powerSaveReceiver, filter)
            }
            if (BuildConfig.DEBUG) {
                attachDebugFrameMetricsListener()
            }
        }
    }

    fun refresh() {
        val hz = applyOptimalDisplayRefreshRate(activity)
        currentBudgetMs = frameBudgetMsFor(hz)
        onRefreshRateChanged(hz)
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
        runCatching { activity.unregisterReceiver(powerSaveReceiver) }
        metricsListener?.let { listener ->
            runCatching { activity.window?.removeOnFrameMetricsAvailableListener(listener) }
        }
        metricsListener = null
        metricsThread?.quitSafely()
        metricsThread = null
    }

    private fun attachDebugFrameMetricsListener() {
        val window = activity.window ?: return
        val thread = HandlerThread("CardWiseFrameMetrics").apply { start() }
        metricsThread = thread
        val handler = Handler(thread.looper)
        val listener = Window.OnFrameMetricsAvailableListener { _, metrics, dropCount ->
            val totalNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (totalNs <= 0L) return@OnFrameMetricsAvailableListener
            val totalMs = totalNs / 1_000_000.0
            frameCount++
            if (totalMs > maxFrameMs) maxFrameMs = totalMs
            if (totalMs > currentBudgetMs || dropCount > 0) {
                jankyFrameCount++
            }
            if (frameCount % 240L == 0L) {
                val jankPct = (jankyFrameCount.toDouble() / frameCount.toDouble()) * 100.0
                Log.d(
                    TAG,
                    "Frames=$frameCount Janky=$jankyFrameCount (${"%.2f".format(jankPct)}%) " +
                        "Budget=${"%.2f".format(currentBudgetMs)}ms Max=${"%.2f".format(maxFrameMs)}ms"
                )
            }
        }
        metricsListener = listener
        runCatching { window.addOnFrameMetricsAvailableListener(listener, handler) }
    }

    companion object {
        private const val TAG = "CardWisePerf"
    }
}
