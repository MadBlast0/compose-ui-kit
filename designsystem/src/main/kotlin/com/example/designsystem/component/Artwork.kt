package com.example.designsystem.component

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import coil3.BitmapImage
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.decode.DataSource
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.size.Size
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Hold
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.delay

private const val ICON_FRACTION = 0.36f
private const val RETRY_ICON_FRACTION = 0.34f
private const val ICON_ALPHA = Opacity.Medium
private const val FADE_MILLIS = Duration.Long
private const val SCALE_MILLIS = Duration.Slower
private const val BLUR_MILLIS = Duration.Long
private const val RETRY_FADE_MILLIS = Duration.Medium
private const val RETRY_TURN_MILLIS = Duration.Slow
private const val START_SCALE = 1.05f
private const val SHIMMER_MILLIS = Duration.Shimmer
private const val SHIMMER_BASE_ALPHA = Opacity.Faint
private const val SHIMMER_HIGHLIGHT_ALPHA = Opacity.Soft
private const val AUTO_RETRIES = 3
private const val AUTO_RETRY_MILLIS = Hold.Brief
private const val POSTER_SATURATION = 0.40f
private const val POSTER_LIGHTNESS = 0.34f
private const val POSTER_ICON_ALPHA = Opacity.Near
private const val MONOCHROME_ICON_FRACTION = 0.42f
private const val MONOCHROME_LIGHT = 0.94f
private const val MONOCHROME_DARK = 0.42f
private const val MONOCHROME_ICON = 0.1f
private val StartBlur = Sizes.Blur.MD

/**
 * A generated image for items with no artwork: one flat colour from [seed], with an optional centred [icon].
 * [monochrome] swaps the colour for the app's white-to-gray diagonal. [filledIcon] fills the icon, which suits
 * closed shapes such as the heart; open ones stay as bold strokes.
 */
@Immutable
data class ArtworkPoster(
    val seed: Int,
    val icon: IconAsset? = null,
    val monochrome: Boolean = false,
    val filledIcon: Boolean = monochrome,
) {
    internal val hue: Float get() = ((seed * 43 + 350) % 360 + 360) % 360f
}

private enum class ArtworkLoad { Loading, Loaded, Failed }

/**
 * Counts each time the network comes back. Pictures that failed while it was away, having used up their own tries, try
 * once more when it changes, so they come back by themselves rather than waiting for a tap.
 */
val LocalNetworkReturns = compositionLocalOf { 0 }

/**
 * Whether the phone has no connection. An image that is not on the disk cannot come then, so it is not tried again
 * until the network returns ([LocalNetworkReturns]), and no retry button is offered for it.
 */
val LocalOffline = compositionLocalOf { false }

/**
 * Image art with five states: a generated [poster] or a neutral placeholder when [model] is null, a shimmer while
 * loading, the image settling in out of a blur, and a full-image retry on failure.
 * Size it with [modifier]. Images already on the phone show at once, and a large image whose smaller copy is already
 * in memory shows that copy until the sharp one arrives.
 */
