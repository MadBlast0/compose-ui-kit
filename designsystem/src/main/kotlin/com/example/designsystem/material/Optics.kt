// One shared field for every effect, refraction and dispersion as continuous strengths, dispersion along every
// edge, and a plain white rim light.
package com.example.designsystem.material

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * The shaders behind [Material], kept for the life of one surface. Uniforms are in the surface's own pixels; the
 * recording it bends is [padding] larger on every side, so bent edges have something to show.
 */
internal class Optics {
    private val lens = RuntimeShader(LensShader)
    private val vibrancy = RuntimeShader(VibrancyShader)
    val rim = RuntimeShader(RimShader)

    /** The effect for one frame: colour lift, then frost, then the lens, in that order. */
    fun effect(look: OpticalLook, size: Size, radii: FloatArray, padding: Float): RenderEffect? {
        var effect: RenderEffect? = null
        if (look.saturation != 1f || look.black != 0f || look.white != 1f) {
            vibrancy.setFloatUniform("saturation", look.saturation)
            vibrancy.setFloatUniform("black", look.black)
            vibrancy.setFloatUniform("white", look.white)
            effect = RenderEffect.createRuntimeShaderEffect(vibrancy, "content")
        }
        if (look.blur > 0f) {
            val blur = RenderEffect.createBlurEffect(look.blur, look.blur, Shader.TileMode.CLAMP)
            effect = effect?.let { RenderEffect.createChainEffect(blur, it) } ?: blur
        }
        if (look.height > 0f && look.amount > 0f) {
            lens.setFloatUniform("size", size.width, size.height)
            lens.setFloatUniform("cornerRadii", radii)
            lens.setFloatUniform("capturePadding", padding)
            lens.setFloatUniform("height", look.height)
            lens.setFloatUniform("amount", look.amount)
            lens.setFloatUniform("outerHeight", look.height * OUTER_HEIGHT)
            lens.setFloatUniform("outerAmount", look.amount * OUTER_AMOUNT)
            lens.setFloatUniform("outerOpacity", OUTER_OPACITY)
            lens.setFloatUniform("edgeWidth", look.edgeWidth)
            lens.setFloatUniform("depth", DEPTH)
            lens.setFloatUniform("dispersion", look.dispersion)
            val bend = RenderEffect.createRuntimeShaderEffect(lens, "content")
            effect = effect?.let { RenderEffect.createChainEffect(bend, it) } ?: bend
        }
        return effect
    }

    /** Sets the rim light for one frame. Drawn as a brush over the surface. */
    fun rim(size: Size, radii: FloatArray, width: Float) {
        rim.setFloatUniform("size", size.width, size.height)
        rim.setFloatUniform("cornerRadii", radii)
        rim.setFloatUniform("height", width)
        rim.setFloatUniform("angle", RIM_ANGLE_RADIANS)
        rim.setFloatUniform("curvature", RIM_CURVATURE)
    }
}

/** A material's numbers in pixels, for one surface size. See [Material.lookFor]. */
internal data class OpticalLook(
    val blur: Float,
    val height: Float,
    val amount: Float,
    val dispersion: Float,
    val saturation: Float,
    /** The glass face's luminance range: what black and white map to. 0 and 1 leave it alone. */
    val black: Float = 0f,
    val white: Float = 1f,
    val rim: Float,
    val edgeWidth: Float,
)

/** Each corner's radius in pixels, clockwise from the top left, for the shaders' edge field. */
internal fun cornerRadii(shape: Shape, size: Size, direction: LayoutDirection, density: Density): FloatArray {
    val limit = size.minDimension / 2f
    fun bounded(vararg r: Float) = FloatArray(4) { r[it].coerceIn(0f, limit) }
    if (shape is CornerBasedShape) {
        val ltr = direction == LayoutDirection.Ltr
        return bounded(
            (if (ltr) shape.topStart else shape.topEnd).toPx(size, density),
            (if (ltr) shape.topEnd else shape.topStart).toPx(size, density),
            (if (ltr) shape.bottomEnd else shape.bottomStart).toPx(size, density),
            (if (ltr) shape.bottomStart else shape.bottomEnd).toPx(size, density),
        )
    }
    return when (val outline = shape.createOutline(size, direction, density)) {
        is Outline.Rectangle -> FloatArray(4)
        is Outline.Rounded -> outline.roundRect.run {
            bounded(topLeftCornerRadius.x, topRightCornerRadius.x, bottomRightCornerRadius.x, bottomLeftCornerRadius.x)
        }
        is Outline.Generic -> FloatArray(4) { limit }
    }
}

// The outer ray bends what lies just inside the edge the other way, so the rim reads as thick glass.
private const val OUTER_HEIGHT = 0.35f
private const val OUTER_AMOUNT = 0.3f
private const val OUTER_OPACITY = 0.6f

// How much the middle bulges like a lens rather than staying flat: 0 flat, 1 a full dome.
private const val DEPTH = 0.5f

private const val RIM_CURVATURE = 0.75f

