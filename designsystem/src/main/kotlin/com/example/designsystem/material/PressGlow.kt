package com.example.designsystem.material

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.exp

/**
 * The soft light that comes up under a finger pressed on glass, follows it while it moves, and spreads out as it
 * fades once the finger lifts. On a small control the whole surface brightens as well; on a large one only the spot
 * under the finger does. Drawn by [material] when given one, over the material and the surface's own colour and under
 * its content.
 */
@Stable
class PressGlow internal constructor(private val scope: CoroutineScope) {
    private val strength = Animatable(0f, VISIBILITY)
    private val spread = Animatable(0f, VISIBILITY)

    /** Where the finger is, in the surface's own coordinates. */
    internal var position by mutableStateOf(Offset.Zero)
        private set

    /** 0 with no finger down, 1 at full light. */
    internal val progress: Float get() = strength.value

    /** 0 while held, rising to 1 as the light spreads out and fades after the finger lifts. */
    internal val dissipation: Float get() = spread.value

    internal fun press(at: Offset) {
        position = at
        scope.launch { spread.snapTo(0f) }
        scope.launch { strength.animateTo(1f, Motion.GlowIn.spec()) }
    }

    internal fun move(to: Offset) {
        position = to
    }

    internal fun release() {
        scope.launch { strength.animateTo(0f, Motion.GlowOut.spec()) }
        scope.launch { spread.animateTo(1f, Motion.GlowOut.spec()) }
    }

    /** Something else, such as a scrolling list, has taken the gesture: the light goes out at once. */
    internal fun cancel() {
        scope.launch { strength.snapTo(0f) }
        scope.launch { spread.snapTo(0f) }
    }

    private companion object {
        const val VISIBILITY = 0.001f
    }
}

@Composable
fun rememberPressGlow(): PressGlow {
    val scope = rememberCoroutineScope()
    return remember(scope) { PressGlow(scope) }
}

/** A [PressGlow] for a pressable surface drawn in [material], or null with none, since solid surfaces do not glow. */
@Composable
fun rememberPressGlow(material: Material): PressGlow? = if (material.isNone) null else rememberPressGlow()

/**
 * Feeds [glow] the finger's position. It only watches: the touch still reaches the element's own click and drag
 * handling. Put it on the same element as its [material], so both share one set of coordinates. With no [glow] it does
 * nothing.
 */
fun Modifier.pressGlow(glow: PressGlow?): Modifier = if (glow == null) this else pointerInput(glow) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        glow.press(down.position)
        while (true) {
            // The final pass sees what every other handler did, so a scroll that took the gesture can be told apart.
            val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) {
                glow.release()
                break
            }
            if (change.isConsumed && change.positionChange() != Offset.Zero) {
                glow.cancel()
                break
            }
            glow.move(change.position)
        }
    }
}

/** Draws [glow] over what is already drawn here, lightening it as a screen of light would. */
internal fun DrawScope.drawPressGlow(glow: PressGlow) {
    val strength = glow.progress
    if (strength <= 0f || size.minDimension <= 0f) return
    val compact = size.maxDimension < CompactExtent.toPx()
    // 0 on a small control, rising to 1 on a large surface: the larger it is, the less of it lights up at once.
    val largeness = if (compact) 0f else ((size.minDimension - SmallSide.toPx()) / GrowthRange.toPx()).coerceIn(0f, 1f)
    val whole = strength * (1f - largeness)
    val spot = strength * if (compact) 1f else LARGE_SPOT - LARGE_SPOT_FALL * largeness
    val radius = minOf(size.minDimension * SPOT_SHARE, MaxSpot.toPx()) * (1f + SPREAD * glow.dissipation)
    val center = Offset(
        glow.position.x.coerceIn(0f, size.width),
        glow.position.y.coerceIn(0f, size.height),
    )
    if (whole > 0f) drawRect(Palette.White, alpha = whole * WHOLE_LIGHT, blendMode = BlendMode.Screen)
    drawRect(
        Brush.radialGradient(*GlowStops, center = center, radius = radius * SPOT_REACH),
        alpha = spot * SPOT_LIGHT,
        blendMode = BlendMode.Screen,
    )
}

/** A control whose longer side is under this counts as small. */
private val CompactExtent = 120.dp

/** Where a surface's shorter side starts counting as large, and over how much more it is fully large. */
private val SmallSide = 44.dp
private val GrowthRange = 116.dp

/** The spot's radius as a share of the shorter side, and at most [MaxSpot]. */
private const val SPOT_SHARE = 0.75f
private val MaxSpot = 80.dp

/** How much further the spot spreads as it fades, as a multiple of its radius. */
private const val SPREAD = 3f

/** How far the spot's soft edge reaches past its radius. */
private const val SPOT_REACH = 1.5f

/** The spot's strength on a large surface, falling by [LARGE_SPOT_FALL] as it grows to fully large. */
private const val LARGE_SPOT = 0.3f
private const val LARGE_SPOT_FALL = 0.1f

/** How bright the light is at full strength, over the whole surface and at the spot's centre. */
private const val WHOLE_LIGHT = 0.12f
private const val SPOT_LIGHT = 0.5f

/** A Gaussian falloff from the centre to the edge of [SPOT_REACH]. */
private val GlowStops: Array<Pair<Float, Color>> = Array(GLOW_STEPS + 1) { step ->
    val x = step / GLOW_STEPS.toFloat()
    x to Palette.White.copy(alpha = exp(-GLOW_FALLOFF * x * x))
}
private const val GLOW_STEPS = 8
private const val GLOW_FALLOFF = 4.5f
