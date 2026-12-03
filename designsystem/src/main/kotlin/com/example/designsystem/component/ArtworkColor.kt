package com.example.designsystem.component

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val ANALYSIS_SIZE = 160
private const val PALETTE_COLORS = 32
private const val MIN_LIGHTNESS = 0.2f
private const val MAX_LIGHTNESS = 0.36f
private const val MAX_SATURATION = 0.85f
private const val NEUTRAL_LIGHTNESS = 0.18f
private const val HUE_SEXTANT = 60f
private const val FULL_TURN = 360f

/** The neutral tint used until an image has been read, or when there is none. */
val NeutralArtworkColor: Color = Color.hsl(0f, 0f, NEUTRAL_LIGHTNESS)

/**
 * Keeps a colour's hue but moves it into the range white text stays readable on.
 *
 * Images can be nearly white or nearly black, and either would make a surface tinted with it
 * unreadable or lifeless, so only how light and how intense it is gets limited.
 */
internal fun surfaceTint(color: Color): Color {
    val max = maxOf(color.red, color.green, color.blue)
    val min = minOf(color.red, color.green, color.blue)
    val delta = max - min
    val lightness = (max + min) / 2f
    val saturation = if (delta == 0f) 0f else delta / (1f - abs(2f * lightness - 1f))
    val hue = when {
        delta == 0f -> 0f
        max == color.red -> HUE_SEXTANT * (((color.green - color.blue) / delta + 6f) % 6f)
        max == color.green -> HUE_SEXTANT * ((color.blue - color.red) / delta + 2f)
        else -> HUE_SEXTANT * ((color.red - color.green) / delta + 4f)
    }
    return Color.hsl(
        hue.coerceIn(0f, FULL_TURN),
        saturation.coerceIn(0f, MAX_SATURATION),
        lightness.coerceIn(MIN_LIGHTNESS, MAX_LIGHTNESS),
    )
}

/**
 * The most striking colour on an image, even a small splash of it: a black and
 * white image with red lettering comes out red. An image with no real colour
 * falls back to its muted tones.
 */
private fun Palette.striking(): Int? = (vibrantSwatch ?: darkVibrantSwatch ?: lightVibrantSwatch)?.rgb
    ?: (mutedSwatch ?: darkMutedSwatch ?: dominantSwatch)?.rgb

private suspend fun readColor(context: Context, model: Any): Color? {
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(ANALYSIS_SIZE)
        // The palette reads pixels, which a hardware bitmap does not allow.
        .allowHardware(false)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return withContext(Dispatchers.Default) {
        Palette.from(result.image.toBitmap()).maximumColorCount(PALETTE_COLORS).generate().striking()
            ?.let { surfaceTint(Color(it)) }
    }
}

/** The colour of the image at [model]. It keeps the last colour while the next image is being read, so it never flashes. */
@Composable
fun rememberArtworkColor(model: Any?): State<Color> {
    val context = LocalContext.current
    val color = remember { mutableStateOf(NeutralArtworkColor) }
    LaunchedEffect(model) {
        color.value = if (model == null) {
            NeutralArtworkColor
        } else {
            runCatching { readColor(context, model) }.getOrNull() ?: NeutralArtworkColor
        }
    }
    return color
}

private const val EDGE_SIZE = 48
private const val EDGE_ROWS = 2
private const val EDGE_CACHE = 96

/** Bottom-edge colours already read, by picture, so tiles scrolling back into view do not read them again. */
private val EdgeColors = android.util.LruCache<Any, Color>(EDGE_CACHE)

/** The average colour of the last rows of pixels along the bottom of the picture at [model]. */
private suspend fun readBottomEdge(context: Context, model: Any): Color? {
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(EDGE_SIZE)
        .allowHardware(false)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return withContext(Dispatchers.Default) {
        val bitmap = result.image.toBitmap()
        val rows = minOf(EDGE_ROWS, bitmap.height)
        val pixels = IntArray(bitmap.width * rows)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, bitmap.height - rows, bitmap.width, rows)
        if (pixels.isEmpty()) return@withContext null
        var red = 0f
        var green = 0f
        var blue = 0f
        pixels.forEach { pixel ->
            val color = Color(pixel)
            red += color.red
            green += color.green
            blue += color.blue
        }
        Color(red / pixels.size, green / pixels.size, blue / pixels.size)
    }
}

