package com.example.designsystem.material

import androidx.compose.ui.graphics.luminance
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.max

/** One shape of a [liquidGlass] outline: a rounded rectangle in the surface's own pixels, a capsule by default. */
@Immutable
data class LiquidLobe(val bounds: Rect, val radius: Float = bounds.minDimension / 2f)

/**
 * Draws glass in [material] behind this element whose outline is [lobes] joined into one liquid shape: where two come
 * within [smoothing] pixels of each other a neck grows between them, widening only where their edges face, so shapes
 * side by side keep their own edges. As they part the neck thins and breaks.
 *
 * Both are read while drawing, so animating them redraws without recomposing. At most [MaxLobes] shapes are drawn.
 * Nothing is clipped: content inside sits over the glass. With no material, or nothing to sample, the outline is
 * filled with [color] alone.
 */
@Composable
fun Modifier.liquidGlass(
    lobes: () -> List<LiquidLobe>,
    smoothing: () -> Float,
    color: Color,
    material: Material = LocalMaterial.current,
    backdrop: Backdrop? = LocalBackdrop.current,
): Modifier {
    val shaders = remember { LiquidShaders() }
    val dark = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE
    val layer = rememberGraphicsLayer()
    val placement = remember { FloatArray(2) }
    val shown = material.over(backdrop)
    return this
        .onGloballyPositioned {
            val origin = it.localToScreen(Offset.Zero)
            placement[0] = origin.x
            placement[1] = origin.y
        }
        .drawBehind {
            val shapes = lobes().filter { !it.bounds.isEmpty }.take(MaxLobes)
            if (shapes.isEmpty()) return@drawBehind
            val join = smoothing().coerceAtLeast(0f)
            val reach = shapes.map { it.bounds }.reduce { a, b ->
                Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
            }.inflate(join * SMOOTHING_REACH + 1f)
            shaders.outline(shapes, join)
            val source = backdrop
            if (shown.isNone || source == null) {
                drawRect(shaders.fill(color.copy(alpha = 1f), 0f, 0f), reach.topLeft, reach.size)
                return@drawBehind
            }
            source.version
            val look = shown.lookFor(shapes.minOf { it.bounds.minDimension }.toDp(), this, dark)
            val padding = ceil(max(look.blur * BLUR_REACH, look.amount * 2f)).toInt()
            val area = reach.inflate(padding.toFloat())
            val left = area.left.toInt()
            val top = area.top.toInt()
            layer.topLeft = IntOffset(left, top)
            var effect: RenderEffect? = if (look.saturation != 1f || look.black != 0f || look.white != 1f) {
                shaders.vibrancy(look.saturation, look.black, look.white)
            } else {
                null
            }
            if (look.blur > 0f) {
                val soft = RenderEffect.createBlurEffect(look.blur, look.blur, Shader.TileMode.CLAMP)
                effect = effect?.let { RenderEffect.createChainEffect(soft, it) } ?: soft
            }
            val at = Offset(left.toFloat(), top.toFloat())
            val bend = shaders.glass(at, look.height, look.amount, look.dispersion, look.edgeWidth)
            val chain = effect?.let { RenderEffect.createChainEffect(bend, it) } ?: bend
            layer.renderEffect = chain.asComposeRenderEffect()
            layer.record(IntSize(ceil(area.width).toInt() + 1, ceil(area.height).toInt() + 1)) {
                translate(source.origin.x - placement[0] - left, source.origin.y - placement[1] - top) {
                    drawLayer(source.layer)
                }
            }
            drawLayer(layer)
            drawRect(shaders.fill(shown.fill(color), look.rim * RIM_ALPHA, look.edgeWidth), reach.topLeft, reach.size)
        }
}

/** The shaders for one liquid surface, set per frame. */
private class LiquidShaders {
    private val glass = RuntimeShader(LiquidGlassShader)
    private val fill = RuntimeShader(LiquidFillShader)
    private val lift = RuntimeShader(VibrancyShader)
    private val rects = FloatArray(MaxLobes * 4)
    private val radii = FloatArray(MaxLobes)

    fun outline(lobes: List<LiquidLobe>, smoothing: Float) {
        rects.fill(0f)
        radii.fill(0f)
        lobes.forEachIndexed { index, lobe ->
            rects[index * 4] = lobe.bounds.center.x
            rects[index * 4 + 1] = lobe.bounds.center.y
            rects[index * 4 + 2] = lobe.bounds.width / 2f
            rects[index * 4 + 3] = lobe.bounds.height / 2f
            radii[index] = lobe.radius.coerceIn(0f, lobe.bounds.minDimension / 2f)
        }
        for (shader in listOf(glass, fill)) {
            shader.setFloatUniform("lobes", rects)
            shader.setFloatUniform("radii", radii)
            shader.setFloatUniform("lobeCount", lobes.size.toFloat())
            shader.setFloatUniform("smoothing", smoothing)
        }
    }

