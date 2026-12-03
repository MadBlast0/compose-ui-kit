package com.example.designsystem.material

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.max

/**
 * The control a panel opens from, recorded so a [MorphMotion] can carry its drawing into the panel and back. Put
 * [menuSource] on the control and pass this to the panel, such as a dropdown menu.
 *
 * While the panel is open the control is drawn by the panel instead, shrinking and fading into it, so it is never
 * seen twice.
 */
@Stable
class MenuSource internal constructor(internal val layer: GraphicsLayer) {
    /** Where the control is on the screen. */
    internal var bounds by mutableStateOf(Rect.Zero)

    /** The control's own material, when it is glass: the panel then grows out of it as one piece of glass. */
    internal var material by mutableStateOf(Material.None)

    /** True while a panel is drawing the control. */
    internal var hidden by mutableStateOf(false)
}

@Composable
fun rememberMenuSource(): MenuSource {
    val layer = rememberGraphicsLayer()
    return remember(layer) { MenuSource(layer) }
}

/**
 * Records this control for [source]. For a control drawn in a [Material], put this after its `material` modifier and
 * pass that [material], so only its content is recorded and the panel grows out of its glass; for any other control,
 * put it first, so all of it is recorded.
 */
fun Modifier.menuSource(source: MenuSource, material: Material = Material.None): Modifier = this
    .onGloballyPositioned {
        source.bounds = it.boundsOnScreen()
        source.material = material
    }
    .drawWithContent {
        source.layer.record { this@drawWithContent.drawContent() }
        if (!source.hidden) drawLayer(source.layer)
    }

/** These coordinates' bounds on the screen, scale transforms included. */
internal fun LayoutCoordinates.boundsOnScreen(): Rect {
    val topLeft = localToScreen(Offset.Zero)
    val bottomRight = localToScreen(Offset(size.width.toFloat(), size.height.toFloat()))
    return Rect(topLeft, bottomRight)
}

/** What a [MorphSurface] draws besides its motion: the panel's look, and the control's. */
internal class MorphLook(
    /** What the glass samples, or null to draw [fill] solid. */
    val backdrop: Backdrop?,
    /** The panel's material and its colour over it, already through [fill]. */
    val material: Material,
    val fill: Color,
    /** The control's material, when it is glass, and its colour. */
    val sourceMaterial: Material,
    val sourceFill: Color,
    /** The shadow's colour at full strength. */
    val shadow: Color,
    val shadowRadius: Float,
    val shadowOffset: Float,
)

/**
 * Draws one frame of [motion]: glass inside the joined outline, the control's drawing shrinking out of it, and
 * [content] growing into it. [content] is laid out at the panel's full size, [contentSize], at this surface's top left;
 * the surface moves it into place. Fills the window it is in, and [screenOrigin] is where that window's top left is on
 * the screen.
 */
