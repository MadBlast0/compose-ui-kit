package com.example.designsystem.component

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Crops a photo to a square image. The photo fills the square at least; pinch to zoom up to [MAX_ZOOM], drag to place
 * it, and double tap to zoom in or back out. Letting go springs it back inside the square, so there is never an empty
 * edge. [onCropReady] is handed a function that cuts the square out at [outputSize] pixels.
 */
@Composable
fun ImageCropper(
    image: ImageBitmap,
    onCropReady: ((() -> Bitmap)) -> Unit,
    modifier: Modifier = Modifier,
    outputSize: Int = DEFAULT_OUTPUT,
) {
    val onMedia = AppTheme.colors.onMedia
    var box by remember { mutableFloatStateOf(1f) }
    var zoom by remember(image) { mutableFloatStateOf(1f) }
    val offset = remember(image) { Animatable(Offset.Zero, Offset.VectorConverter) }
    var settling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // The scale at which the photo's shorter side just fills the square.
    fun base() = box / minOf(image.width, image.height)
    fun shown() = Size(image.width * base() * zoom, image.height * base() * zoom)
    fun clamp(o: Offset): Offset {
        val s = shown()
        val maxX = max(0f, (s.width - box) / 2)
        val maxY = max(0f, (s.height - box) / 2)
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    LaunchedEffect(image, box) {
        onCropReady {
            val s = shown()
            val left = (s.width - box) / 2 - offset.value.x
            val top = (s.height - box) / 2 - offset.value.y
            val scale = base() * zoom
            val source = image.asAndroidBitmap()
            val x = (left / scale).roundToInt().coerceIn(0, image.width - 1)
            val y = (top / scale).roundToInt().coerceIn(0, image.height - 1)
            val side = (box / scale).roundToInt().coerceAtMost(
                minOf(image.width - x, image.height - y),
            ).coerceAtLeast(1)
            Bitmap.createScaledBitmap(Bitmap.createBitmap(source, x, y, side, side), outputSize, outputSize, true)
        }
    }

    BoxWithConstraints(
        modifier
            // The largest square that fits the space given, so a height limit never makes it spill past its slot.
            .layout { measurable, constraints ->
                val side = when {
                    constraints.hasBoundedWidth && constraints.hasBoundedHeight -> minOf(constraints.maxWidth, constraints.maxHeight)
                    constraints.hasBoundedWidth -> constraints.maxWidth
                    else -> constraints.maxHeight
                }
                val placeable = measurable.measure(Constraints.fixed(side, side))
                layout(side, side) { placeable.place(0, 0) }
            }
            .clip(AppCorners.Media.LargeImage)
            .border(Sizes.Stroke.Thin, onMedia.copy(alpha = FRAME_ALPHA), AppCorners.Media.LargeImage)
            .pointerInput(image) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    settling = false
                    zoom = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                    scope.launch { offset.snapTo(clamp(offset.value + pan)) }
                }
            }
            .pointerInput(image) {
                detectTapGestures(onDoubleTap = {
                    zoom = if (zoom > 1.5f) 1f else DOUBLE_TAP_ZOOM
                    scope.launch { offset.animateTo(clamp(offset.value), Motion.Smooth.spec()) }
                })
            },
    ) {
        box = constraints.maxWidth.toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val s = shown()
            val topLeft = Offset(
                (size.width - s.width) / 2 + offset.value.x,
                (size.height - s.height) / 2 + offset.value.y,
            )
            drawImage(
                image,
                dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                dstSize = IntSize(s.width.roundToInt(), s.height.roundToInt()),
                filterQuality = FilterQuality.High,
            )
            // Thirds, as a guide for placing the subject.
            val line = onMedia.copy(alpha = GRID_ALPHA)
            for (i in 1..2) {
                val p = size.width * i / 3f
                drawLine(line, Offset(p, 0f), Offset(p, size.height), Sizes.Stroke.Thin.toPx())
                drawLine(line, Offset(0f, p), Offset(size.width, p), Sizes.Stroke.Thin.toPx())
            }
        }
    }
}

private const val MAX_ZOOM = 4f
private const val DOUBLE_TAP_ZOOM = 2f
private const val DEFAULT_OUTPUT = 1024
private const val FRAME_ALPHA = Opacity.Quiet
private const val GRID_ALPHA = Opacity.Light
