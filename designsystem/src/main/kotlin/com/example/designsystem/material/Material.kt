package com.example.designsystem.material

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes

/**
 * How a surface treats what is behind it. Any component can be drawn in any material; its own colour, drawn over the
 * material, stays the component's choice (see [fill]).
 *
 * Three controls, each 0 to 1:
 * - [frost]: how much what is behind is blurred. 0 shows it sharp, 1 is a deep frost.
 * - [refraction]: how strongly the edges bend what is behind, like thick curved glass. 0 is flat. It also sets the
 *   light caught along the rim, since only curved glass catches it.
 * - [dispersion]: how much the bent light splits into colours at the edges. It needs some [refraction] to show.
 *
 * With frost and refraction both at 0 there is no material: the component is drawn in its own colour alone.
 */
@Immutable
data class Material(
    val frost: Float = 0f,
    val refraction: Float = 0f,
    val dispersion: Float = 0f,
) {
    /** True when nothing is drawn behind the component's own colour. */
    val isNone: Boolean get() = frost <= 0f && refraction <= 0f

    companion object {
        /** No material: the component's own colour, solid. */
        val None = Material()

        /** Frosted, with flat edges: a soft blur and nothing more. */
        val Frosted = Material(frost = 0.8f)

        /** Nearly clear glass with strongly bent edges, for small floating controls and navigation bars. */
        val ClearGlass = Material(frost = 0.15f, refraction = 0.5f)

        /** Glass with a light frost, so content over it stays easy to read. */
        val Glass = Material(frost = 0.4f, refraction = 0.5f)

        /** Thick, well frosted glass, for sheets and menus holding text. */
        val FrostedGlass = Material(frost = 0.7f, refraction = 0.4f)

        /** Clear glass that splits light into colours at its edges. */
        val PrismGlass = Material(frost = 0.15f, refraction = 0.6f, dispersion = 0.6f)

        /**
         * A lifted thumb or indicator: no frost, so what it magnifies stays sharp. [lens] fades it in as the lens
         * lifts.
         */
        val Lens = Material(refraction = 0.3f, dispersion = 0.3f)

        /** The named looks, in order from none to most glass-like, for a picker. */
        val Presets: List<Pair<String, Material>> = listOf(
            "None" to None,
            "Frosted" to Frosted,
            "Frosted glass" to FrostedGlass,
            "Glass" to Glass,
            "Clear glass" to ClearGlass,
            "Prism glass" to PrismGlass,
        )
    }
}

/** The material floating controls, bars, fields and menus use, unless they are given one. */
val LocalMaterial = staticCompositionLocalOf { Material.ClearGlass }

/**
 * True where search fields float over a recorded page and take [LocalMaterial], such as in a page's floating header.
 * Elsewhere, such as inside a sheet, they keep their soft fill.
 */
val LocalMaterialFields = staticCompositionLocalOf { false }

/**
 * The material sheets, drawers, dialogs, menus and popovers use, unless they are given one. Thicker, since they hold
 * text.
 */
val LocalSheetMaterial = staticCompositionLocalOf { Material.FrostedGlass }

/**
 * [color] for a surface in this material: solid with no material, otherwise at [alpha] of its opacity, so the material
 * shows through while words over it stay readable.
 */
fun Material.fill(color: Color, alpha: Float = GLASS_WASH): Color =
    if (isNone) color else color.copy(alpha = color.alpha * alpha)

/**
 * This material where [backdrop] can be sampled, otherwise [Material.None]. With nothing recorded behind it, glass
 * would be only its faint wash, so a component falls back to its solid look, colours and all.
 */
@Composable
@ReadOnlyComposable
fun Material.over(backdrop: Backdrop? = LocalBackdrop.current): Material = if (backdrop == null) Material.None else this

/** How far [frost] blurs, in dp. Squared, so the low end, where glass lives, has the finest steps. */
val Material.frostRadius: Dp get() = MaxFrost * (frost.coerceIn(0f, 1f) * frost.coerceIn(0f, 1f))

