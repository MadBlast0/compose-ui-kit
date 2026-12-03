package com.example.catalog

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import com.example.designsystem.theme.Palette

/**
 * The catalog's pictures. They live in the temporary folder at the project root, outside every module, so they can be dropped later
 * by deleting that folder and the source-set block in catalog/build.gradle.kts.
 */
enum class Photo(@param:DrawableRes val res: Int) {
    Tree(R.drawable.temp_tree),
    Forest(R.drawable.temp_forest),
    Night(R.drawable.temp_night),
}

/** Each photo decoded once, at most [MAX_SIDE] pixels across, and shared by every picture that shows it. */
private object PhotoCache {
    private val decoded = HashMap<Int, ImageBitmap>()

    fun get(resources: Resources, @DrawableRes res: Int): ImageBitmap = decoded.getOrPut(res) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, res, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        BitmapFactory.decodeResource(resources, res, BitmapFactory.Options().apply { inSampleSize = sample })
            .asImageBitmap()
    }

    private const val MAX_SIDE = 960
}

/** A photo, decoded once and shared, for anything that needs the bitmap itself. */
@Composable
fun photoBitmap(photo: Photo): ImageBitmap = PhotoCache.get(LocalResources.current, photo.res)

/** A photo to put glass over, filling its bounds, with [content] on top. */
@Composable
fun Picture(modifier: Modifier = Modifier, photo: Photo = Photo.Tree, content: @Composable BoxScope.() -> Unit = {}) {
    Box(modifier) {
        Image(
            photoBitmap(photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        content()
    }
}

/**
 * The page's own background: a plain grey a step below the cards, Gray 92 in light and Gray 4 in dark, so cards,
 * controls and words stand out clearly. The glass demos keep their photos, where glass has something to bend.
 */
@Composable
fun PageBackground(dark: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.background(pageColor(dark)))
}

/** The page's grey. */
fun pageColor(dark: Boolean): Color = if (dark) Palette.Gray4 else Palette.Gray92

/**
 * The page's grey fading in behind the status bar, so content scrolling up under it never runs into the clock and
 * icons there.
 */
@Composable
fun StatusBarFade(dark: Boolean, modifier: Modifier = Modifier) {
    val page = pageColor(dark)
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(page))
        Box(Modifier.fillMaxWidth().height(StatusFade).background(Brush.verticalGradient(listOf(page, Color.Transparent))))
    }
}

/** How far below the status bar the page's grey fades out. */
private val StatusFade = 24.dp
