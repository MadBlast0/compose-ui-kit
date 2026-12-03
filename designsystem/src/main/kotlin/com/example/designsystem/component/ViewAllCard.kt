package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/**
 * The last card of a row that has more than it shows. It takes the same size as the cards before it, so the row ends
 * on a whole card rather than a button squeezed in, and opens the full list.
 */
@Composable
fun ViewAllCard(
    label: String,
    onClick: () -> Unit,
    width: Dp,
    modifier: Modifier = Modifier,
    imageRatio: Float = 1f,
    bare: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.width(width).pressable(onClick, pressedScale = 0.96f),
        verticalArrangement = Arrangement.spacedBy(Spacing.SM),
        horizontalAlignment = if (bare) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        // Bare, only the round button shows, centred where a card's image would be, with the label centred under it.
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(imageRatio)
                .then(if (bare) Modifier else Modifier.clip(AppCorners.Media.Thumbnail).background(colors.secondaryContainer)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(Sizes.Thumbnail.SM).clip(AppCorners.Circle).background(colors.onSurface.copy(alpha = Opacity.Soft)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Chevron, contentDescription = null, size = Sizes.Icon.LG, tint = colors.onSurface)
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = TextWeight.Semibold),
            color = colors.onSurface,
            modifier = if (bare) Modifier else Modifier.padding(start = Spacing.XXS),
        )
    }
}