@Composable
internal fun MorphSurface(
    motion: MorphMotion,
    screenOrigin: () -> Offset,
    look: MorphLook,
    source: MenuSource?,
    contentSize: () -> IntSize,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shaders = remember { MorphShaders() }
    val glassLayer = rememberGraphicsLayer()
    val shadowLayer = rememberGraphicsLayer()
    val sourceLayer = rememberGraphicsLayer()
    val sourceGlass = source != null && !look.sourceMaterial.isNone

    fun DrawScope.drawSource(frame: MorphFrame) {
        val control = source ?: return
        if (frame.sourceOpacity <= 0f) return
        val lobe = frame.sourceLobe?.translate(-screenOrigin()) ?: return
        val crop = control.bounds
        if (crop.width <= 0f || crop.height <= 0f) return
        sourceLayer.record(IntSize(ceil(crop.width).toInt(), ceil(crop.height).toInt())) {
            drawLayer(control.layer)
        }
        sourceLayer.alpha = frame.sourceOpacity
        sourceLayer.renderEffect = blurEffect(frame.sourceBlur, Shader.TileMode.CLAMP)?.asComposeRenderEffect()
        translate(lobe.center.x, lobe.center.y) {
            scale(
                lobe.width / crop.width * frame.sourceZoom,
                lobe.height / crop.height * frame.sourceZoom,
                pivot = Offset.Zero,
            ) {
                translate(-crop.width / 2f, -crop.height / 2f) { drawLayer(sourceLayer) }
            }
        }
    }

    Box(
        modifier
            .drawBehind {
                val frame = motion.frame
                val origin = screenOrigin()
                val geometry = MorphGeometry.of(frame, origin, sourceGlass) ?: return@drawBehind
                // Through the hand-off, a glass control's own lens fades into the panel's.
                val handOff = if (sourceGlass) (frame.contentProgress / HAND_OFF).coerceIn(0f, 1f) else 1f
                val progress = frame.contentProgress
                // A plain control has no glass of its own, so the panel's fades in whole.
                val opacity = if (sourceGlass) 1f else progress
                drawShadow(shaders, shadowLayer, geometry, look, progress)
                drawGlass(shaders, glassLayer, geometry, look, frame, origin, handOff, sourceGlass, opacity)
            }
            .graphicsLayer {
                val frame = motion.frame
                val geometry = MorphGeometry.of(frame, screenOrigin(), sourceGlass)
                val handOff = if (sourceGlass) (frame.contentProgress / HAND_OFF).coerceIn(0f, 1f) else 1f
                val lensHeight = frame.lensHeight * handOff
                val portalBlur = frame.portalBlur * handOff
                // Everything inside the outline is warped by the edge and blurred while in flight, and cut to the
                // outline. At rest the outline is the panel's own, so a plain clip does.
                renderEffect = if (geometry == null || motion.isExpandedSettled) {
                    null
                } else {
                    shaders.portal(geometry, lensHeight, frame.lensAmount * handOff, portalBlur, size)
                        .asComposeRenderEffect()
                }
            }
            .drawWithContent {
                if (sourceGlass) drawSource(motion.frame)
                drawContent()
            },
    ) {
        Box(
            Modifier.graphicsLayer {
                val frame = motion.frame
                val bounds = frame.bounds.translate(-screenOrigin())
                val natural = contentSize()
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = bounds.width / natural.width.coerceAtLeast(1) * frame.contentZoom
                scaleY = bounds.height / natural.height.coerceAtLeast(1) * frame.contentZoom
                translationX = bounds.left + bounds.width * 0.5f * (1f - frame.contentZoom)
                translationY = bounds.top + bounds.height * 0.5f * (1f - frame.contentZoom)
                alpha = frame.contentProgress
                renderEffect = blurEffect(frame.contentBlur, Shader.TileMode.CLAMP)?.asComposeRenderEffect()
                clip = frame.contentBlur > MIN_BLUR
            },
        ) { content() }
    }
    if (!sourceGlass && source != null) {
        // A plain control's drawing leaves outside the glass, as it is, rather than cut to the outline.
        Box(modifier.drawBehind { drawSource(motion.frame) })
    }
}

/** The outline of one frame in the surface's own pixels: the growing shape, and the control's when it is glass. */
internal class MorphGeometry(
    val incoming: Rect,
    val radii: Offset,
    val outgoing: Rect?,
    val outgoingRadii: Offset,
    val smoothing: Float,
) {
    /** Everything the outline can cover, its smoothed join included. */
    val bounds: Rect = run {
        val base = outgoing?.let {
            Rect(
                minOf(incoming.left, it.left), minOf(incoming.top, it.top),
                maxOf(incoming.right, it.right), maxOf(incoming.bottom, it.bottom),
            )
        } ?: incoming
        val aspect = max(cornerAspect(radii), if (outgoing == null) 1f else cornerAspect(outgoingRadii))
        base.inflate(if (outgoing == null) EDGE_SLACK else smoothing * SMOOTHING_REACH * aspect + EDGE_SLACK)
    }

    companion object {
        fun of(frame: MorphFrame, origin: Offset, sourceGlass: Boolean): MorphGeometry? {
            val incoming = frame.bounds.translate(-origin)
            if (incoming.isEmpty) return null
            // Only a glass control is a second piece of glass; a plain one leaves as its own drawing.
            val outgoing = frame.sourceLobe?.takeIf { sourceGlass }?.translate(-origin)
            return MorphGeometry(
                incoming,
                Offset(frame.radiusX, frame.radiusY),
                outgoing,
                Offset(frame.sourceRadiusX, frame.sourceRadiusY),
                if (outgoing == null) 0f else frame.smoothing,
            )
        }

        private fun cornerAspect(radii: Offset): Float {
            val small = minOf(radii.x, radii.y).coerceAtLeast(MIN_RADIUS)
            return maxOf(radii.x, radii.y).coerceAtLeast(MIN_RADIUS) / small
        }
    }
}

