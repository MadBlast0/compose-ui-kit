package com.example.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.designsystem.icon.Icons

/** Shown when content could not load. An error is never presented as an empty list. */
@Composable
fun ErrorState(
    title: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    EmptyState(
        icon = Icons.Alert,
        title = title,
        modifier = modifier,
        description = description,
        actionLabel = retryLabel,
        onAction = onRetry,
    )
}
