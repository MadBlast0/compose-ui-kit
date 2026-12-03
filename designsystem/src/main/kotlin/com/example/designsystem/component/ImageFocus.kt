package com.example.designsystem.component

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import coil3.SingletonImageLoader
import coil3.asDrawable
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Where the subject of an image sits, each as a share of the image's width or height. [y] is where the eye goes: the
 * middle of the faces, or a third of the way down whatever stands out. [top] is where the subject starts, with room
 * left for hair above a face, so a header cut to fit never cuts into it. [x] is the subject's middle across, for a
 * image wider than the space it fills. [aspect] is the image's width over its height.
 */
@Immutable
data class ImageFocus(val x: Float, val y: Float, val top: Float, val aspect: Float) {
    /** Whether anything was found. With nothing, a header shows the image from its top. */
    val found: Boolean get() = y > 0f

    companion object {
        val None = ImageFocus(x = CENTRE, y = 0f, top = 0f, aspect = 1f)
    }
}

/**
 * Where the subject of an image sits. Faces come first; with more than one, the group is framed together, leaving out
 * faces far smaller than the main ones, which are people in the background. An image with no face, such as an object, art or lettering, falls back to what
 * stands out from its background or, on a busy picture, to where its detail gathers. [ImageFocus.None] when nothing
 * stands out. Read once per image and kept for the session.
 */
@Composable
fun rememberImageFocus(model: Any?): ImageFocus {
    val context = LocalContext.current
    val resources = LocalResources.current
    var focus by remember(model) { mutableStateOf(cachedFocus(model)) }
    LaunchedEffect(model) {
        if (model == null || focusCache.containsKey(model)) return@LaunchedEffect
        val found = withContext(Dispatchers.Default) {
            runCatching {
                val result = SingletonImageLoader.get(context).execute(
                    ImageRequest.Builder(context)
                        .data(model)
                        .size(Size(SAMPLE, SAMPLE))
                        .allowHardware(false)
                        // A small copy in ordinary memory, read once here. Kept out of the shared cache, where a
                        // banner could pick it up and have to send it to the GPU again on every frame.
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .build(),
                ) as? SuccessResult ?: return@runCatching ImageFocus.None
                val drawable = result.image.asDrawable(resources)
                // Its own shape, not squeezed square: a stretched face is harder to find and lands in the wrong place.
                val scale = SAMPLE.toFloat() / max(drawable.intrinsicWidth, drawable.intrinsicHeight).coerceAtLeast(1)
                val width = (drawable.intrinsicWidth * scale).roundToInt().coerceAtLeast(1)
                val height = (drawable.intrinsicHeight * scale).roundToInt().coerceAtLeast(1)
                val bitmap = drawable.toBitmap(width, height, Bitmap.Config.ARGB_8888)
                faceFocus(bitmap) ?: run {
                    val pixels = IntArray(width * height)
                    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                    skinFocus(pixels, width, height) ?: subjectFocus(pixels, width, height)
                }
            }.getOrDefault(ImageFocus.None)
        }
        focusCache[model] = found
        focus = found
    }
    return focus
}

/**
 * The faces in a picture, from Android's own face detector. It finds faces looking about straight at the camera and
 * gives each as the point between the eyes and their spacing, widened here to the face around them. A face turned
 * away is missed, and the image falls back to its subject, which on most images is the same person.
 */
private fun faceFocus(bitmap: Bitmap): ImageFocus? {
    // It reads only 565 colour at an even width.
    val width = bitmap.width and 1.inv()
    if (width <= 0) return null
    val copy = bitmap.scale(width, bitmap.height).copy(Bitmap.Config.RGB_565, false)
    val found = arrayOfNulls<android.media.FaceDetector.Face>(MAX_FACES)
    val count = android.media.FaceDetector(width, bitmap.height, MAX_FACES).findFaces(copy, found)
    val point = android.graphics.PointF()
    val faces = found.take(count.coerceAtLeast(0)).filterNotNull()
        .filter { it.confidence() >= MIN_CONFIDENCE }
        .map {
            it.getMidPoint(point)
            val eyes = it.eyesDistance()
            Rect(
                (point.x - eyes * FACE_HALF_WIDTH).roundToInt(),
                (point.y - eyes * FACE_ABOVE_EYES).roundToInt(),
                (point.x + eyes * FACE_HALF_WIDTH).roundToInt(),
                (point.y + eyes * FACE_BELOW_EYES).roundToInt(),
            )
        }
    return frameFaces(faces, width, bitmap.height)
}

