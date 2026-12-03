package com.example.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * A place drawn over a layer that is faded or masked, so a control from inside that layer can show whole on top of it:
 * a "back to top" pill over a fade along the bottom, for one. The holder draws [OverlaySlotBox]
 * over the layer and provides the slot through [LocalOverlaySlot]; what is inside calls [Show].
 */
@Stable
class OverlaySlot {
    internal var content by mutableStateOf<(@Composable BoxScope.() -> Unit)?>(null)
}

/** The slot drawn over the layer this is read in, or null when nothing is drawn over it. */
val LocalOverlaySlot = staticCompositionLocalOf<OverlaySlot?> { null }

/** Draws [content] in this slot for as long as the caller stays composed. */
@Composable
fun OverlaySlot.Show(content: @Composable BoxScope.() -> Unit) {
    val latest by rememberUpdatedState(content)
    DisposableEffect(this) {
        val shown: @Composable BoxScope.() -> Unit = { latest(this) }
        this@Show.content = shown
        onDispose { if (this@Show.content === shown) this@Show.content = null }
    }
}

/** Where a slot's content is drawn: placed over the faded layer, the same size. It takes no touches of its own. */
@Composable
fun OverlaySlotBox(slot: OverlaySlot, modifier: Modifier = Modifier) {
    Box(modifier) { slot.content?.invoke(this) }
}
