package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import com.example.designsystem.theme.Tracking

enum class BadgeVariant { Neutral, Primary, Outline, Success }

private val BadgeShape = AppCorners.Badges.Small
private const val SUCCESS_TINT_ALPHA = Opacity.Light

/** A status label. A new label rises in while the pill springs to fit. */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, variant: BadgeVariant = BadgeVariant.Neutral) {
    val colors = MaterialTheme.colorScheme
    val success = AppTheme.colors.success
    val (background, content) = when (variant) {
        BadgeVariant.Neutral -> colors.surfaceVariant to colors.onSurfaceVariant
        BadgeVariant.Primary -> colors.primary to colors.onPrimary
        BadgeVariant.Outline -> Color.Transparent to colors.onSurfaceVariant
        BadgeVariant.Success -> success.copy(alpha = SUCCESS_TINT_ALPHA) to success
    }
    Box(
        modifier = modifier
            .height(Sizes.Indicator.Badge)
            .background(background, BadgeShape)
            .then(
                if (variant == BadgeVariant.Outline) {
                    Modifier.border(Sizes.Stroke.Thin, colors.outlineVariant, BadgeShape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = Spacing.XSPlus),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedLabel(
            text = text,
            style = TextStyle(
                color = content,
                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                fontSize = TextSize.XXS,
                fontWeight = TextWeight.Semibold,
                letterSpacing = Tracking.Wide,
            ),
        )
    }
}