/**
 * The colour along the very bottom of the picture at [model], so something laid right under it reads as the picture
 * carrying on. Null until it has been read, or when there is no picture.
 */
@Composable
fun rememberBottomEdgeColor(model: Any?): State<Color?> {
    val context = LocalContext.current
    val color = remember(model) { mutableStateOf(model?.let { EdgeColors[it] }) }
    LaunchedEffect(model) {
        if (model == null || color.value != null) return@LaunchedEffect
        runCatching { readBottomEdge(context, model) }.getOrNull()?.let {
            EdgeColors.put(model, it)
            color.value = it
        }
    }
    return color
}

private const val ROWS_SIZE = 64
private const val ROWS_CACHE = 24
private const val CHANNELS = 3

/**
 * A picture's colours from a small copy, which is all a blurred or stretched backdrop needs, to tell what lies behind
 * words laid over it. Each row can be read whole, averaged across the picture's width, for words that span it, or
 * across just part of it, for icons near one side.
 */
@Immutable
class PictureRows internal constructor(
    /** The small copy's size, whose shape is the picture's. */
    val width: Int,
    val height: Int,
    /** Every pixel's red, green and blue, row by row. */
    private val pixels: FloatArray,
) {
    /** Each row's colour averaged across the whole width. */
    private val rows = FloatArray(height * CHANNELS).also { rows ->
        for (row in 0 until height) {
            for (c in 0 until CHANNELS) {
                var sum = 0f
                for (column in 0 until width) sum += pixels[(row * width + column) * CHANNELS + c]
                rows[row * CHANNELS + c] = sum / width
            }
        }
    }

    /** The colour [fraction] of the way down the picture, across its whole width, blended between the rows either side. */
    fun at(fraction: Float): Color = blend(fraction) { row, c -> rows[row * CHANNELS + c] }

    /**
     * The colour [fraction] of the way down the picture, averaged only from [from] to [to] of the way across it, such
     * as the corner a button sits in.
     */
    fun at(fraction: Float, from: Float, to: Float): Color {
        val first = (minOf(from, to) * width).toInt().coerceIn(0, width - 1)
        val last = (maxOf(from, to) * width).toInt().coerceIn(first, width - 1)
        val count = last - first + 1
        return blend(fraction) { row, c ->
            var sum = 0f
            for (column in first..last) sum += pixels[(row * width + column) * CHANNELS + c]
            sum / count
        }
    }

    private fun blend(fraction: Float, channelAt: (row: Int, channel: Int) -> Float): Color {
        val y = (fraction * height - 0.5f).coerceIn(0f, (height - 1).toFloat())
        val top = y.toInt()
        val bottom = minOf(top + 1, height - 1)
        val mix = y - top
        fun channel(c: Int) = channelAt(top, c) * (1f - mix) + channelAt(bottom, c) * mix
        return Color(channel(0), channel(1), channel(2))
    }
}

/** Pictures already read row by row, so a page opened again knows its colours from the first frame. */
private val ReadRows = android.util.LruCache<Any, PictureRows>(ROWS_CACHE)

private suspend fun readRows(context: Context, model: Any): PictureRows? {
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(ROWS_SIZE)
        .allowHardware(false)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return withContext(Dispatchers.Default) {
        val bitmap = result.image.toBitmap()
        val width = bitmap.width
        val height = bitmap.height
        if (width == 0 || height == 0) return@withContext null
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val rgb = FloatArray(width * height * CHANNELS)
        pixels.forEachIndexed { i, pixel ->
            rgb[i * CHANNELS] = (pixel shr 16 and 0xFF) / 255f
            rgb[i * CHANNELS + 1] = (pixel shr 8 and 0xFF) / 255f
            rgb[i * CHANNELS + 2] = (pixel and 0xFF) / 255f
        }
        PictureRows(width, height, rgb)
    }
}

/** The picture at [model] read row by row. Null until it has been read, or when there is no picture. */
@Composable
fun rememberPictureRows(model: Any?): State<PictureRows?> {
    val context = LocalContext.current
    val rows = remember(model) { mutableStateOf(model?.let { ReadRows[it] }) }
    // A picture that could not be read while the network was away is read again once it is back.
    LaunchedEffect(model, LocalNetworkReturns.current) {
        if (model == null || rows.value != null) return@LaunchedEffect
        runCatching { readRows(context, model) }.getOrNull()?.let {
            ReadRows.put(model, it)
            rows.value = it
        }
    }
    return rows
}
