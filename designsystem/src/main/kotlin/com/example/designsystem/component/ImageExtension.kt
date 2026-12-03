package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes

/**
 * The image carried on below itself. The last rows of the picture are stretched down over the whole box, so each
 * colour along its lower edge runs on as a soft band, then the bands sink into the page. Nothing is laid over the
 * image itself. [dim] darkens the start of the bands for text that sits on them; 0 leaves them seamless with the image.
 */
@Composable
fun ImageExtension(image: Any?, modifier: Modifier = Modifier, dim: Float = 0f) {
    val page = MaterialTheme.colorScheme.background
    Box(
        modifier
            .clipToBounds()
            .blur(ExtensionBlur, BlurredEdgeTreatment.Rectangle),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = constraints.maxWidth.toFloat()
            val height = constraints.maxHeight.toFloat()
            // A small copy is enough: only its edge is used, and stretching it is what makes the bands smooth.
            Artwork(
                model = image,
                contentDescription = null,
                modifier = Modifier
                    .size(SampleSize)
                    .graphicsLayer {
                        val side = SampleSize.toPx()
                        val strip = side * EDGE_STRIP
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = width / side
                        scaleY = height / strip
                        translationY = -scaleY * (side - strip)
                    },
                shape = RectangleShape,
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to page.copy(alpha = dim),
                    BAND_HOLD to page.copy(alpha = maxOf(dim, BAND_HOLD_ALPHA)),
                    1f to page,
                ),
            ),
        )
    }
}

private val SampleSize = Sizes.Thumbnail.SM
private val ExtensionBlur = Sizes.Blur.LG

/** How much of the image's height, from its bottom, is stretched. */
private const val EDGE_STRIP = 0.06f
private const val BAND_HOLD = 0.35f
private const val BAND_HOLD_ALPHA = Opacity.Half