@Composable
fun Artwork(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = AppCorners.Media.Thumbnail,
    poster: ArtworkPoster? = null,
    retryLabel: String? = null,
    /** Which part of the picture shows when it is cropped to a different shape. */
    alignment: Alignment = Alignment.Center,
) {
    if (model is ImageMosaic) {
        MosaicArtwork(model, contentDescription, modifier, shape, poster)
        return
    }
    val colors = MaterialTheme.colorScheme
    var attempt by remember(model) { mutableIntStateOf(0) }
    var load by remember(model) { mutableStateOf(ArtworkLoad.Loading) }
    var instant by remember(model) { mutableStateOf(false) }
    val loaded = load == ArtworkLoad.Loaded
    // Back online, an image that failed while away tries again.
    val networkReturns = LocalNetworkReturns.current
    LaunchedEffect(networkReturns) {
        if (load == ArtworkLoad.Failed) {
            load = ArtworkLoad.Loading
            attempt++
        }
    }
    // An image that failed on a passing network blip should come back by itself.
    // The retry button is for when it keeps failing. Offline, nothing is tried until the network returns.
    val offline = LocalOffline.current
    LaunchedEffect(load, attempt, offline) {
        if (load == ArtworkLoad.Failed && attempt < AUTO_RETRIES && !offline) {
            delay(AUTO_RETRY_MILLIS * (attempt + 1))
            load = ArtworkLoad.Loading
            attempt++
        }
    }
    fun duration(millis: Int) = if (instant) 0 else millis
    val alpha by animateFloatAsState(
        if (loaded) 1f else 0f,
        tween(duration(FADE_MILLIS), easing = Ease.Out),
        label = "artworkFade",
    )
    val scale by animateFloatAsState(
        if (loaded) 1f else START_SCALE,
        tween(duration(SCALE_MILLIS), easing = Ease.Out),
        label = "artworkScale",
    )
    val blurAmount by animateFloatAsState(
        if (loaded) 0f else 1f,
        tween(duration(BLUR_MILLIS), easing = Ease.Out),
        label = "artworkBlur",
    )
    val loading = model != null && load == ArtworkLoad.Loading
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(if (loading) Color.Transparent else colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight)
        when {
            model == null && poster != null -> Poster(poster, side)

            model == null -> Icon(
                icon = Icons.Image,
                contentDescription = contentDescription,
                size = side * ICON_FRACTION,
                tint = colors.onSurfaceVariant.copy(alpha = ICON_ALPHA),
            )

            loading -> Skeleton(
                modifier = Modifier.matchParentSize(),
                shape = shape,
                base = colors.onSurface.copy(alpha = SHIMMER_BASE_ALPHA),
                highlight = colors.onSurface.copy(alpha = SHIMMER_HIGHLIGHT_ALPHA),
                durationMillis = SHIMMER_MILLIS,
            )

            load == ArtworkLoad.Failed -> Unit
        }
        if (model != null) {
            val context = LocalPlatformContext.current
            val request = remember(model, context) { artworkRequest(context, model) }
            key(attempt) {
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    alignment = alignment,
                    onState = { state ->
                        when (state) {
                            is AsyncImagePainter.State.Success -> {
                                // Only a picture that had to come over the network settles in; one already on the
                                // phone is simply there.
                                instant = state.result.dataSource != DataSource.NETWORK
                                load = ArtworkLoad.Loaded
                            }

                            is AsyncImagePainter.State.Loading -> if (state.painter != null) {
                                instant = true
                                load = ArtworkLoad.Loaded
                            }

                            is AsyncImagePainter.State.Error -> load = ArtworkLoad.Failed

                            else -> Unit
                        }
                    },
                    modifier = Modifier
                        .matchParentSize()
                        .blur(StartBlur * blurAmount)
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
            if (load == ArtworkLoad.Failed && offline) {
                // Nothing to retry until the network is back: the quiet placeholder drawn for an item with no picture.
                if (poster != null) {
                    Poster(poster, side)
                } else {
                    Icon(
                        icon = Icons.Image,
                        contentDescription = contentDescription,
                        size = side * ICON_FRACTION,
                        tint = colors.onSurfaceVariant.copy(alpha = ICON_ALPHA),
                    )
                }
            } else if (load == ArtworkLoad.Failed) {
                RetryImage(side * RETRY_ICON_FRACTION, retryLabel, Modifier.matchParentSize()) {
                    load = ArtworkLoad.Loading
                    attempt++
                }
            }
        }
    }
}

/** Larger than the lists ask for, so only a page's or a full-screen view's image looks for a smaller copy to show first. */
private const val LARGE_IMAGE_PX = 800
private val ImageWidthParam = Regex("=w(\\d+)")

private fun isLargeImage(url: String): Boolean =
    (ImageWidthParam.find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 0) >= LARGE_IMAGE_PX

/**
 * How [model] is fetched. Any copy of the same picture already in memory stands in while it loads, so an image never
 * blanks to a shimmer when it is shown again: a list's small copy under a page's large one, or the copy decoded for a
 * smaller place under one drawn bigger.
 *
 * A large image is decoded once at the size its address asks for rather than at the size
 * of the place it is drawn in. When the same image is drawn at several sizes, a copy
 * decoded for a smaller place does not count for a bigger one, so each change of size decoded it again.
 */
private fun artworkRequest(context: PlatformContext, model: Any): Any {
    if (model !is String) return model
    val large = isLargeImage(model)
    val standIn = if (large) {
        cachedStandIn(context, model)
    } else {
        MemoryCache.Key(model).takeIf { SingletonImageLoader.get(context).memoryCache?.get(it) != null }
    }
    if (!large && standIn == null) return model
    return ImageRequest.Builder(context)
        .data(model)
        .placeholderMemoryCacheKey(standIn)
        .apply { if (large) size(Size.ORIGINAL) }
        .build()
}

private const val POSTER_ROWS_WIDTH = 32

/**
 * The colours of [poster] drawn [aspect] times as tall as it is wide, as [rememberPictureRows] would read a picture,
 * so words laid over a page with no image can take the ink that reads on it. The icon is left out: words are not laid
 * over it.
 */
