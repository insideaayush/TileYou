package com.tileyou.launcher.ui.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

private const val BeatMs = 800L
private const val CycleBeats = 12
private const val VisibleBeats = 4

/**
 * Shared clock for live-tile flips. A beat is 800 ms, and each tile shows its
 * live face for 3.2 s of a 9.6 s cycle. The clock pauses off-screen.
 */
@Composable
fun rememberTicker(enabled: Boolean): Int {
    val tick = remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.LaunchedEffect(lifecycleOwner, enabled) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(BeatMs)
                tick.intValue++
            }
        }
    }
    return tick.intValue
}

/** True on this tile's own slice of the cycle, so neighbors never flip together. */
fun liveFaceVisible(tick: Int, order: Int): Boolean {
    val pos = (tick + order).mod(CycleBeats)
    return pos < VisibleBeats
}
