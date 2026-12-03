package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ConfirmStage { Idle, Asking, Working, Done }

/**
 * A destructive button that asks in place: tapped, it morphs into Cancel and a confirm button of its own colour;
 * confirmed, it shows a spinner while [onConfirm] runs, then the result with Undo, and settles back by itself.
 * Every step springs its width, so nothing around it jumps.
 */
@Composable
fun ConfirmMorph(
    text: String,
    confirmText: String,
    cancelText: String,
    doneText: String,
    onConfirm: suspend () -> Unit,
    modifier: Modifier = Modifier,
    icon: IconAsset = Icons.Trash,
    undoText: String? = null,
    onUndo: () -> Unit = {},
) {
    val danger = AppTheme.colors.danger
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(ConfirmStage.Idle) }
    LaunchedEffect(stage) {
        when (stage) {
            ConfirmStage.Asking -> {
                delay(Hold.Long)
                stage = ConfirmStage.Idle
            }
            ConfirmStage.Done -> {
                delay(Hold.Long)
                stage = ConfirmStage.Idle
            }
            else -> Unit
        }
    }
    val label = MaterialTheme.typography.labelLarge.copy(fontWeight = TextWeight.Medium)
    AnimatedContent(
        targetState = stage,
        modifier = modifier.height(Sizes.Control.LG),
        contentAlignment = Alignment.CenterStart,
        transitionSpec = {
            (fadeIn(Motion.fade(Duration.Short)) + scaleIn(Motion.Snappy.spec(), MotionScale.AppearSubtle)) togetherWith
                (fadeOut(Motion.fade(Duration.Instant)) + scaleOut(Motion.Snappy.spec(), MotionScale.AppearSubtle)) using
                SizeTransform(clip = false) { _, _ -> Motion.ShapeMorph.spec() }
        },
        label = "confirmMorph",
    ) { now ->
        when (now) {
            ConfirmStage.Idle -> Pill(danger.copy(alpha = SOFT_FILL), { haptics.longPress(); stage = ConfirmStage.Asking }) {
                Icon(icon, contentDescription = null, size = Sizes.Icon.MD, tint = danger)
                Text(text, style = label, color = danger, maxLines = 1)
            }
            ConfirmStage.Asking -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM)) {
                Pill(colors.secondaryContainer, { stage = ConfirmStage.Idle }) {
                    Text(cancelText, style = label, color = colors.onSurface, maxLines = 1)
                }
                Pill(danger, {
                    stage = ConfirmStage.Working
                    scope.launch {
                        onConfirm()
                        haptics.confirm()
                        stage = ConfirmStage.Done
                    }
                }) {
                    Text(confirmText, style = label, color = colors.background, maxLines = 1)
                }
            }
            ConfirmStage.Working -> Pill(danger, null) {
                Spinner(color = colors.background, size = Sizes.Icon.MD)
            }
            ConfirmStage.Done -> Pill(colors.secondaryContainer, null) {
                Icon(Icons.Tick, contentDescription = null, size = Sizes.Icon.MD, tint = AppTheme.colors.success)
                Text(doneText, style = label, color = colors.onSurface, maxLines = 1)
                if (undoText != null) {
                    Text(
                        undoText,
                        style = label,
                        color = colors.primary,
                        maxLines = 1,
                        modifier = Modifier.pressable(onClick = {
                            onUndo()
                            stage = ConfirmStage.Idle
                        }),
                    )
                }
            }
        }
    }
}

@Composable
private fun Pill(fill: Color, onClick: (() -> Unit)?, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxHeight()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .background(fill, AppCorners.Capsule)
            .padding(horizontal = Spacing.LG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.XSPlus),
    ) { content() }
}

private const val SOFT_FILL = 0.14f
