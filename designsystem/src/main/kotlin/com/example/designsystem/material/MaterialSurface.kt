package com.example.designsystem.material

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.designsystem.component.pressScale
import com.example.designsystem.motion.MotionScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max

/**
 * Draws [material] behind this element, clipped to [shape], with [color] over it. [color] is the element's own fill:
 * pass it through [fill] so it is solid with no material and lets the material show through otherwise.
 *
 * The material samples [backdrop], what this element floats over (see [BackdropScope]). With no backdrop, or with
 * [Material.None], only [color] is drawn.
 *
 * - [glow]: the light under a finger ([rememberPressGlow]); also put [pressGlow] on this element to feed it.
 * - [tone]: measures what shows through, so the content can take an ink that reads on it ([rememberBackdropTone]).
 * - [beneath]: a second recording drawn under [backdrop], for a lens over a control whose own recording has clear
 *   parts, so the page shows through them.
 * - [magnify]: for a lens that grows by a scale transform, such as a lifted thumb. What is behind is then sampled at
 *   its own size and grows with the lens, so the lens magnifies. Otherwise a scaled element still shows what is
 *   exactly behind it.
 * - [focus] and [zoom]: for a magnifier, the point on the screen to show at the middle and how much to enlarge
 *   it; [underlay] fills whatever lies past the recording's edge there.
 */
@Composable
fun Modifier.material(
    shape: Shape,
    color: Color,
    material: Material = LocalMaterial.current,
    backdrop: Backdrop? = LocalBackdrop.current,
    glow: PressGlow? = null,
    tone: BackdropTone? = null,
    magnify: Boolean = false,
    beneath: Backdrop? = null,
    focus: (() -> Offset)? = null,
    zoom: () -> Float = { 1f },
    underlay: Color = Color.Transparent,
): Modifier {
    if (material.isNone || backdrop == null) return this.clip(shape).drawBehind { drawRect(color) }
    val layer = rememberGraphicsLayer()
    val probe = if (tone != null) rememberGraphicsLayer() else null
    val scope = rememberCoroutineScope()
    val optics = remember { Optics() }
    val dark = MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE
    val placement = remember { Placement() }
    return this
        .onGloballyPositioned { coordinates ->
            val width = coordinates.size.width.toFloat()
            val height = coordinates.size.height.toFloat()
            if (width <= 0f || height <= 0f) return@onGloballyPositioned
            // Two corners rather than one, so a scale transform on this element or above it is seen.
            val topLeft = coordinates.localToScreen(Offset.Zero)
            val bottomRight = coordinates.localToScreen(Offset(width, height))
            placement.center = (topLeft + bottomRight) / 2f
            placement.scale = Offset((bottomRight.x - topLeft.x) / width, (bottomRight.y - topLeft.y) / height)
        }
        .clip(shape)
        .drawBehind {
            // Read while drawing, so this redraws whenever the content behind it is drawn again.
            val version = backdrop.version
            beneath?.version
            val look = material.lookFor(size.minDimension.toDp(), this, dark)
            val radii = cornerRadii(shape, size, layoutDirection, this)
            // The recording reaches past the edges, so the blur has no dark rim and the lens has something to bend in.
            val padding = ceil(max(look.blur * BLUR_REACH, look.amount)).toInt()
            val enlarge = zoom().coerceAtLeast(MIN_ZOOM)
            val sampling = (if (magnify) Offset(1f, 1f) else placement.scale) / enlarge
            val center = focus?.invoke() ?: placement.center
            layer.topLeft = IntOffset(-padding, -padding)
            layer.renderEffect = optics.effect(look, size, radii, padding.toFloat())?.asComposeRenderEffect()
            val middle = Offset(size.width / 2f + padding, size.height / 2f + padding)
            layer.record(size = IntSize(size.width.toInt() + padding * 2, size.height.toInt() + padding * 2)) {
                if (underlay.alpha > 0f) drawRect(underlay)
                beneath?.let { drawBehindAt(it, center, sampling, middle) }
                drawBehindAt(backdrop, center, sampling, middle)
            }
            drawLayer(layer)
            drawRect(color)
            glow?.let { drawPressGlow(it) }
            if (look.rim > 0f) {
                optics.rim(size, radii, look.edgeWidth)
                drawRect(ShaderBrush(optics.rim), alpha = look.rim * RIM_ALPHA)
            }
            if (tone != null && probe != null) {
                tone.due
                probeTone(tone, probe, scope, backdrop, version, placement, sampling, color)
            }
        }
}

