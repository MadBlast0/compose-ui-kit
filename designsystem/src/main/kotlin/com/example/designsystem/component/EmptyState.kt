package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight

private val IconTileShape = AppCorners.Cards.Small

/** An icon, a message and one optional action. */
@Composable
fun EmptyState(
    icon: IconAsset,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.XXXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.XSPlus),
    ) {
        Box(
            Modifier
                .padding(bottom = Spacing.XSPlus)
                .size(Sizes.Thumbnail.MD)
                .background(colors.surfaceVariant, IconTileShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant)
        }
        AnimatedLabel(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = colors.onSurface,
                fontWeight = TextWeight.Semibold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
        description?.let {
            Text(it, color = colors.onSurfaceVariant, fontSize = TextSize.SM, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Button(actionLabel, onAction, size = ButtonSize.Small)
        }
    }
}
