package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight

enum class AvatarSize(internal val diameter: Dp, internal val fontSize: TextUnit) {
    Small(Sizes.Avatar.SM, TextSize.XS),
    Medium(Sizes.Avatar.MD, TextSize.SM),
    Large(Sizes.Avatar.LG, TextSize.LG),
}

/** Initials in a circle. The online dot pops in and out. */
@Composable
fun Avatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.Medium,
    primary: Boolean = false,
    online: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    // The dot is a sibling of the circle, not a child: a border draws over its own children, and the circle's ring
    // used to cut across the dot. It sits on the circle's edge at the 45° point, as presence dots do.
    Box(modifier.size(size.diameter)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(if (primary) colors.primary else colors.secondaryContainer, AppCorners.Circle)
                .border(Sizes.Stroke.Medium, colors.background, AppCorners.Circle),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedLabel(
                text = initials,
                style = TextStyle(
                    color = if (primary) colors.onPrimary else colors.onSecondaryContainer,
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                    fontSize = size.fontSize,
                    fontWeight = TextWeight.Semibold,
                ),
            )
        }
        val dot = Sizes.Avatar.StatusDot
        val at = size.diameter * DOT_ALONG - dot / 2
        AnimatedVisibility(
            visible = online,
            modifier = Modifier.offset(at, at),
            enter = scaleIn(Motion.Pop.spec()),
            exit = scaleOut(Motion.Snappy.spec()) + fadeOut(tween(Duration.Short)),
        ) {
            Box(
                Modifier
                    .size(dot)
                    .border(Sizes.Stroke.Medium, colors.background, AppCorners.Circle)
                    .padding(Sizes.Stroke.Medium)
                    .background(AppTheme.colors.success, AppCorners.Circle),
            )
        }
    }
}

/** Where the dot's centre sits across the circle: on its edge, 45° down from the right. (1 + cos 45°) / 2. */
private const val DOT_ALONG = 0.8536f

/** Overlapping avatars. Past [max] the rest collapse into a count that rolls as it changes. */
@Composable
fun AvatarGroup(
    initials: List<String>,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.Medium,
    max: Int = Int.MAX_VALUE,
) {
    val overflow = (initials.size - max).coerceAtLeast(0)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        initials.take(max).forEach { value -> Avatar(value, size = size) }
        if (overflow > 0) Avatar("+$overflow", size = size)
    }
}