fun posterRows(poster: ArtworkPoster, aspect: Float): PictureRows {
    val width = POSTER_ROWS_WIDTH
    val height = (width * aspect).toInt().coerceAtLeast(1)
    val pixels = FloatArray(width * height * 3)
    val flat = Color.hsl(poster.hue, POSTER_SATURATION, POSTER_LIGHTNESS)
    // The monochrome poster's gradient runs corner to corner, as Brush.linearGradient draws it by default.
    val reach = (width * width + height * height).toFloat()
    for (row in 0 until height) {
        for (column in 0 until width) {
            val lightness = if (poster.monochrome) {
                val t = ((column + 0.5f) * width + (row + 0.5f) * height) / reach
                MONOCHROME_LIGHT + (MONOCHROME_DARK - MONOCHROME_LIGHT) * t.coerceIn(0f, 1f)
            } else {
                null
            }
            val color = lightness?.let { Color.hsl(0f, 0f, it) } ?: flat
            val i = (row * width + column) * 3
            pixels[i] = color.red
            pixels[i + 1] = color.green
            pixels[i + 2] = color.blue
        }
    }
    return PictureRows(width, height, pixels)
}

@Composable
private fun Poster(poster: ArtworkPoster, side: Dp) {
    val fill = if (poster.monochrome) {
        Modifier.background(
            Brush.linearGradient(
                listOf(Color.hsl(0f, 0f, MONOCHROME_LIGHT), Color.hsl(0f, 0f, MONOCHROME_DARK)),
            ),
        )
    } else {
        Modifier.background(Color.hsl(poster.hue, POSTER_SATURATION, POSTER_LIGHTNESS))
    }
    Box(Modifier.fillMaxSize().then(fill), contentAlignment = Alignment.Center) { PosterIcon(poster, side) }
}

/** The icon of [poster], as its image draws it on a square [side] wide. Nothing for a poster without one. */
@Composable
fun PosterIcon(poster: ArtworkPoster, side: Dp, modifier: Modifier = Modifier) {
    val icon = poster.icon ?: return
    Icon(
        icon,
        contentDescription = null,
        modifier = modifier,
        filled = poster.filledIcon,
        bold = poster.monochrome && !poster.filledIcon,
        size = side * if (poster.monochrome) MONOCHROME_ICON_FRACTION else ICON_FRACTION,
        tint = if (poster.monochrome) {
            Color.hsl(0f, 0f, MONOCHROME_ICON)
        } else {
            Palette.White.copy(alpha = POSTER_ICON_ALPHA)
        },
    )
}

@Composable
private fun RetryImage(iconSize: Dp, retryLabel: String?, modifier: Modifier, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val turn by animateFloatAsState(
        if (pressed) 180f else 0f,
        tween(RETRY_TURN_MILLIS, easing = Ease.Out),
        label = "retryTurn",
    )
    var shown by remember { mutableStateOf(false) }
    val fade by animateFloatAsState(if (shown) 1f else 0f, tween(RETRY_FADE_MILLIS), label = "retryFade")
    LaunchedEffect(Unit) { shown = true }
    Box(
        modifier = modifier
            .graphicsLayer { alpha = fade }
            .background(colors.surfaceVariant)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = retryLabel,
                onClick = onRetry,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon = Icons.Retry,
            contentDescription = retryLabel,
            size = iconSize,
            tint = if (pressed) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { rotationZ = turn },
        )
    }
}

/** Four different images, shown as one in a two by two grid, the way a collection is pictured. */
@Immutable
data class ImageMosaic(val images: List<String>)

@Composable
private fun MosaicArtwork(
    mosaic: ImageMosaic,
    contentDescription: String?,
    modifier: Modifier,
    shape: Shape,
    poster: ArtworkPoster?,
) {
    Column(
        modifier
            .clip(shape)
            .semantics { contentDescription?.let { this.contentDescription = it } },
    ) {
        mosaic.images.chunked(2).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                row.forEach { picture ->
                    Artwork(picture, null, Modifier.weight(1f).fillMaxHeight(), RectangleShape, poster)
                }
            }
        }
    }
}


/**
 * The largest copy of the picture at [url] already decoded in memory, at any size, such as the small image a card
 * showed. Image addresses that differ only in the size asked for after `=w` or `=s` count as the same picture.
 */
private fun cachedStandIn(context: PlatformContext, url: String): MemoryCache.Key? {
    val cache = SingletonImageLoader.get(context).memoryCache ?: return null
    val base = url.substringBefore("=w").substringBefore("=s")
    return cache.keys
        .filter { it.key == url || (base != url && it.key.startsWith(base)) }
        // Only a copy already on the GPU, so it is not uploaded again.
        .filter { (cache[it]?.image as? BitmapImage)?.bitmap?.config == Bitmap.Config.HARDWARE }
        .maxByOrNull { cache[it]?.image?.width ?: 0 }
}
