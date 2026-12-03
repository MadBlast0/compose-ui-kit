package com.example.designsystem.component

import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalSheetMaterial
import com.example.designsystem.material.LocalWindowBackdrop
import com.example.designsystem.material.frostRadius
import com.example.designsystem.material.material
import com.example.designsystem.motion.SheetMotion
import com.example.designsystem.motion.SheetPresentationSpec
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

internal enum class PanelEdge { Bottom, Start, End }

// A sheet holds long lists of words, so in a material it keeps most of its colour and stays easy to read. Drawn over
// the material itself it can keep less, since the material frosts what is behind.
private const val SHEET_FROST_FILL = Opacity.Strong
private const val SHEET_GLASS_FILL = Opacity.Half

// How dark the page behind a fully open panel is: deeper in a dark theme, where a light dim would not read.
private const val DIM_DARK = 0.48f
private const val DIM_LIGHT = 0.2f
private const val DARK_LUMINANCE = 0.5f

/** How far a panel pulled across rather than up can go past open. */
private val SideOverpull = Sizes.Gesture.Threshold

/**
 * The colour a sheet, drawer or dialog shown in its own [window] is filled with. With no material it is [solid]. In a
 * material the window blurs the page behind as strongly as the material frosts, and the fill keeps most of its
 * colour; [overMaterial] lowers it where the material is drawn under the sheet as well.
 */
@Composable
internal fun sheetLook(window: Window?, solid: Color, overMaterial: Boolean = false): Color {
    val material = LocalSheetMaterial.current
    val radius = with(LocalDensity.current) { material.frostRadius.roundToPx() }
    SideEffect {
        if (!material.isNone && radius > 0 && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = radius }
        }
    }
    return when {
        material.isNone -> solid
        overMaterial -> solid.copy(alpha = SHEET_GLASS_FILL)
        else -> solid.copy(alpha = SHEET_FROST_FILL)
    }
}

/**
 * One value drives the panel: 0 is fully open and [extent] is fully off screen, with [SheetMotion]'s physics. Asked to
 * open or close, it moves on [SheetPresentationSpec]; let go, it settles on the rest its speed carries it to.
 */
@Stable
private class PanelMotion(private val scope: CoroutineScope, private val density: Float) {
    var extent by mutableFloatStateOf(0f)
    var position by mutableFloatStateOf(0f)

    /** How far the panel can be pulled past open, in pixels. */
    var overpull = 0f
    private var velocity = 0f
    private var raw = 0f
    private var dragging = false
    private var job: Job? = null

    val measured: Boolean get() = extent > 0f

    val openness: Float get() = if (measured) (1f - position / extent).coerceIn(0f, 1f) else 0f

    private val underpull: Float get() = SheetMotion.lowerRubberBandExtent(extent, 0f, density)

    fun onMeasured(size: Float) {
        val first = !measured
        extent = size
        if (first) {
            position = size
            settle(0f, 0f, SheetPresentationSpec)
        }
    }

    fun drag(delta: Float) {
        if (!dragging) {
            // Picks up from wherever it is, even mid-settle, as the finger's own position.
            dragging = true
            job?.cancel()
            velocity = 0f
            raw = when {
                position < 0f -> SheetMotion.unconstrainedExcess(position, overpull)
                position > extent -> extent + SheetMotion.unconstrainedExcess(position - extent, underpull)
                else -> position
            }
        }
        raw += delta
        position = when {
            raw < 0f -> SheetMotion.rubberBand(raw, overpull)
            raw > extent -> extent + SheetMotion.rubberBand(raw - extent, underpull)
            else -> raw
        }
    }

    fun release(releaseVelocity: Float, onClosed: () -> Unit) {
        if (!dragging) return
        dragging = false
        val rests = listOf(0f, extent)
        val rest = SheetMotion.closestRest(raw, releaseVelocity, rests, density)
        val speed = SheetMotion.constrainedReleaseVelocity(
            releaseVelocity, raw, 0f, extent, overpull, underpull, density,
        )
        val highSpeed = abs(releaseVelocity) >= SheetMotion.HighSpeedThreshold * density
        // A release exactly at its rest is moved a millisecond along, so its speed still shows.
        if (speed != 0f && position == rests[rest]) position += speed * RELEASE_NUDGE_SECONDS
        settle(rests[rest], speed, SheetMotion.springSpec(highSpeed)) {
            if (rest == rests.lastIndex) {
                extent = 0f
                onClosed()
            }
        }
    }

    fun close(onClosed: () -> Unit) {
        dragging = false
        settle(extent, velocity, SheetPresentationSpec) {
            extent = 0f
            onClosed()
        }
    }

    private fun settle(target: Float, startVelocity: Float, spec: AnimationSpec<Float>, then: () -> Unit = {}) {
        job?.cancel()
        job = scope.launch {
            animate(position, target, startVelocity, spec) { value, speed ->
                position = value
                velocity = speed
            }
            velocity = 0f
            then()
        }
    }
}

private const val RELEASE_NUDGE_SECONDS = 0.001f

/**
 * A modal panel that follows the finger, with a dim that tracks its position rather than a timer. Pulled past open it
 * resists; let go, it settles open or closes by where its speed would carry it (see [SheetMotion]).
 */