/**
 * Frames the faces found in a [width] by [height] picture: the main ones together, leaving out any far smaller than
 * the largest, which are people in the background or faces in a crowd.
 */
internal fun frameFaces(boxes: List<Rect>, width: Int, height: Int): ImageFocus? {
    val faces = boxes.filter { it.width() > 0 && it.height() > 0 }
    if (faces.isEmpty() || width <= 0 || height <= 0) return null
    val largest = faces.maxOf { it.width() * it.height() }
    val main = faces.filter { it.width() * it.height() >= largest * MIN_FACE_SHARE }
    val left = main.minOf { it.left }.coerceIn(0, width)
    val right = main.maxOf { it.right }.coerceIn(0, width)
    val top = main.minOf { it.top }.coerceIn(0, height)
    val bottom = main.maxOf { it.bottom }.coerceIn(0, height)
    if (right <= left || bottom <= top) return null
    val hair = main.maxOf { it.height() } * HAIR_ROOM
    return ImageFocus(
        x = (left + right) / 2f / width,
        // The eyes, about two fifths of the way down a face, are where a header keeps a face.
        y = ((top + (bottom - top) * EYE_LINE) / height).coerceAtLeast(MIN_FOCUS),
        top = ((top - hair) / height).coerceIn(0f, 1f),
        aspect = width.toFloat() / height,
    )
}

/**
 * Where the subject of a picture with no face sits, from its [pixels], [width] wide. The background's colour is the
 * middle colour of the top and side edges; the foot is left out, as a person or thing often stands on it. What is far
 * enough from that colour is subject, and the focus is a third of the way down it, which for a figure is about its
 * head. A busy picture, mostly unlike its edges, has no plain background to stand out from: there the focus is where
 * its fine detail gathers, as a subject in focus is sharper than what lies around it.
 */
internal fun subjectFocus(pixels: IntArray, width: Int, height: Int): ImageFocus {
    if (width < GRID || height < GRID || pixels.size < width * height) return ImageFocus.None
    val aspect = width.toFloat() / height
    val background = edgeColour(pixels, width, height)
    val rows = IntArray(height)
    val columns = IntArray(width)
    var total = 0
    for (y in 0 until height) {
        for (x in 0 until width) {
            if (distance(pixels[y * width + x], background) > SUBJECT_DISTANCE) {
                rows[y]++
                columns[x]++
                total++
            }
        }
    }
    val share = total.toFloat() / (width * height)
    if (share < MIN_SUBJECT) return ImageFocus.None
    if (share > MAX_SUBJECT) return detailFocus(pixels, width, height, aspect)
    return massFocus(rows, columns, total, width, height, aspect)
}

/** The middle of each channel along the top and both sides. A middle rather than an average ignores a stray mark. */
private fun edgeColour(pixels: IntArray, width: Int, height: Int): Int {
    val edge = ArrayList<Int>(width + 2 * height)
    for (x in 0 until width) edge += pixels[x]
    for (y in 1 until height) {
        edge += pixels[y * width]
        edge += pixels[y * width + width - 1]
    }
    fun middle(shift: Int) = edge.map { (it shr shift) and CHANNEL }.sorted()[edge.size / 2]
    return (middle(RED) shl RED) or (middle(GREEN) shl GREEN) or middle(0)
}

/**
 * A face the detector missed, such as one turned away, looking down or half hidden, found by its skin. Skin is told by
 * its colour's place between red and blue, which holds across skin tones and most lighting. When a fair patch of the
 * picture is skin and its background is not, the face is near the top of that skin, above the neck and shoulders: the
 * focus is a quarter of the way down it. Nothing when there is too little skin, too much (a skin-coloured scene, such as
 * sand or wood), or the background is itself skin-coloured.
 */
