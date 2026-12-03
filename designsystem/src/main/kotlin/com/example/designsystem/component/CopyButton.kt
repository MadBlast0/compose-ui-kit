package com.example.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.designsystem.icon.IconSwap
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.delay

/**
 * Copies [value] to the clipboard. The icon turns into a tick in the success colour with a confirming haptic, and
 * turns back after a moment.
 */
@Suppress("DEPRECATION")
@Composable
fun CopyButton(
    value: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onCopied: () -> Unit = {},
    material: Material = Material.None,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = rememberHaptics()
    var copied by remember { mutableStateOf(0) }
    LaunchedEffect(copied) {
        if (copied > 0) {
            delay(Hold.Brief)
            copied = 0
        }
    }
    IconButton(
        contentDescription = contentDescription,
        onClick = {
            clipboard.setText(AnnotatedString(value))
            haptics.confirm()
            copied++
            onCopied()
        },
        modifier = modifier,
        size = Sizes.Control.Default,
        material = material,
    ) {
        IconSwap(
            if (copied > 0) Icons.Tick else Icons.Copy,
            contentDescription = null,
            size = Sizes.Icon.Default,
            tint = if (copied > 0) AppTheme.colors.success else MaterialTheme.colorScheme.onSurface,
        )
    }
}
