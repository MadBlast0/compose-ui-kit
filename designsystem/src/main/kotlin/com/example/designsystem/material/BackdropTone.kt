package com.example.designsystem.material

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import com.example.designsystem.motion.Hold
import com.example.designsystem.theme.InkOver
import com.example.designsystem.theme.inkContrast
import com.example.designsystem.theme.lightInkReads

/**
 * What shows through a glass surface, light or dark, so the words on it can take the ink that reads there (see
 * [com.example.designsystem.theme.InkOver]).
 *
 * [material] measures it when given one: a few pixels of what lies behind, read off the main thread at most every
 * [Hold.Settle] and only after what is behind has changed, so it never holds up drawing. A tone has no answer until
 * the first reading arrives, and then changes only when the other ink reads clearly better, so it does not flicker
 * over a backdrop that sits in between.
 */
@Stable
class BackdropTone internal constructor() {
    /** True for light words, false for dark ones, null before the first reading. */
    var lightInk: Boolean? by mutableStateOf(null)
        private set

    /** Raised to draw the surface again once a reading that had to wait is due. */
    internal var due by mutableIntStateOf(0)

    internal var reading = false
    internal var waiting = false
    internal var readVersion = -1
    internal var readAt = 0L

    /** Whether a reading may start now; when it must wait, how long. */
    internal fun wait(version: Int): Long? {
        if (reading || waiting || version == readVersion) return null
        return (readAt + Hold.Settle - SystemClock.uptimeMillis()).coerceAtLeast(0L)
    }

    internal fun started(version: Int) {
        reading = true
        readVersion = version
        readAt = SystemClock.uptimeMillis()
    }

    /** Takes a reading of [behind], under the surface's own [fill]. */
    internal fun read(behind: Color, fill: Color) {
        reading = false
        val seen = fill.compositeOver(behind)
        val current = lightInk
        lightInk = when {
            current == null -> lightInkReads(seen)
            inkContrast(!current, seen) > inkContrast(current, seen) * SWITCH_MARGIN -> !current
            else -> current
        }
    }

    internal fun failed() {
        reading = false
    }

    private companion object {
        /** How much better the other ink must read before the words change to it. */
        const val SWITCH_MARGIN = 1.15f
    }
}

@Composable
fun rememberBackdropTone(): BackdropTone = remember { BackdropTone() }

/** The average colour of [image], read on whichever thread calls this. */
internal fun averageColor(image: ImageBitmap): Color {
    val source = image.asAndroidBitmap()
    val bitmap = if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) else source
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    if (bitmap !== source) bitmap.recycle()
    if (pixels.isEmpty()) return Color.Transparent
    var r = 0f
    var g = 0f
    var b = 0f
    var a = 0f
    for (pixel in pixels) {
        val alpha = (pixel ushr 24 and 0xFF) / 255f
        // Premultiplied sums, so clear pixels count for nothing.
        r += (pixel ushr 16 and 0xFF) / 255f * alpha
        g += (pixel ushr 8 and 0xFF) / 255f * alpha
        b += (pixel and 0xFF) / 255f * alpha
        a += alpha
    }
    if (a <= 0f) return Color.Transparent
    return Color(r / a, g / a, b / a, a / pixels.size)
}

/** [content] in the ink [tone] says reads on what shows through, or in the theme's own ink with no tone. */
@Composable
fun TonedInk(tone: BackdropTone?, content: @Composable () -> Unit) {
    if (tone == null) content() else InkOver({ tone.lightInk }, content)
}