/** The rim light comes from the side (90°), so it lights a pill's ends rather than its top and bottom. */
private const val RIM_ANGLE_RADIANS = 1.5707964f

/** Distance to a rounded rectangle's edge (negative inside) and the direction out of it, around its centre. */
internal const val RoundedFieldFunctions = """
float2 safeNormal(float2 v) { return v / max(length(v), 0.000001); }
float3 roundedField(float2 point, float2 halfExtent, float radius, float normalMix) {
    if (radius <= 0.000001) {
        float2 edge = abs(point) - halfExtent;
        float2 signs = float2(point.x < 0.0 ? -1.0 : 1.0, point.y < 0.0 ? -1.0 : 1.0);
        float2 normal = signs * (edge.x > edge.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
        float2 oval = safeNormal(float2(point.x, point.y * halfExtent.x / max(halfExtent.y, 0.000001)));
        return float3(max(edge.x, edge.y), safeNormal(mix(normal, oval, normalMix)));
    }
    // A continuous corner: the curve eases out of the straight edges instead of meeting them as a circular arc.
    float expandedRadius = radius * 1.5286649465560913;
    float2 curvature = clamp(2.8915570351735034 - 1.4457785175867517 * (halfExtent * 2.0) / expandedRadius, 0.0, 1.0);
    float baseRadius = mix(expandedRadius, radius, max(curvature.x, curvature.y));
    float2 edge = abs(point) - halfExtent;
    float2 circle = edge + baseRadius;
    float interior = min(max(circle.x, circle.y), 0.0);
    float2 z = max((edge + expandedRadius) / expandedRadius, 0.0);
    float largest = max(z.x, z.y);
    float t = largest > 0.0 ? clamp(min(z.x, z.y) / largest, 0.0, 1.0) : 0.0;
    float d = length(z);
    float polynomial = ((((-0.926054 * t + 3.15601) * t - 3.64122) * t + 1.26803) * t + 0.268531) * t * t;
    float raw = d + 1.0 - 1.0 / (1.0 - polynomial * clamp(d, 0.0, 1.0));
    float alternate = 0.3458344340324402 + 0.6541655659675598 * length(max(1.5286649465560913 * z - 0.528665, 0.0));
    float weight = clamp((z.y > z.x ? 1.0 : -1.0) * (t - 1.0) + 0.5, 0.0, 1.0);
    float corrected = mix(mix(raw, alternate, curvature.x), mix(raw, alternate, curvature.y), weight);
    float distance = interior + expandedRadius * float(half(corrected - 1.0));
    float2 positive = safeNormal(max(circle, 0.0));
    if (positive.x + positive.y <= 0.0) positive = circle.x > circle.y ? float2(1.0, 0.0) : float2(0.0, 1.0);
    float2 normal = positive * float2(point.x < 0.0 ? -1.0 : 1.0, point.y < 0.0 ? -1.0 : 1.0);
    float2 oval = safeNormal(float2(point.x, point.y * halfExtent.x / max(halfExtent.y, 0.000001)));
    return float3(distance, safeNormal(mix(normal, oval, normalMix)));
}
"""

/** [RoundedFieldFunctions] for one surface of `size` and `cornerRadii`, for every effect on it. */
private const val FieldFunctions = """
uniform float2 size;
uniform float4 cornerRadii;
""" + RoundedFieldFunctions + """
float radiusAt(float2 p) {
    return p.y < size.y * 0.5
        ? (p.x < size.x * 0.5 ? cornerRadii.x : cornerRadii.y)
        : (p.x < size.x * 0.5 ? cornerRadii.w : cornerRadii.z);
}
float3 glassField(float2 p, float normalMix) {
    return roundedField(p - size * 0.5, size * 0.5, radiusAt(p), normalMix);
}
"""

/**
 * The bend at the edge and the split into colours, shared by every lens. Needs `content` declared first.
 */
internal const val LensFunctions = """
float displacement(float signedDistance, float inverseHeight, float signedAmount) {
    float u = clamp(-signedDistance * inverseHeight, 0.0, 1.0);
    return signedAmount * (1.0 - clamp(sqrt(u * (2.0 - u)), 0.0, 1.0));
}
float3 straight(half4 c) { return float3(c.rgb) / max(float(c.a), 0.000001); }
half4 spectrum(float2 coordinate, float2 delta) {
    float3 result = float3(0.0);
    float alpha = 0.0;
    for (int band = 0; band < 7; ++band) {
        half4 s = content.eval(coordinate + delta * ((3.0 - float(band)) / 3.0));
        float3 c = straight(s);
        float rw = max(1.0 - float(band) / 3.0, 0.0) * 0.5;
        float gw = max(1.0 - abs(float(band) - 3.0) / 3.0, 0.0) / 3.0;
        float bw = max(1.0 - float(6 - band) / 3.0, 0.0) * 0.5;
        result += float3(c.r * rw, c.g * gw, c.b * bw);
        alpha += float(s.a);
    }
    alpha /= 7.0;
    return half4(half3(result * alpha), half(alpha));
}
"""

