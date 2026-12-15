package com.tobirama.terrarium.ui.garden

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/** True when the user turned animations off (Settings > Accessibility > Remove animations). */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * The single frame clock for pixel animation: seconds since start, ticking at [fps] (chunky,
 * stepped motion) and only while the screen is resumed. Read it inside a draw lambda so ticks
 * redraw without recomposing.
 */
@Composable
fun rememberFrameClock(fps: Int = 12, enabled: Boolean = true): MutableFloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(enabled, fps) {
        if (!enabled) return@LaunchedEffect
        val frameNs = 1_000_000_000L / fps
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var start = -1L
            var last = -1L
            val base = time.floatValue
            while (true) {
                withFrameNanos { now ->
                    if (start < 0) start = now
                    if (last < 0 || now - last >= frameNs) {
                        last = now
                        time.floatValue = base + (now - start) / 1e9f
                    }
                }
            }
        }
    }
    return time
}
