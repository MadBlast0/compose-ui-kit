package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.pressGlow
import com.example.designsystem.material.rememberPressGlow
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.Stagger
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay

private val TileHeight = Sizes.Thumbnail.LG
private val BadgeSize = Sizes.Icon.LG
private val BadgeIconSize = Sizes.Icon.XS
private val RingWidth = Sizes.Stroke.Thick
private val EntranceRise = Spacing.MD
private const val STAGGER_MILLIS = Stagger.Tight
private const val MAX_STAGGER_STEPS = 18
private const val SELECTED_ARTWORK_SCALE = 0.9f
private const val PRESSED_SCALE = MotionScale.Press

/** Rises and fades in once, a beat after the items before it. */
@Composable
private fun Modifier.entrance(index: Int): Modifier {
    val progress = remember { Animatable(0f) }
    val rise = with(LocalDensity.current) { EntranceRise.toPx() }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(MAX_STAGGER_STEPS) * STAGGER_MILLIS)
        progress.animateTo(1f, Motion.Reveal.spec())
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * rise
    }
}

/** A check that springs in on the corner of a selected choice. */
@Composable
private fun SelectionBadge(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (selected) 1f else 0f, Motion.LikeBurst.spec(), label = "choiceBadge")
    Box(
        modifier
            .size(BadgeSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(colors.primary, AppCorners.Circle)
            .border(Sizes.Stroke.Thin, colors.background, AppCorners.Circle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Tick, contentDescription = null, size = BadgeIconSize, tint = colors.onPrimary)
    }
}

/**
 * A large two-line choice that fills when selected, for picking one or more options. Give it a [material] to float it
 * over a recorded page; selected, it fills with the primary colour tinting the glass.
 */
@Composable
fun ChoiceTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    entranceIndex: Int = 0,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val glow = rememberPressGlow(shown)
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        when {
            shown.isNone -> if (selected) colors.primary else colors.surfaceContainer
            selected -> colors.primary.copy(alpha = TINTED_GLASS_ALPHA)
            else -> shown.fill(colors.surfaceContainer)
        },
        Motion.fade(Duration.Standard),
        label = "choiceFill",
    )
    val titleColor by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSurface,
        Motion.fade(Duration.Standard),
        label = "choiceTitle",
    )
    val subtitleColor by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSurfaceVariant,
        Motion.fade(Duration.Standard),
        label = "choiceSubtitle",
    )
    Box(
        modifier
            .entrance(entranceIndex)
            .fillMaxWidth()
            .height(TileHeight)
            .pressScale(interactionSource, PRESSED_SCALE)
            .toggleable(
                value = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
            )
            .pressGlow(glow)
            .material(AppCorners.Cards.Compact, fill, shown, glow = glow)
            .padding(horizontal = Spacing.LG),
    ) {
        Column(Modifier.align(Alignment.CenterStart).padding(end = BadgeSize)) {
            Text(
                title,
                color = titleColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = TextWeight.Semibold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, color = subtitleColor, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        SelectionBadgeOnFill(selected, Modifier.align(Alignment.CenterEnd))
    }
}

/** The badge inverted, for sitting on a filled tile. */
@Composable
private fun SelectionBadgeOnFill(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (selected) 1f else 0f, Motion.LikeBurst.spec(), label = "choiceFillBadge")
    Box(
        modifier
            .size(BadgeSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(colors.onPrimary, AppCorners.Circle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Tick, contentDescription = null, size = BadgeIconSize, tint = colors.primary)
    }
}

/** A round portrait with a name. Selecting it draws it in, rings it and springs a check onto it. */
@Composable
fun PortraitChoice(
    name: String,
    artwork: Any?,
    poster: ArtworkPoster,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    entranceIndex: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val artScale by animateFloatAsState(
        if (selected) SELECTED_ARTWORK_SCALE else 1f,
        Motion.Bouncy.spec(),
        label = "portraitScale",
    )
    val ring by animateColorAsState(
        if (selected) colors.primary else colors.primary.copy(alpha = 0f),
        Motion.fade(Duration.Short),
        label = "portraitRing",
    )
    Column(
        modifier
            .entrance(entranceIndex)
            .pressScale(interactionSource, PRESSED_SCALE)
            .toggleable(
                value = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.SM),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).border(RingWidth, ring, AppCorners.Circle)) {
            Artwork(
                artwork,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    },
                shape = AppCorners.Circle,
                poster = poster,
            )
            SelectionBadge(selected, Modifier.align(Alignment.BottomEnd).padding(end = Spacing.XS, bottom = Spacing.XS))
        }
        Text(
            name,
            color = colors.onSurface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) TextWeight.Semibold else TextWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
