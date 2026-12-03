package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.designsystem.motion.AlertMotion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import com.example.designsystem.theme.Tracking

private const val WIDTH_FRACTION = 0.86f

// How dark the page behind an alert is: deeper in a dark theme, where a light dim would not read.
private const val DIM_DARK = 0.2f
private const val DIM_LIGHT = 0.08f
private const val DARK_LUMINANCE = 0.5f

/**
 * An alert over the page. It arrives from a little larger than its size, settling in as it fades up and the page
 * dims, and leaves by fading only (see [AlertMotion]). Turned back halfway, it carries on from where it is.
 */
@Composable
fun Dialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val scale = remember { Animatable(AlertMotion.InitialScale) }
    val opacity = remember { Animatable(0f) }
    val dimming = remember { Animatable(0f) }
    var presented by remember { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible) {
            if (!presented) {
                scale.snapTo(AlertMotion.InitialScale)
                opacity.snapTo(0f)
                dimming.snapTo(0f)
                presented = true
            }
            AlertMotion.animate(true, scale, opacity, dimming)
        } else if (presented) {
            AlertMotion.animate(false, scale, opacity, dimming)
            presented = false
        }
    }
    if (!presented) return

    val colors = MaterialTheme.colorScheme
    val dim = if (colors.background.luminance() < DARK_LUMINANCE) DIM_DARK else DIM_LIGHT
    val scrim = AppTheme.colors.scrim
    val noInteraction = remember { MutableInteractionSource() }
    PlatformDialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            // The alert moves itself; the window must not fade in on top of that.
            window?.setWindowAnimations(0)
        }
        // Drawn like the sheets, from the same setting, so every pop-up over the page looks alike.
        val fill = sheetLook(window, colors.surfaceContainerHigh)
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = dimming.value }
                    .background(scrim.copy(alpha = dim))
                    .clickable(noInteraction, indication = null, onClick = onDismiss),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    // The whole viewport scales and fades, so the panel's shadow stays inside what fades.
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = opacity.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                val panelWidth = min(maxWidth * WIDTH_FRACTION, Sizes.Layout.DialogMaxWidth)
                Column(
                    modifier = modifier
                        .then(if (visible) Modifier else Modifier.clearAndSetSemantics {})
                        .width(panelWidth)
                        .shadow(Sizes.Elevation.XL, AppCorners.Sheets.AlertDialog)
                        .background(fill, AppCorners.Sheets.AlertDialog)
                        .clickable(noInteraction, indication = null) {}
                        .padding(Spacing.XL),
                    verticalArrangement = Arrangement.spacedBy(Spacing.SMPlus),
                ) {
                    // Title and description changes rise in out of a soft blur rather than swapping.
                    AnimatedLabel(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.onSurface,
                            fontSize = TextSize.XXL,
                            fontWeight = TextWeight.Semibold,
                            letterSpacing = Tracking.Snug,
                        ),
                        maxLines = Int.MAX_VALUE,
                        alignment = Alignment.TopStart,
                    )
                    description?.let {
                        AnimatedLabel(
                            it,
                            MaterialTheme.typography.bodyMedium.copy(color = colors.onSurfaceVariant),
                            maxLines = Int.MAX_VALUE,
                            alignment = Alignment.TopStart,
                        )
                    }
                    content()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.SM, Alignment.End),
                        content = actions,
                    )
                }
            }
        }
    }
}
