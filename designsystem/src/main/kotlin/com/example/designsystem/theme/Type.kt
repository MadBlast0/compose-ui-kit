package com.example.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.designsystem.R

// Typography tokens. Every style the components use is built from these, so changing one here changes it everywhere.
// To use another font, pass it to defaultTypography and give the result to AppTheme, or change AppFont below.

private const val TEXT_OPTICAL_SIZE = 14f
private const val MAX_OPTICAL_SIZE = 32f
private const val BODY_SIZE = 14f

/** The weights the components use, by role. Map them to other weights to make all text lighter or heavier. */
object TextWeight {
    val Regular = FontWeight.Normal
    val Medium = FontWeight.Medium
    val Semibold = FontWeight.SemiBold
    val Bold = FontWeight.Bold
}

/** Letter spacing: tighter for large headings, wider for small capitals. */
object Tracking {
    val Tighter = (-0.035).em
    val Tight = (-0.025).em
    val Snug = (-0.02).em
    val Normal = 0.em
    val Wide = 0.03.em
    val Wider = 0.04.em
}

/** Line heights, as multiples of the text size. */
object LineHeight {
    val Body = 1.45.em
    val Heading = 1.15.em
}

/**
 * The text size scale, in sp so it follows the user's font size setting. Components that set a size directly take it
 * from here; whole styles come from `MaterialTheme.typography`.
 */
object TextSize {
    val XXS = 10.sp
    val XS = 11.sp
    val SM = 12.sp
    val MD = 13.sp
    val Body = BODY_SIZE.sp
    val LG = 15.sp
    val XL = 16.sp
    val XXL = 17.sp
    val Heading = 21.sp
}

// Inter is one variable font file with every weight and optical size.
private fun inter(weight: FontWeight, opticalSize: Float) = Font(
    resId = R.font.inter,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
    ),
)

/** The bundled font: Inter, at the weights in [TextWeight]. */
val AppFont: FontFamily = FontFamily(
    inter(TextWeight.Regular, TEXT_OPTICAL_SIZE),
    inter(TextWeight.Medium, TEXT_OPTICAL_SIZE),
    inter(TextWeight.Semibold, TEXT_OPTICAL_SIZE),
    inter(TextWeight.Bold, TEXT_OPTICAL_SIZE),
)

private val MaterialDefaults = Typography()

/**
 * Every text style, in [fontFamily]. The defaults are [DefaultTypography]; pass another family to set every style
 * in it, or `copy` the result to change single styles.
 */
fun defaultTypography(fontFamily: FontFamily = AppFont): Typography {
    // Inter's large sizes draw with its display optical size; any other family is used as it is.
    fun headingFamily(size: Float) =
        if (fontFamily === AppFont) FontFamily(inter(TextWeight.Bold, size.coerceAtMost(MAX_OPTICAL_SIZE))) else fontFamily

    fun heading(em: Float, tracking: androidx.compose.ui.unit.TextUnit): TextStyle {
        val size = BODY_SIZE * em
        return TextStyle(
            fontFamily = headingFamily(size),
            fontWeight = TextWeight.Bold,
            fontSize = size.sp,
            lineHeight = LineHeight.Heading,
            letterSpacing = tracking,
        )
    }

    val body = TextStyle(
        fontFamily = fontFamily,
        fontWeight = TextWeight.Regular,
        fontSize = TextSize.Body,
        lineHeight = LineHeight.Body,
    )

    fun TextStyle.inFamily() = copy(fontFamily = fontFamily)

    return Typography(
        displayLarge = MaterialDefaults.displayLarge.inFamily(),
        displayMedium = MaterialDefaults.displayMedium.inFamily(),
        displaySmall = MaterialDefaults.displaySmall.inFamily(),
        headlineLarge = heading(em = 2.45f, tracking = Tracking.Tighter),
        headlineMedium = MaterialDefaults.headlineMedium.inFamily(),
        headlineSmall = heading(em = 1.6f, tracking = Tracking.Tight),
        titleLarge = heading(em = 1.45f, tracking = Tracking.Tight),
        titleMedium = MaterialDefaults.titleMedium.inFamily(),
        titleSmall = MaterialDefaults.titleSmall.inFamily(),
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = MaterialDefaults.bodySmall.inFamily(),
        labelLarge = body.copy(fontWeight = TextWeight.Medium),
        labelMedium = MaterialDefaults.labelMedium.inFamily(),
        labelSmall = body.copy(
            fontWeight = TextWeight.Semibold,
            fontSize = (BODY_SIZE * 0.75f).sp,
            letterSpacing = Tracking.Wider,
        ),
    )
}

/** The default text styles, in [AppFont]. */
val DefaultTypography: Typography = defaultTypography()

/** For time codes, so digits keep the same width as they change. */
fun TextStyle.tabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")