internal fun skinFocus(pixels: IntArray, width: Int, height: Int): ImageFocus? {
    if (width < GRID || height < GRID || pixels.size < width * height) return null
    if (isSkin(edgeColour(pixels, width, height))) return null
    val rows = IntArray(height)
    val columns = IntArray(width)
    var total = 0
    for (y in 0 until height) {
        for (x in 0 until width) {
            if (isSkin(pixels[y * width + x])) {
                rows[y]++
                columns[x]++
                total++
            }
        }
    }
    val share = total.toFloat() / (width * height)
    if (share < MIN_SKIN || share > MAX_SKIN) return null
    val speck = max(1, (width * SPECK).roundToInt())
    val top = rows.indexOfFirst { it > speck }
    if (top < 0) return null
    var across = 0.0
    for (x in columns.indices) across += x.toDouble() * columns[x]
    var seen = 0
    var down = top
    for (y in rows.indices) {
        seen += rows[y]
        if (seen >= total * SKIN_FACE) {
            down = y
            break
        }
    }
    // The face starts a little above its skin, under the hair.
    val hair = (down - top) * HAIR_ROOM * 2
    return ImageFocus(
        x = (across / total / width).toFloat(),
        y = (down.toFloat() / height).coerceAtLeast(MIN_FOCUS),
        top = ((top - hair) / height).coerceIn(0f, 1f),
        aspect = width.toFloat() / height,
    )
}

/** Whether a colour is skin, by its chroma: the usual Cb and Cr bounds, with a floor on brightness for shadow. */
private fun isSkin(colour: Int): Boolean {
    val r = (colour shr RED) and CHANNEL
    val g = (colour shr GREEN) and CHANNEL
    val b = colour and CHANNEL
    val luma = RED_WEIGHT * r + GREEN_WEIGHT * g + BLUE_WEIGHT * b
    if (luma < SKIN_MIN_LUMA || r <= b) return false
    val cb = CHROMA_MID - 0.168736f * r - 0.331264f * g + 0.5f * b
    val cr = CHROMA_MID + 0.5f * r - 0.418688f * g - 0.081312f * b
    return cb in SKIN_CB_LOW..SKIN_CB_HIGH && cr in SKIN_CR_LOW..SKIN_CR_HIGH
}

private fun distance(a: Int, b: Int): Int {
    val dr = ((a shr RED) and CHANNEL) - ((b shr RED) and CHANNEL)
    val dg = ((a shr GREEN) and CHANNEL) - ((b shr GREEN) and CHANNEL)
    val db = (a and CHANNEL) - (b and CHANNEL)
    // Weighted towards green, as the eye is: a cheap step closer to how far apart two colours look.
    return (RED_WEIGHT * abs(dr) + GREEN_WEIGHT * abs(dg) + BLUE_WEIGHT * abs(db)).roundToInt()
}

/**
 * The focus of a subject counted out row by row and column by column: across, its middle; down, a third of the way
 * through it. Its top is the first row with more than a speck of it, so a stray mark above does not count.
 */
private fun massFocus(
    rows: IntArray,
    columns: IntArray,
    total: Int,
    width: Int,
    height: Int,
    aspect: Float,
): ImageFocus {
    var across = 0.0
    for (x in columns.indices) across += x.toDouble() * columns[x]
    val speck = max(1, (width * SPECK).roundToInt())
    val top = rows.indexOfFirst { it > speck }.coerceAtLeast(0)
    var seen = 0
    var down = 0
    for (y in rows.indices) {
        seen += rows[y]
        if (seen >= total * SUBJECT_UPPER) {
            down = y
            break
        }
    }
    return ImageFocus(
        x = (across / total / width).toFloat(),
        y = (down.toFloat() / height).coerceAtLeast(MIN_FOCUS),
        top = top.toFloat() / height,
        aspect = aspect,
    )
}

/**
 * Where a busy picture's detail gathers. The picture is cut into a grid; each cell's detail is how much its brightness
 * changes from pixel to pixel, and the busiest quarter of the cells, leaning a little to the middle as a photographer's
 * subject does, is the subject. A picture whose detail is spread evenly, such as a pattern, has no focus.
 */
