package com.example.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.drop

/**
 * Counts how often the person has tapped the tab they were already on. Switching tabs keeps each one where it was
 * left, as in most apps; tapping the open tab again is how to send it back to its top.
 */
val LocalTabReselect = staticCompositionLocalOf<State<Int>> { mutableIntStateOf(0) }

/** Runs [action] each time the open tab is tapped again, but never for taps from before this was shown. */
@Composable
fun OnTabReselect(action: suspend () -> Unit) {
    val taps = LocalTabReselect.current
    val latest = rememberUpdatedState(action)
    LaunchedEffect(taps) {
        snapshotFlow { taps.value }.drop(1).collect { latest.value() }
    }
}