/** The material's numbers in pixels for a surface whose shorter side is [extent]. */
internal fun Material.lookFor(extent: Dp, density: Density, dark: Boolean = false): OpticalLook = with(density) {
    val bend = refraction.coerceIn(0f, 1f)
    val haze = frost.coerceIn(0f, 1f)
    val lit = (haze + bend).coerceAtMost(1f)
    val face = faceFor(dark)
    OpticalLook(
        blur = frostRadius.toPx(),
        // The bend reaches a fixed distance in from the edge on large surfaces and less on small ones.
        height = if (bend > 0f) min(extent * LENS_REACH, MaxLensReach).toPx() else 0f,
        amount = (min(extent, MaxLensPull) * bend).toPx(),
        dispersion = dispersion.coerceIn(0f, 1f) * MAX_DISPERSION,
        saturation = if (bend > 0f) face.saturation else 1f + (MAX_SATURATION - 1f) * (lit * 2f).coerceAtMost(1f),
        black = face.black,
        white = face.white,
        rim = (bend * 2f).coerceAtMost(1f),
        // A hairline, about half a dp, as on the reference dock glass.
        edgeWidth = EdgeHairline.toPx(),
    )
}

/**
 * Glass's colour response (its "face"), applied in gamma-encoded sRGB: luminance is remapped from 0..1 to
 * [black]..[white], and colour around it is scaled by [saturation]. Clear glass lifts the darks a little and the whites
 * past full, so it reads as bright, clean glass; frosted glass is milkier. Frost alone, with no bend, is plain blur and
 * gets no face.
 */
internal data class GlassFace(val saturation: Float, val black: Float, val white: Float)

/** This material's face: none without a bend, clear glass's at no frost, toward frosted glass's as frost rises. */
internal fun Material.faceFor(dark: Boolean): GlassFace {
    val bend = refraction.coerceIn(0f, 1f)
    if (bend <= 0f) return GlassFace(1f, 0f, 1f)
    val glass = (bend * GLASS_FACE_RAMP).coerceAtMost(1f)
    val regular = if (dark) DarkFace else LightFace
    val haze = frost.coerceIn(0f, 1f)
    fun pick(clear: Float, frosted: Float, neutral: Float) = lerp(neutral, lerp(clear, frosted, haze), glass)
    return GlassFace(
        saturation = pick(ClearFace.saturation, regular.saturation, 1f),
        black = pick(ClearFace.black, regular.black, 0f),
        white = pick(ClearFace.white, regular.white, 1f),
    )
}

private val ClearFace = GlassFace(saturation = 1.06f, black = 0.125f, white = 1.08f)
private val LightFace = GlassFace(saturation = 1.2f, black = 0.4f, white = 1.03f)
private val DarkFace = GlassFace(saturation = 1.3f, black = 0.125f, white = 1.125f)

/** How quickly the glass face comes in as a material starts to bend: in full by a quarter of the way. */
private const val GLASS_FACE_RAMP = 4f

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t.coerceIn(0f, 1f)

private val MaxFrost = 32.dp
private const val LENS_REACH = 0.3f
private val MaxLensReach = 20.dp
private val MaxLensPull = 64.dp
private const val MAX_DISPERSION = 0.5f
private const val MAX_SATURATION = 1.2f

/**
 * This material as menus, popovers and other panels of words wear it: the same glass, frosted at least as much as
 * regular glass (about 5 dp), so the page behind never competes with the words. With no material it stays none.
 */
fun Material.forMenus(): Material = if (isNone) this else copy(frost = maxOf(frost, MENU_FROST))

private const val MENU_FROST = 0.4f
private val EdgeHairline = 0.53.dp

/** How much of a surface colour washes over glass: 18%, as on the reference dock glass. */
const val GLASS_WASH = 0.18f