/**
 * Bends what is behind toward the middle near the edge, like the thick rim of a lens. `height` is how far in from the
 * edge the bend reaches and `amount` how far it pulls; `dispersion` splits the bent light into colours.
 */
private const val LensShader = FieldFunctions + """
uniform shader content;
uniform float capturePadding;
uniform float height;
uniform float amount;
uniform float outerHeight;
uniform float outerAmount;
uniform float outerOpacity;
uniform float edgeWidth;
uniform float depth;
uniform float dispersion;
""" + LensFunctions + """
half4 main(float2 coordinate) {
    float2 p = coordinate - capturePadding;
    float3 field = glassField(p, depth);
    float sd = field.x;
    if (sd > 0.0 || -sd >= max(height, outerHeight)) return content.eval(coordinate);
    float2 shift = field.yz * displacement(sd, 1.0 / max(height, 0.001), -amount);
    half4 result = dispersion > 0.0
        ? spectrum(coordinate + shift, shift * dispersion)
        : content.eval(coordinate + shift);
    if (outerHeight > 0.0 && outerAmount != 0.0) {
        half4 outer = content.eval(coordinate + field.yz * displacement(sd, 1.0 / outerHeight, outerAmount));
        float weight = outerOpacity * clamp((sd + edgeWidth) / max(edgeWidth, 0.001), 0.0, 1.0);
        result = mix(result, outer, half(weight));
    }
    return result;
}
"""

/**
 * Glass's colour response. In gamma-encoded sRGB, as glass responses are measured: luminance is remapped to
 * `black`..`white`, and colour around it is lifted by `saturation`, so what shows through stays rich after frost has
 * softened it. With black 0 and white 1 it is a plain saturation lift.
 */
internal const val VibrancyShader = """
uniform shader content;
uniform float saturation;
uniform float black;
uniform float white;
float3 encode(float3 v) {
    float3 m = max(v, float3(0.0));
    return mix(1.055 * pow(max(m, float3(0.0031308)), float3(0.41666666)) - 0.055, 12.92 * m, step(m, float3(0.0031308)));
}
float3 decode(float3 v) {
    float3 m = max(v, float3(0.0));
    return mix(pow((max(m, float3(0.04045)) + 0.055) / 1.055, float3(2.4)), m / 12.92, step(m, float3(0.04045)));
}
half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a <= 0.0001) return c;
    float3 rgb = encode(toLinearSrgb(float3(c.rgb / c.a)));
    float y = dot(rgb, float3(0.2126, 0.7152, 0.0722));
    rgb = (y * (white - black) + black) + (rgb - y) * saturation;
    rgb = fromLinearSrgb(decode(clamp(rgb, 0.0, 1.0)));
    return half4(half3(rgb) * c.a, c.a);
}
"""

/** The rim light `depth` in from an edge facing `normal`, for a light at `angle`. Shared by every rim. */
internal const val RimFunctions = """
float strip(float depth, float h, float curve, float aa) {
    float u = clamp(depth / max(h, 0.000001), 0.0, 1.0);
    float profile = mix(u < 1.0 ? 1.0 : 0.0, 1.0 - u, curve);
    return profile * clamp(depth / aa + 0.5, 0.0, 1.0) * clamp((h - depth) / aa + 0.5, 0.0, 1.0);
}
float facing(float alignment, float threshold) {
    return clamp((alignment - threshold) / max(1.0 - threshold, 0.000001), 0.0, 1.0);
}
float bias(float coverage, float b) { return coverage / max(1.0 + b * (1.0 - coverage), 0.000001); }
// Light comes from the side, as on the reference dock glass: a hairline at the left and right ends of a pill, none
// along its top and bottom, and no glow reaching inward, which read as a band of light across every pill.
const float RIM_ANGLE = 1.5707963;
const float GLOW = 0.0;
float rimLight(float depth, float2 normal, float height, float angle, float curvature) {
    float aa = max(abs(normal.x) + abs(normal.y), 0.0001);
    float alignment = dot(normal, float2(sin(angle), -cos(angle)));
    float direct = strip(depth, height, curvature, aa);
    float diffuse = strip(depth, height * 8.0, 1.0, aa);
    float spread = cos(1.3962634015954636);
    float softSpread = cos(1.3962634015954636 * 0.65);
    float light = direct * facing(alignment, spread) + direct * facing(-alignment, spread)
        + GLOW * bias(diffuse * facing(alignment, softSpread), 11.333333333333334)
        + GLOW * bias(diffuse * facing(-alignment, softSpread), 11.333333333333334);
    return light;
}
"""

/**
 * The light caught along the edge: a sharp line where the edge faces the light (top) or away from it (bottom), and a
 * softer glow reaching further in. White, drawn at the rim's strength.
 */
private const val RimShader = FieldFunctions + """
uniform float height;
uniform float angle;
uniform float curvature;
""" + RimFunctions + """
half4 main(float2 p) {
    float3 field = glassField(p, 0.0);
    float depth = -field.x;
    if (depth < -5.0) return half4(0.0);
    return half4(half(rimLight(depth, normalize(field.yz), height, angle, curvature)));
}
"""
