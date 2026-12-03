package com.example.designsystem.component

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * One image melting into the next. A soft cloud of noise lies over the image: each patch of it turns to the new image
 * at its own moment, the low patches first, so the change runs across the picture in drifting shapes rather than
 * fading all at once. The picture inside is stirred a little along the cloud while it happens, most at the middle and
 * still at both ends, with a faint split of colour. The image's own outline, its rounded corners, never moves, and
 * nothing is drawn outside it.
 *
 * Draw the leaving image with [Modifier.melt] and `incoming = false`, and the coming one over it with `incoming =
 * true`, both reading the same progress from 0 to 1. At 1 the coming image covers everything and the leaving one can
 * go; at rest neither pays anything.
 */
class Melt internal constructor(internal val shader: RuntimeShader)

/** A [Melt] for one image to use as long as it is shown. */
@Composable
fun rememberMelt(): Melt = remember { Melt(RuntimeShader(MELT_SHADER)) }

/** Draws this image as one side of [melt] at [progress], read while drawing so the melt never recomposes. */
fun Modifier.melt(melt: Melt, progress: () -> Float, incoming: Boolean): Modifier = graphicsLayer {
    val at = progress().coerceIn(0f, 1f)
    val resting = if (incoming) at >= 1f else at <= 0f
    if (resting || size.width <= 0f || size.height <= 0f) {
        renderEffect = null
        return@graphicsLayer
    }
    melt.shader.setFloatUniform("size", size.width, size.height)
    melt.shader.setFloatUniform("progress", at)
    melt.shader.setFloatUniform("incoming", if (incoming) 1f else 0f)
    melt.shader.setFloatUniform("strength", MELT_PUSH)
    melt.shader.setFloatUniform("split", MELT_SPLIT)
    // An effect holds the uniforms it was made with, so each frame of the melt makes its own.
    renderEffect = RenderEffect.createRuntimeShaderEffect(melt.shader, "content").asComposeRenderEffect()
}

/** How far the cloud pushes the images, as a share of the image, at its strongest. */
private const val MELT_PUSH = 0.035f

/** The colour split at the middle of the melt, as a share of the image's width. */
private const val MELT_SPLIT = 0.002f

private const val MELT_SHADER = """
uniform shader content;
uniform float2 size;
uniform float progress;
uniform float incoming;
uniform float strength;
uniform float split;

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float softNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(hash(i), hash(i + float2(1.0, 0.0)), f.x);
    float b = mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x);
    return mix(a, b, f.y);
}

// Four layers of noise, each finer and fainter, scaled back to about 0 to 1.
float cloud(float2 p) {
    float sum = 0.0;
    float weight = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += weight * softNoise(p);
        p = p * 2.03 + 17.0;
        weight *= 0.5;
    }
    return sum / 0.9375;
}

half4 pick(float2 at) {
    return content.eval(clamp(at, float2(0.5), size - float2(0.5)));
}

half4 main(float2 at) {
    // The effect is asked for every pixel its parent shows, not only the image's own: nothing is drawn beyond it.
    if (at.x < 0.0 || at.y < 0.0 || at.x > size.x || at.y > size.y) return half4(0.0);
    // The image keeps its own outline, rounded corners and all; only the picture inside it moves.
    half shape = content.eval(at).a;
    if (shape <= 0.0) return half4(0.0);
    float2 uv = at / size;
    float drift = progress * 0.25;
    // Noise gathers around the middle; spread it over 0 to 1 so the patches turn one after another.
    float level = smoothstep(0.3, 0.7, cloud(uv * 2.4 + drift));
    float2 push = float2(cloud(uv * 3.1 - drift + 5.0), cloud(uv * 3.1 + drift + 11.0)) - 0.5;
    // Strongest where a patch is turning, still at both ends.
    float stir = sin(progress * 3.14159265);
    float2 moved = at + push * strength * size * stir;
    float shift = split * stir * size.x;
    half4 middle = pick(moved);
    half3 rgb = half3(pick(moved + float2(shift, 0.0)).r, middle.g, pick(moved - float2(shift, 0.0)).b);
    // Unpremultiply by what was picked and lay it on the image's own outline, so no seam or corner shows through.
    half3 color = middle.a > 0.0 ? rgb / middle.a : half3(0.0);
    half4 shaped = half4(color * shape, shape);
    if (incoming < 0.5) return shaped;
    // The edge runs from below the lowest patch to above the highest, so 0 shows none and 1 shows all of it.
    float edge = mix(-0.08, 1.08, progress);
    return shaped * smoothstep(level - 0.08, level + 0.08, edge);
}
"""
