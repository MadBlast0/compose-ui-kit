package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes

enum class DownloadState { Idle, Downloading, Done }

private val LargeIconSize = Sizes.Icon.LG
private val ArrowSize = Sizes.Icon.XL
private const val DONE_START_SCALE = MotionScale.Pop

/** The download control on a list: an arrow, then a ring, then a check that pops in. */
@Composable
fun DownloadIconButton(
    state: DownloadState,
    progress: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(contentDescription, onClick, modifier) { DownloadStateIcon(state, progress) }
}

/** What a download's control shows: an arrow, then a ring filling as it saves, then a check that pops in. */
@Composable
fun DownloadStateIcon(
    state: DownloadState,
    progress: Float,
    modifier: Modifier = Modifier,
    /** The ring's and the check's size. */
    size: Dp = LargeIconSize,
    arrowSize: Dp = ArrowSize,
) {
    AnimatedContent(
        targetState = state,
        modifier = modifier,
        transitionSpec = {
            val enter = if (targetState == DownloadState.Done) {
                fadeIn(tween(Duration.Short)) + scaleIn(Motion.Pop.spec(), initialScale = DONE_START_SCALE)
            } else {
                fadeIn(tween(Duration.Short))
            }
            enter togetherWith fadeOut(tween(Duration.Short))
        },
        contentAlignment = Alignment.Center,
        label = "downloadIcon",
    ) { current ->
        when (current) {
            DownloadState.Idle -> Icon(Icons.Download, contentDescription = null, size = arrowSize)
            DownloadState.Downloading -> RingProgress(progress, size = size)
            DownloadState.Done -> TickDisc(MaterialTheme.colorScheme.onSurface, size = size)
        }
    }
}

/** A filled disc with a tick cut into it, for something that is done or picked. */
@Composable
fun TickDisc(color: Color, modifier: Modifier = Modifier, size: Dp = Sizes.Icon.LG) {
    Box(
        modifier.size(size).clip(AppCorners.Circle).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Tick,
            contentDescription = null,
            size = size * TICK_FRACTION,
            tint = MaterialTheme.colorScheme.surface,
        )
    }
}

private const val TICK_FRACTION = 0.68f
