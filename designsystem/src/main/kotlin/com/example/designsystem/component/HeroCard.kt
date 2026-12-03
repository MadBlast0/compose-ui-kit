package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight

private const val HERO_ASPECT = 1.55f
private const val OVERLAY_ALPHA = Opacity.Scrim
private const val PRESSED_SCALE = MotionScale.PressGrow
private const val PRESS_MILLIS = Duration.Long
private const val SUBTITLE_ALPHA = Opacity.Strong
private val SplitHeight = Sizes.Layout.HeroSplitHeight

/** The Home banner: large artwork with its title on a flat overlay. Tapping opens it, the button plays in place. */
@Composable
fun HeroCard(
    artwork: Any?,
    poster: ArtworkPoster?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    playLabel: String,
    modifier: Modifier = Modifier,
    split: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) PRESSED_SCALE else 1f,
        tween(PRESS_MILLIS),
        label = "heroPress",
    )
    if (split) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(SplitHeight)
                .clip(AppCorners.Media.HeroImage)
                .background(colors.surfaceContainer)
                .clickable(interactionSource, indication = null, onClick = onClick),
            horizontalArrangement = Arrangement.spacedBy(Spacing.LG),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(HERO_ASPECT, matchHeightConstraintsFirst = true)
                    .clip(AppCorners.Media.HeroImage),
            ) {
                Artwork(
                    model = artwork,
                    contentDescription = null,
                    poster = poster,
                    shape = AppCorners.Media.HeroImage,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.onSurface,
                    fontSize = TextSize.Heading,
                    fontWeight = TextWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    fontSize = TextSize.SM,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HeroPlayButton(onPlay, playLabel, Modifier.padding(end = Spacing.LG))
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(HERO_ASPECT)
            .clip(AppCorners.Media.HeroImage)
            .clickable(interactionSource, indication = null, onClick = onClick),
    ) {
        Artwork(
            model = artwork,
            contentDescription = null,
            poster = poster,
            shape = AppCorners.Media.HeroImage,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(AppTheme.colors.scrim.copy(alpha = OVERLAY_ALPHA))
                .padding(Spacing.MD),
            horizontalArrangement = Arrangement.spacedBy(Spacing.MD),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = AppTheme.colors.onMedia,
                    fontSize = TextSize.Heading,
                    fontWeight = TextWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = AppTheme.colors.onMedia.copy(alpha = SUBTITLE_ALPHA),
                    fontSize = TextSize.SM,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HeroPlayButton(onPlay, playLabel)
        }
    }
}

@Composable
private fun HeroPlayButton(onPlay: () -> Unit, playLabel: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(Sizes.TouchTarget.Minimum)
            .pressable(onPlay, pressedScale = 0.94f)
            .background(colors.primary, AppCorners.Circle)
            .semantics { contentDescription = playLabel },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Play, contentDescription = null, filled = true, size = Sizes.Icon.LG, tint = colors.onPrimary)
    }
}