private fun detailFocus(pixels: IntArray, width: Int, height: Int, aspect: Float): ImageFocus {
    val cellWidth = width / GRID
    val cellHeight = height / GRID
    val detail = FloatArray(GRID * GRID)
    for (y in 1 until cellHeight * GRID) {
        for (x in 1 until cellWidth * GRID) {
            val here = brightness(pixels[y * width + x])
            val change = abs(here - brightness(pixels[y * width + x - 1])) +
                abs(here - brightness(pixels[(y - 1) * width + x]))
            detail[(y / cellHeight) * GRID + x / cellWidth] += change
        }
    }
    for (row in 0 until GRID) {
        for (column in 0 until GRID) {
            val dx = (column + 0.5f) / GRID - CENTRE
            val dy = (row + 0.5f) / GRID - CENTRE
            detail[row * GRID + column] *= 1f - MIDDLE_LEAN * (dx * dx + dy * dy)
        }
    }
    val cut = detail.sorted()[(detail.size * (1f - BUSIEST)).toInt()]
    val mean = detail.average().toFloat()
    // Detail spread evenly is texture, not a subject.
    if (mean <= 0f || cut < mean * MIN_DETAIL_LIFT) return ImageFocus.None
    val rows = IntArray(GRID)
    val columns = IntArray(GRID)
    var total = 0
    for (cell in detail.indices) {
        if (detail[cell] < cut) continue
        rows[cell / GRID]++
        columns[cell % GRID]++
        total++
    }
    val found = massFocus(rows, columns, total, GRID, GRID, aspect)
    return found.copy(x = found.x + HALF_CELL, y = (found.y + HALF_CELL).coerceAtMost(1f))
}

private fun brightness(colour: Int): Float =
    RED_WEIGHT * ((colour shr RED) and CHANNEL) + GREEN_WEIGHT * ((colour shr GREEN) and CHANNEL) +
        BLUE_WEIGHT * (colour and CHANNEL)

private val focusCache = ConcurrentHashMap<Any, ImageFocus>()

/**
 * The focus already worked out for [model], or none. A page with no image, such as a local folder or an empty
 * collection, has no model: it is answered here without touching the map, which refuses a missing key outright.
 */
internal fun cachedFocus(model: Any?): ImageFocus = model?.let { focusCache[it] } ?: ImageFocus.None

private const val CENTRE = 0.5f
private const val SAMPLE = 512

private const val MAX_FACES = 6
private const val MIN_CONFIDENCE = 0.3f

/** A face around the point between its eyes, in eye spacings: across each way, up to the brow, down to the chin. */
private const val FACE_HALF_WIDTH = 1.1f
private const val FACE_ABOVE_EYES = 1.0f
private const val FACE_BELOW_EYES = 1.6f

/** Faces under this share of the largest one's area are in the background, and left out of the frame. */
private const val MIN_FACE_SHARE = 0.2f

/** Skin is only a face's when it is between these shares of the picture. */
private const val MIN_SKIN = 0.02f
private const val MAX_SKIN = 0.4f

/** How far down the skin the eyes are taken to be, below the forehead and above the neck. */
private const val SKIN_FACE = 0.25f
private const val SKIN_MIN_LUMA = 45f
private const val CHROMA_MID = 128f
private const val SKIN_CB_LOW = 77f
private const val SKIN_CB_HIGH = 127f
private const val SKIN_CR_LOW = 133f
private const val SKIN_CR_HIGH = 173f

/** How far down a face its eyes are. */
private const val EYE_LINE = 0.4f

/** Room kept above a face for hair, as a share of its height. */
private const val HAIR_ROOM = 0.45f

/** The least a focus that was found can be, so one at the very top still counts as found. */
private const val MIN_FOCUS = 0.01f
private const val RED = 16
private const val GREEN = 8
private const val CHANNEL = 0xFF
private const val RED_WEIGHT = 0.3f
private const val GREEN_WEIGHT = 0.59f
private const val BLUE_WEIGHT = 0.11f
private const val SUBJECT_DISTANCE = 40
private const val MIN_SUBJECT = 0.03f
private const val MAX_SUBJECT = 0.7f
private const val SUBJECT_UPPER = 0.33f
private const val SPECK = 0.04f
private const val GRID = 16
private const val HALF_CELL = 0.5f / GRID
private const val MIDDLE_LEAN = 1.2f
private const val BUSIEST = 0.25f
private const val MIN_DETAIL_LIFT = 1.3f
