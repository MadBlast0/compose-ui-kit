package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Duration
import androidx.compose.animation.togetherWith
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import com.example.designsystem.theme.nestedRadius

enum class AlertVariant { Info, Success, Warning, Danger }

private const val DANGER_TINT_ALPHA = Opacity.Soft
private const val COLLAPSE_MILLIS = Duration.Medium

/** Even padding on every side, so the icon is as far from the corner's curve as the words are from the edges. */
private val AlertPadding = Spacing.LG

/**
 * A status message: an icon for its [variant], a [title], and an optional [description] under it. Setting [visible]
 * to false collapses it. Give it a [material] to float it over a recorded page.
 *
 * The icon sits centred on the title's first line at [iconPosition], either end; the words always start at the text
 * column's leading edge, so title and description line up. With [onDismiss] and [dismissLabel] a close button takes
 * the far end. Its corners are concentric with the surface it sits in.
 */
@Composable
fun Alert(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    variant: AlertVariant = AlertVariant.Info,
    visible: Boolean = true,
    onDismiss: (() -> Unit)? = null,
    dismissLabel: String? = null,
    material: Material = Material.None,
    iconPosition: IconPosition = IconPosition.Start,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val extra = AppTheme.colors
    val (icon: IconAsset, tint) = when (variant) {
        AlertVariant.Info -> Icons.About to colors.primary
        AlertVariant.Success -> Icons.Success to extra.success
        AlertVariant.Warning -> Icons.Alert to extra.warning
        AlertVariant.Danger -> Icons.Alert to extra.danger
    }
    val background = if (variant == AlertVariant.Danger) {
        extra.danger.copy(alpha = DANGER_TINT_ALPHA)
    } else {
        shown.fill(colors.secondaryContainer)
    }
    val titleStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, fontWeight = TextWeight.Semibold)
    val shape = ContinuousCornerShape(nestedRadius(Radii.Tier.Container))
    // A change of tone morphs the icon through a small scale and blur.
    val mark: @Composable () -> Unit = { ToneMark(icon, tint) }
    val dismiss: (@Composable () -> Unit)? = if (onDismiss != null && dismissLabel != null) {
        {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Sizes.TouchTarget.Minimum) {
                IconButton(Icons.Close, dismissLabel, onDismiss, size = Sizes.Control.XS, iconSize = Sizes.Icon.MD)
            }
        }
    } else {
        null
    }
    val atEnd = iconPosition == IconPosition.End
    val trailing: (@Composable () -> Unit)? = when {
        atEnd && dismiss != null -> {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM), verticalAlignment = Alignment.CenterVertically) {
                    mark()
                    dismiss()
                }
            }
        }
        atEnd -> mark
        else -> dismiss
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        exit = shrinkVertically(Motion.fade(COLLAPSE_MILLIS)) + fadeOut(Motion.fade(COLLAPSE_MILLIS)),
    ) {
        ContentRow(
            firstLine = titleStyle,
            modifier = Modifier
                .fillMaxWidth()
                .material(shape, background, shown)
                .padding(AlertPadding),
            leading = if (atEnd) null else mark,
            trailing = trailing,
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XXS)) {
                AnimatedLabel(title, titleStyle, maxLines = 2, alignment = Alignment.TopStart)
                description?.let {
                    AnimatedLabel(
                        it,
                        MaterialTheme.typography.bodyMedium.copy(color = colors.onSurfaceVariant),
                        maxLines = Int.MAX_VALUE,
                        alignment = Alignment.TopStart,
                    )
                }
            }
        }
    }
}

/** The alert's icon: a new one pops in from a little smaller and out of a short blur while the old one fades. */
@Composable
private fun ToneMark(icon: IconAsset, tint: androidx.compose.ui.graphics.Color) {
    androidx.compose.animation.AnimatedContent(
        targetState = icon to tint,
        transitionSpec = {
            (androidx.compose.animation.fadeIn(Motion.fade(com.example.designsystem.motion.Duration.Short)) +
                androidx.compose.animation.scaleIn(Motion.Pop.spec(), initialScale = com.example.designsystem.motion.MotionScale.Appear)) togetherWith
                (androidx.compose.animation.fadeOut(Motion.fade(com.example.designsystem.motion.Duration.Instant)) +
                    androidx.compose.animation.scaleOut(Motion.Snappy.spec(), targetScale = com.example.designsystem.motion.MotionScale.Appear))
        },
        label = "alertTone",
    ) { (shownIcon, shownTint) ->
        Icon(shownIcon, contentDescription = null, size = Sizes.Icon.LG, tint = shownTint)
    }
}