    fun fill(color: Color, rim: Float, rimWidth: Float): ShaderBrush {
        val a = color.alpha
        fill.setFloatUniform("fill", color.red * a, color.green * a, color.blue * a, a)
        fill.setFloatUniform("rimStrength", rim)
        fill.setFloatUniform("rimWidth", rimWidth)
        fill.setFloatUniform("curvature", RIM_CURVATURE)
        return ShaderBrush(fill)
    }

    fun glass(origin: Offset, height: Float, amount: Float, dispersion: Float, edgeWidth: Float): RenderEffect {
        glass.setFloatUniform("captureOrigin", origin.x, origin.y)
        glass.setFloatUniform("height", height)
        glass.setFloatUniform("amount", amount)
        glass.setFloatUniform("outerHeight", height * OUTER_HEIGHT)
        glass.setFloatUniform("outerAmount", amount * OUTER_AMOUNT)
        glass.setFloatUniform("outerOpacity", OUTER_OPACITY)
        glass.setFloatUniform("edgeWidth", edgeWidth)
        glass.setFloatUniform("dispersion", dispersion)
        return RenderEffect.createRuntimeShaderEffect(glass, "content")
    }

    fun vibrancy(saturation: Float, black: Float = 0f, white: Float = 1f): RenderEffect {
        lift.setFloatUniform("saturation", saturation)
        lift.setFloatUniform("black", black)
        lift.setFloatUniform("white", white)
        return RenderEffect.createRuntimeShaderEffect(lift, "content")
    }
}

/** The most shapes one liquid outline joins. */
const val MaxLobes = 8

private const val SMOOTHING_REACH = 0.25f
private const val BLUR_REACH = 3f
private const val OUTER_HEIGHT = 0.35f
private const val OUTER_AMOUNT = 0.3f
private const val OUTER_OPACITY = 0.6f
private const val RIM_ALPHA = 0.4f
private const val RIM_CURVATURE = 0.75f

/** The joined outline of up to eight rounded rectangles, each blended into the ones before it. */
private const val LiquidFieldFunctions = """
uniform float4 lobes[8];
uniform float radii[8];
uniform float lobeCount;
uniform float smoothing;
""" + RoundedFieldFunctions + """
float3 liquidField(float2 p) {
    float3 a = roundedField(p - lobes[0].xy, lobes[0].zw, radii[0], 0.5);
    for (int i = 1; i < 8; ++i) {
        if (float(i) < lobeCount) {
            float3 b = roundedField(p - lobes[i].xy, lobes[i].zw, radii[i], 0.5);
            float k = smoothing * clamp(0.5 - 0.5 * dot(a.yz, b.yz), 0.0, 1.0);
            if (k <= 0.000001) {
                a = a.x < b.x ? a : b;
            } else {
                float h = clamp(0.5 + 0.5 * (a.x - b.x) / k, 0.0, 1.0);
                a = float3(mix(a.x, b.x, h) - k * h * (1.0 - h), safeNormal(mix(a.yz, b.yz, h)));
            }
        }
    }
    return a;
}
float liquidCoverage(float3 field) {
    float aa = max(abs(field.y) + abs(field.z), 0.0001);
    return -field.x < -5.0 ? 0.0 : clamp(-field.x / aa + 0.5, 0.0, 1.0);
}
"""

private const val LiquidGlassShader = LiquidFieldFunctions + """
uniform shader content;
uniform float2 captureOrigin;
uniform float height;
uniform float amount;
uniform float outerHeight;
uniform float outerAmount;
uniform float outerOpacity;
uniform float edgeWidth;
uniform float dispersion;
""" + LensFunctions + """
half4 main(float2 coordinate) {
    float3 field = liquidField(coordinate + captureOrigin);
    float coverage = liquidCoverage(field);
    if (coverage <= 0.0) return half4(0.0);
    float sd = field.x;
    float2 shift = field.yz * displacement(sd, 1.0 / max(height, 0.001), -amount);
    half4 result = dispersion > 0.0
        ? spectrum(coordinate + shift, shift * dispersion)
        : content.eval(coordinate + shift);
    if (outerHeight > 0.0 && outerAmount != 0.0) {
        half4 outer = content.eval(coordinate + field.yz * displacement(sd, 1.0 / outerHeight, outerAmount));
        float weight = outerOpacity * clamp((sd + edgeWidth) / max(edgeWidth, 0.001), 0.0, 1.0);
        result = mix(result, outer, half(weight));
    }
    return result * half(coverage);
}
"""

private const val LiquidFillShader = LiquidFieldFunctions + """
uniform half4 fill;
uniform float rimStrength;
uniform float rimWidth;
uniform float curvature;
""" + RimFunctions + """
half4 main(float2 p) {
    float3 field = liquidField(p);
    float coverage = liquidCoverage(field);
    if (coverage <= 0.0) return half4(0.0);
    float light = rimStrength > 0.0 ? rimLight(-field.x, safeNormal(field.yz), rimWidth, RIM_ANGLE, curvature) : 0.0;
    return min(fill + half4(half(light * rimStrength)), half4(1.0)) * half(coverage);
}
"""
