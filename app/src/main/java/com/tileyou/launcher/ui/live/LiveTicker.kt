package com.tileyou.launcher.ui.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/**
 * A single shared clock that drives live-tile face cycles (§5). Ticks every 3.2 s
 * and pauses whenever the composition is not RESUMED (launcher off-screen / drawer open).
 * Only ticks while live tiles are enabled by the caller.
 */
@Composable
fun rememberTicker(enabled: Boolean, tickMs: Long = 3200L): Int {
    val tick = remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.LaunchedEffect(lifecycleOwner, enabled) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(tickMs)
                tick.intValue++
            }
        }
    }
    return tick.intValue
}
