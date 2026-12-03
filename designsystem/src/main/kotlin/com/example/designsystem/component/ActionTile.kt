package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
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
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/** Where an action stands: ready, under way, or just finished. */
enum class ActionState { Ready, Working, Done }

/**
 * A large action on its own full-width card: its icon on a soft round tile, then its name over a short line saying
 * what it does, and a chevron at the end.
 * While it works the icon gives way to a spinner, and when it finishes a tick springs in, so the tile itself says
 * what happened. It gives under the finger and cannot be pressed again while it works.
 * Give it a [material] to float it over a recorded page.
 */
@Composable
fun ActionTile(
    icon: IconAsset,
    title: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ActionState = ActionState.Ready,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val drawn = material.over()
    val glow = rememberPressGlow(drawn)
    val working = state == ActionState.Working
    val dim by animateFloatAsState(
        if (working) WORKING_ALPHA else 1f,
        Motion.fade(Duration.Short),
        label = "tileDim",
    )
    Row(
        modifier
            .pressable({ if (!working) onClick() }, pressedScale = PRESSED_SCALE, role = Role.Button)
            .pressGlow(glow)
            .material(TileShape, drawn.fill(colors.surfaceContainerHigh), drawn, glow = glow)
            .padding(Spacing.LG),
        horizontalArrangement = Arrangement.spacedBy(Spacing.LG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StateIcon(icon, state, Modifier.size(IconTile))
        Column(Modifier.weight(1f).alpha(dim)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = TextWeight.Semibold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Chevron, null, size = RowChevron, tint = colors.onSurfaceVariant, modifier = Modifier.alpha(dim))
    }
}

/**
 * A row that does something, for a [SettingsGroup]: its icon, bare, its name, and at the end a chevron that becomes a
 * spinner while it works and a tick once it is done. Its group's hairlines start at [ActionRowSeam], under the name.
 */
@Composable
fun SettingsActionRow(
    icon: IconAsset,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ActionState = ActionState.Ready,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .highlightOnPress(RectangleShape, { if (state != ActionState.Working) onClick() })
            .heightIn(min = RowHeight)
            .padding(horizontal = Spacing.MD, vertical = Spacing.XS),
        horizontalArrangement = Arrangement.spacedBy(Spacing.MD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, size = RowIcon, tint = colors.onSurface)
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                (fadeIn(Motion.fade(Duration.Short)) + scaleIn(Motion.LikeBurst.spec(), initialScale = 0.5f))
                    .togetherWith(fadeOut(Motion.fade(Duration.Short)) + scaleOut(targetScale = 0.5f))
            },
            contentAlignment = Alignment.Center,
            label = "actionRowEnd",
        ) { shown ->
            Box(Modifier.size(RowEnd), contentAlignment = Alignment.Center) {
                when (shown) {
                    ActionState.Ready -> Icon(Icons.Chevron, null, size = RowChevron, tint = colors.onSurfaceVariant)
                    ActionState.Working -> Spinner(size = RowChevron, color = colors.onSurfaceVariant)
                    ActionState.Done -> Icon(Icons.Tick, null, size = RowEnd, tint = colors.onSurface)
                }
            }
        }
    }
}

/** The tile's icon, a spinner while it works, or a tick once done, each springing in over the last. */
@Composable
private fun StateIcon(icon: IconAsset, state: ActionState, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.background(colors.onSurface.copy(alpha = TILE_ALPHA), AppCorners.Circle),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                (fadeIn(Motion.fade(Duration.Short)) + scaleIn(Motion.LikeBurst.spec(), initialScale = 0.4f))
                    .togetherWith(fadeOut(Motion.fade(Duration.Short)) + scaleOut(targetScale = 0.4f))
            },
            contentAlignment = Alignment.Center,
            label = "actionTileIcon",
        ) { shown ->
            when (shown) {
                ActionState.Ready -> Icon(icon, contentDescription = null, size = TileIcon, tint = colors.onSurface)

                ActionState.Working -> Spinner(size = TileIcon, color = colors.onSurface)

                ActionState.Done -> Icon(
                    Icons.Tick,
                    contentDescription = null,
                    size = TileIcon,
                    tint = colors.onSurface,
                )
            }
        }
    }
}

private val TileShape = AppCorners.Cards.Standard
private val IconTile = Sizes.Thumbnail.SM
private val TileIcon = Sizes.Icon.XL
private const val PRESSED_SCALE = MotionScale.Press
private const val WORKING_ALPHA = Opacity.Medium
private const val TILE_ALPHA = Opacity.Subtle

private val RowHeight = Sizes.Control.XL
private val RowIcon = Sizes.Icon.LG

/** Where a group of [SettingsActionRow]s draws its hairlines: where each row's name starts. */
val ActionRowSeam = Spacing.MD + RowIcon + Spacing.MD
private val RowEnd = Sizes.Icon.LG
private val RowChevron = Sizes.Icon.SM