/** The shaders for one surface, set per frame. */
internal class MorphShaders {
    private val glass = RuntimeShader(MorphGlassShader)
    private val fill = RuntimeShader(MorphFillShader)
    private val warp = RuntimeShader(MorphPortalShader)
    private val lift = RuntimeShader(VibrancyShader)

    /** Lifts colour by [saturation] so what shows through stays rich under frost. */
    fun vibrancy(saturation: Float, black: Float = 0f, white: Float = 1f): RenderEffect {
        lift.setFloatUniform("saturation", saturation)
        lift.setFloatUniform("black", black)
        lift.setFloatUniform("white", white)
        return RenderEffect.createRuntimeShaderEffect(lift, "content")
    }

    fun outline(shader: RuntimeShader, geometry: MorphGeometry) {
        shader.setFloatUniform("center", geometry.incoming.center.x, geometry.incoming.center.y)
        shader.setFloatUniform("halfSize", geometry.incoming.width / 2f, geometry.incoming.height / 2f)
        shader.setFloatUniform("cornerRadii", geometry.radii.x, geometry.radii.y)
        val second = geometry.outgoing ?: geometry.incoming
        shader.setFloatUniform("secondaryEnabled", if (geometry.outgoing != null) 1f else 0f)
        shader.setFloatUniform("secondaryCenter", second.center.x, second.center.y)
        shader.setFloatUniform("secondaryHalfSize", second.width / 2f, second.height / 2f)
        shader.setFloatUniform("secondaryRadii", geometry.outgoingRadii.x, geometry.outgoingRadii.y)
        shader.setFloatUniform("smoothing", geometry.smoothing)
    }

    /** The outline filled with [color], with [rim] strength of rim light along its edge. */
    fun fill(geometry: MorphGeometry, color: Color, rim: Float, rimWidth: Float): ShaderBrush {
        outline(fill, geometry)
        val premultiplied = color.copy(alpha = 1f)
        fill.setFloatUniform(
            "fill",
            premultiplied.red * color.alpha, premultiplied.green * color.alpha, premultiplied.blue * color.alpha,
            color.alpha,
        )
        fill.setFloatUniform("rimStrength", rim)
        fill.setFloatUniform("rimWidth", rimWidth)
        fill.setFloatUniform("curvature", RIM_CURVATURE)
        return ShaderBrush(fill)
    }