/** Where an element is on the screen, kept from its last layout for drawing. */
private class Placement {
    var center by mutableStateOf(Offset.Zero)
    var scale by mutableStateOf(Offset(1f, 1f))
}

/**
 * Draws [backdrop] so that the point of this layer at [middle] shows what lies on the screen at [center], with each
 * pixel of this layer covering [sampling] pixels of the screen.
 */
private fun DrawScope.drawBehindAt(backdrop: Backdrop, center: Offset, sampling: Offset, middle: Offset) {
    translate(middle.x, middle.y) {
        scale(1f / sampling.x, 1f / sampling.y, pivot = Offset.Zero) {
            translate(backdrop.origin.x - center.x, backdrop.origin.y - center.y) {
                drawLayer(backdrop.layer)
            }
        }
    }
}

/** Starts a reading of what lies behind for [tone] when one is due, or schedules one for when it will be. */
private fun DrawScope.probeTone(
    tone: BackdropTone,
    probe: GraphicsLayer,
    scope: CoroutineScope,
    backdrop: Backdrop,
    version: Int,
    placement: Placement,
    sampling: Offset,
    fill: Color,
) {
    val wait = tone.wait(version) ?: return
    if (wait > 0L) {
        tone.waiting = true
        scope.launch {
            delay(wait)
            tone.waiting = false
            tone.due++
        }
        return
    }
    tone.started(version)
    val middle = Offset(size.width / 2f, size.height / 2f)
    val shrink = Offset(PROBE_SIZE / size.width, PROBE_SIZE / size.height)
    probe.record(size = IntSize(PROBE_SIZE, PROBE_SIZE)) {
        scale(shrink.x, shrink.y, pivot = Offset.Zero) { drawBehindAt(backdrop, placement.center, sampling, middle) }
    }
    scope.launch {
        try {
            val image = probe.toImageBitmap()
            tone.read(withContext(Dispatchers.Default) { averageColor(image) }, fill)
        } catch (cancelled: CancellationException) {
            tone.failed()
            throw cancelled
        } catch (failure: Exception) {
            // A reading that fails, such as when the window goes away mid-read, is simply taken again later.
            tone.failed()
        }
    }
}

/**
 * A floating surface in [material]: a button over an image, a search bar, a bar of tabs, a card. Clickable when given
 * [onClick] or [onLongClick], with the kit's press scale and, in glass, the light under the finger. Content is drawn in
 * the theme's on-surface colour; with [adaptiveInk], in glass, in whichever ink reads on what shows through.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MaterialSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    material: Material = LocalMaterial.current,
    /** The surface's own colour: solid with no material, a light wash over it otherwise. */
    color: Color = MaterialTheme.colorScheme.surfaceVariant,
    backdrop: Backdrop? = LocalBackdrop.current,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    adaptiveInk: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val shown = material.over(backdrop)
    val interactionSource = remember { MutableInteractionSource() }
    val clickable = onClick != null || onLongClick != null
    val glow = if (clickable && !shown.isNone) rememberPressGlow() else null
    val tone = if (adaptiveInk && !shown.isNone) rememberBackdropTone() else null
    Box(
        modifier
            .then(if (clickable) Modifier.pressScale(interactionSource, MotionScale.PressDeep) else Modifier)
            .then(if (glow != null) Modifier.pressGlow(glow) else Modifier)
            .material(shape, shown.fill(color), shown, backdrop, glow = glow, tone = tone)
            .then(
                if (clickable) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick ?: {},
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = contentAlignment,
    ) {
        val box = this
        TonedInk(tone) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { box.content() }
        }
    }
}

/** How many blur radii the recording reaches past the edge; a Gaussian blur fades to nothing by about three. */
private const val BLUR_REACH = 3f

/** The least a magnifier may enlarge by, so its sampling never divides by nothing. */
private const val MIN_ZOOM = 0.01f

/** The rim light's strength at full refraction. */
private const val RIM_ALPHA = 0.4f

/** The side, in pixels, of the tiny copy of what is behind that a [BackdropTone] reads. */
private const val PROBE_SIZE = 8

/** Below this background luminance the theme is dark, and glass takes its dark face. */
internal const val DARK_LUMINANCE = 0.5f