@Composable
internal fun ModalPanel(
    visible: Boolean,
    onDismiss: () -> Unit,
    edge: PanelEdge,
    alignment: Alignment,
    shape: Shape,
    panelModifier: (maxWidth: Dp, maxHeight: Dp) -> Modifier,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val scrim = AppTheme.colors.scrim
    val dim = if (MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE) DIM_DARK else DIM_LIGHT
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val motion = remember(density) { PanelMotion(coroutineScope, density.density) }
    val latestDismiss by rememberUpdatedState(onDismiss)
    var mounted by remember { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
        } else if (mounted) {
            if (motion.measured) motion.close { mounted = false } else mounted = false
        }
    }
    if (!mounted) return

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val closeDirection = when (edge) {
        PanelEdge.Bottom -> 1f
        PanelEdge.End -> if (rtl) -1f else 1f
        PanelEdge.Start -> if (rtl) 1f else -1f
    }
    val orientation = if (edge == PanelEdge.Bottom) Orientation.Vertical else Orientation.Horizontal
    val close = remember(motion) { { motion.close { latestDismiss() } } }
    val noInteraction = remember { MutableInteractionSource() }
    val scrollConnection = remember(motion) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (edge != PanelEdge.Bottom || motion.position <= 0f || available.y >= 0f) return Offset.Zero
                motion.drag(available.y)
                return Offset(0f, available.y)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (edge != PanelEdge.Bottom || source != NestedScrollSource.UserInput || available.y <= 0f) {
                    return Offset.Zero
                }
                motion.drag(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (edge != PanelEdge.Bottom || motion.position <= 0f) return Velocity.Zero
                motion.release(available.y) { latestDismiss() }
                return available
            }
        }
    }

    PlatformDialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            // The panel moves itself; the window must not fade or slide in on top of that.
            window?.setWindowAnimations(0)
        }
        val statusTop = WindowInsets.statusBars.getTop(density).toFloat()
        val sideOverpull = with(density) { SideOverpull.toPx() }
        // The sheet samples the whole screen's recording, wherever it is opened from, but only where it lies wholly over
        // it: reaching past the recording would smear its edge into streaks. Elsewhere the window's own blur behind is
        // the material.
        val recording = LocalWindowBackdrop.current ?: LocalBackdrop.current
        val material = LocalSheetMaterial.current
        var panelBounds by remember { mutableStateOf<Rect?>(null) }
        val overRecording = recording != null && panelBounds?.let(recording::covers) == true
        val glass = !material.isNone && overRecording
        val panelColor = sheetLook(window, MaterialTheme.colorScheme.surfaceContainerHigh, glass)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(scrim.copy(alpha = dim * motion.openness)) }
                .clickable(noInteraction, indication = null, onClick = close),
        ) {
            Box(
                modifier = panelModifier(maxWidth, maxHeight)
                    .align(alignment)
                    .onSizeChanged {
                        motion.onMeasured(
                            (if (edge == PanelEdge.Bottom) it.height else it.width).toFloat(),
                        )
                    }
                    // Where the sheet rests when open, whatever its slide: translation is applied after this.
                    .onGloballyPositioned {
                        val inWindow = it.boundsInWindow()
                        panelBounds = inWindow.translate(it.positionOnScreen() - it.positionInWindow())
                        // A sheet can be pulled up to the status bar, and at most 100 dp; a drawer a little way across.
                        motion.overpull = if (edge == PanelEdge.Bottom) {
                            SheetMotion.upperRubberBandExtent(inWindow.top, statusTop, density.density)
                        } else {
                            sideOverpull
                        }
                    }
                    .graphicsLayer {
                        if (!motion.measured) alpha = 0f
                        val travel = if (motion.measured) motion.position * closeDirection else 0f
                        if (edge == PanelEdge.Bottom) translationY = travel else translationX = travel
                    }
                    // Pulled past open, the panel's own fill grows to the screen's edge, drawn as one shape with no
                    // seam, so no gap or line opens under it.
                    .drawBehind {
                        val over = (-motion.position).coerceAtLeast(0f)
                        val movedLeft = over * closeDirection > 0f
                        val grown = if (edge == PanelEdge.Bottom) {
                            Size(size.width, size.height + over)
                        } else {
                            Size(size.width + over, size.height)
                        }
                        val shift = if (edge != PanelEdge.Bottom && !movedLeft) -over else 0f
                        translate(left = shift) {
                            drawOutline(shape.createOutline(grown, layoutDirection, this), panelColor)
                        }
                    }
                    .nestedScroll(scrollConnection)
                    .draggable(
                        state = rememberDraggableState { delta -> motion.drag(delta * closeDirection) },
                        orientation = orientation,
                        onDragStopped = { velocity ->
                            motion.release(velocity * closeDirection) { latestDismiss() }
                        },
                    )
                    .clickable(noInteraction, indication = null) {},
            ) {
                if (glass) {
                    // The material under the sheet's own fill, which the drawing above lays beneath it: the fill tints
                    // it from inside so the words read, and still fills the gap when the sheet is pulled past open.
                    Box(Modifier.matchParentSize().material(shape, panelColor, material, recording))
                }
                content(close)
            }
        }
    }
}