    /** What is behind, bent at the outline's edge and cut to it. Coordinates start at [origin] in the surface. */
    fun glass(
        geometry: MorphGeometry,
        origin: Offset,
        height: Float,
        amount: Float,
        dispersion: Float,
        edgeWidth: Float,
    ): RenderEffect {
        outline(glass, geometry)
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

    /** Warps everything inside the outline by its edge, blurs it by [blur], and cuts it to the outline. */
    fun portal(
        geometry: MorphGeometry,
        height: Float,
        amount: Float,
        blur: Float,
        size: Size,
    ): RenderEffect {
        outline(warp, geometry)
        warp.setFloatUniform("contentOrigin", 0f, 0f)
        val drawn = geometry.bounds.inflate(1f).intersect(Rect(Offset.Zero, size))
        warp.setFloatUniform("drawingBounds", drawn.left, drawn.top, drawn.right, drawn.bottom)
        warp.setFloatUniform("height", height)
        warp.setFloatUniform("amount", amount)
        val bend = RenderEffect.createRuntimeShaderEffect(warp, "content")
        val soften = blurEffect(blur, Shader.TileMode.DECAL) ?: return bend
        return RenderEffect.createChainEffect(bend, soften)
    }
}

/** The panel's shadow: its outline, blurred and moved down, never showing through the glass. */
private fun DrawScope.drawShadow(
    shaders: MorphShaders,
    layer: GraphicsLayer,
    geometry: MorphGeometry,
    look: MorphLook,
    strength: Float,
) {
    if (strength <= 0f || look.shadowRadius <= 0f) return
    val reach = look.shadowRadius * SHADOW_REACH + look.shadowOffset
    val area = geometry.bounds.inflate(reach)
    val brush = shaders.fill(geometry, look.shadow.copy(alpha = look.shadow.alpha * strength), 0f, 0f)
    val left = area.left.toInt()
    val top = area.top.toInt()
    val width = ceil(area.width).toInt() + 1
    val height = ceil(area.height).toInt() + 1
    layer.topLeft = IntOffset(left, top)
    layer.renderEffect = blurEffect(look.shadowRadius, Shader.TileMode.DECAL)?.asComposeRenderEffect()
    layer.record(IntSize(width, height)) {
        // Drawn where the outline is, one offset lower, so the shader sees the outline's own coordinates.
        translate(-left.toFloat(), look.shadowOffset - top) {
            drawRect(brush, Offset(left.toFloat(), top - look.shadowOffset), Size(width.toFloat(), height.toFloat()))
        }
    }
    drawLayer(layer)
    // The shadow belongs outside the outline only: inside it would darken the glass.
    fillOutline(shaders.fill(geometry, Color.Black, 0f, 0f), geometry, blendMode = BlendMode.DstOut)
}

/** The panel's glass, or its solid colour with no backdrop, with the rim light along the outline. */
private fun DrawScope.drawGlass(
    shaders: MorphShaders,
    layer: GraphicsLayer,
    geometry: MorphGeometry,
    look: MorphLook,
    frame: MorphFrame,
    origin: Offset,
    handOff: Float,
    sourceGlass: Boolean,
    opacity: Float,
) {
    val progress = frame.contentProgress
    val material = look.material
    val panelLook = material.lookFor(geometry.incoming.minDimension.toDp(), this)
    val color = if (sourceGlass) lerp(look.sourceFill, look.fill, progress) else look.fill
    val backdrop = look.backdrop
    if (backdrop != null && !material.isNone) {
        // A glass control's frost turns into the panel's as the panel comes in.
        val sourceFrost = if (sourceGlass) look.sourceMaterial.frostRadius.toPx() else panelLook.blur
        val blur = sourceFrost + (panelLook.blur - sourceFrost) * progress
        val height = max(panelLook.height, frame.lensHeight * handOff)
        val amount = max(panelLook.amount, -frame.lensAmount * handOff)
        val padding = ceil(max(blur * BLUR_REACH, amount * 2f)).toInt()
        val area = geometry.bounds.inflate(padding.toFloat())
        val capture = Rect(
            area.left.toInt().toFloat(), area.top.toInt().toFloat(),
            ceil(area.right), ceil(area.bottom),
        )
        layer.topLeft = IntOffset(capture.left.toInt(), capture.top.toInt())
        layer.alpha = opacity
        var effect: RenderEffect? = null
        if (panelLook.saturation != 1f || panelLook.black != 0f || panelLook.white != 1f) {
            effect = shaders.vibrancy(panelLook.saturation, panelLook.black, panelLook.white)
        }
        blurEffect(blur, Shader.TileMode.CLAMP)?.let { soft ->
            effect = effect?.let { RenderEffect.createChainEffect(soft, it) } ?: soft
        }
        val bend = shaders.glass(geometry, capture.topLeft, height, amount, panelLook.dispersion, panelLook.edgeWidth)
        layer.renderEffect = (effect?.let { RenderEffect.createChainEffect(bend, it) } ?: bend).asComposeRenderEffect()
        layer.record(IntSize(capture.width.toInt(), capture.height.toInt())) {
            translate(backdrop.origin.x - origin.x - capture.left, backdrop.origin.y - origin.y - capture.top) {
                drawLayer(backdrop.layer)
            }
        }
        drawLayer(layer)
        fillOutline(shaders.fill(geometry, color, panelLook.rim * RIM_ALPHA, panelLook.edgeWidth), geometry, opacity)
    } else {
        fillOutline(shaders.fill(geometry, color.copy(alpha = 1f), 0f, 0f), geometry, opacity)
    }
}

/** Fills only where [geometry] can reach, so the shader runs over the outline and not the whole window. */
private fun DrawScope.fillOutline(
    brush: ShaderBrush,
    geometry: MorphGeometry,
    alpha: Float = 1f,
    blendMode: BlendMode = DrawScope.DefaultBlendMode,
) {
    drawRect(brush, geometry.bounds.topLeft, geometry.bounds.size, alpha, blendMode = blendMode)
}

/** A Gaussian blur of [radius] pixels, or none when it is too small to see. */
private fun blurEffect(radius: Float, edge: Shader.TileMode): RenderEffect? =
    if (radius > MIN_BLUR) RenderEffect.createBlurEffect(radius, radius, edge) else null

/** How far through its coming in the panel takes over a glass control's lens. */
private const val HAND_OFF = 0.1f

/** Below this many pixels a blur is not drawn. */
private const val MIN_BLUR = 0.01f

/** How far the smoothed join can swell past the two shapes, per unit of smoothing. */
private const val SMOOTHING_REACH = 0.25f
private const val EDGE_SLACK = 0.001f
private const val MIN_RADIUS = 0.01f

/** How many blur radii the recording reaches past the outline, and the shadow past the panel. */
private const val BLUR_REACH = 3f
private const val SHADOW_REACH = 3f

private const val OUTER_HEIGHT = 0.35f
private const val OUTER_AMOUNT = 0.3f
private const val OUTER_OPACITY = 0.6f
private const val RIM_ALPHA = 0.4f
private const val RIM_CURVATURE = 0.75f

/**
 * The joined outline. Each shape is a rounded rectangle whose corners may be wider than tall; where the two meet,
 * their distances blend into one smooth outline, widened only where their edges face each other, so edges side by
 * side stay put.
 */
private const val MorphFieldFunctions = """
uniform float2 center;
uniform float2 halfSize;
uniform float2 cornerRadii;
uniform float secondaryEnabled;
uniform float2 secondaryCenter;
uniform float2 secondaryHalfSize;
uniform float2 secondaryRadii;
uniform float smoothing;
""" + RoundedFieldFunctions + """
float3 lobeField(float2 p, float2 c, float2 hs, float2 r) {
    float2 radii = max(r, float2(0.01));
    float radius = min(radii.x, radii.y);
    float2 axis = radius / radii;
    float3 f = roundedField((p - c) * axis, hs * axis, radius, 0.5);
    return float3(f.x, safeNormal(f.yz * axis));
}
float3 morphField(float2 p) {
    float3 a = lobeField(p, center, halfSize, cornerRadii);
    if (secondaryEnabled < 0.5) return a;
    float3 b = lobeField(p, secondaryCenter, secondaryHalfSize, secondaryRadii);
    float k = smoothing * clamp(0.5 - 0.5 * dot(a.yz, b.yz), 0.0, 1.0);
    if (k <= 0.000001) return a.x < b.x ? a : b;
    float h = clamp(0.5 + 0.5 * (a.x - b.x) / k, 0.0, 1.0);
    return float3(mix(a.x, b.x, h) - k * h * (1.0 - h), mix(a.yz, b.yz, h));
}
float coverageOf(float3 field) {
    float aa = max(abs(field.y) + abs(field.z), 0.0001);
    return -field.x < -5.0 ? 0.0 : clamp(-field.x / aa + 0.5, 0.0, 1.0);
}
"""

/** What is behind, bent at the joined outline's edge, split into colours there, and cut to the outline. */
private const val MorphGlassShader = MorphFieldFunctions + """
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
    float3 field = morphField(coordinate + captureOrigin);
    float coverage = coverageOf(field);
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

/** The joined outline filled with one colour, with rim light along its edge. */
private const val MorphFillShader = MorphFieldFunctions + """
uniform half4 fill;
uniform float rimStrength;
uniform float rimWidth;
uniform float curvature;
""" + RimFunctions + """
half4 main(float2 p) {
    float3 field = morphField(p);
    float coverage = coverageOf(field);
    if (coverage <= 0.0) return half4(0.0);
    float light = rimStrength > 0.0 ? rimLight(-field.x, safeNormal(field.yz), rimWidth, RIM_ANGLE, curvature) : 0.0;
    half4 color = fill + half4(half(light * rimStrength));
    return min(color, half4(1.0)) * half(coverage);
}
"""

/** Warps what is inside the outline by its edge, and cuts it to the outline. */
private const val MorphPortalShader = MorphFieldFunctions + """
uniform shader content;
uniform float2 contentOrigin;
uniform float4 drawingBounds;
uniform float height;
uniform float amount;
half4 main(float2 coord) {
    float2 point = coord + contentOrigin;
    if (point.x < drawingBounds.x || point.y < drawingBounds.y ||
        point.x > drawingBounds.z || point.y > drawingBounds.w) return half4(0.0);
    float3 field = morphField(point);
    float inside = -field.x;
    float aa = max(abs(field.y) + abs(field.z), 0.0001);
    float coverage = inside < -5.0 ? 0.0 : clamp(inside / aa + 0.5, 0.0, 1.0);
    if (coverage < 0.0039215686) return half4(0.0);
    float t = clamp(inside / max(height, 0.0001), 0.0, 1.0);
    float profile = sqrt(max(1.0 - (1.0 - t) * (1.0 - t), 0.0));
    float innerAA = clamp((height - inside) / aa + 0.5, 0.0, 1.0);
    return content.eval(coord + amount * field.yz * (1.0 - profile) * innerAA) * half(coverage);
}
"""
