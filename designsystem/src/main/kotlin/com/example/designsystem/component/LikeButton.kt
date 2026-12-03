package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLE_COUNT = 10
private const val BURST_MILLIS = Duration.Long
private const val MIN_DISTANCE_DP = 26f
private const val DISTANCE_RANGE_DP = 10f
private const val POP_START_SCALE = MotionScale.Pop
private const val PARTICLE_END_SCALE = 0.2f
private val ParticleRadius = Sizes.Indicator.Particle

/** A heart toggle. Liking pops the heart and releases a burst of particles. */
@Composable
fun LikeButton(
    liked: Boolean,
    onLikedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.Control.Default,
    iconSize: Dp = Sizes.Icon.XL,
    enabled: Boolean = true,
) {
    val color = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val particleColor = MaterialTheme.colorScheme.primary
    val coroutineScope = rememberCoroutineScope()
    val pop = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    var distances by remember { mutableStateOf(FloatArray(PARTICLE_COUNT)) }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .toggleable(
                value = liked,
                enabled = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Checkbox,
                onValueChange = { next ->
                    onLikedChange(next)
                    coroutineScope.launch {
                        pop.snapTo(POP_START_SCALE)
                        pop.animateTo(1f, Motion.LikeBurst.spec())
                    }
                    if (next) {
                        distances =
                            FloatArray(PARTICLE_COUNT) { MIN_DISTANCE_DP + Random.nextFloat() * DISTANCE_RANGE_DP }
                        coroutineScope.launch {
                            burst.snapTo(0f)
                            burst.animateTo(1f, tween(BURST_MILLIS, easing = Ease.Out))
                        }
                    }
                },
            )
            .drawBehind {
                val progress = burst.value
                if (progress >= 1f) return@drawBehind
                distances.forEachIndexed { index, distance ->
                    val angle = index.toFloat() / PARTICLE_COUNT * 2f * PI.toFloat()
                    val travel = distance.dp.toPx() * progress
                    drawCircle(
                        color = particleColor.copy(alpha = 1f - progress),
                        radius = ParticleRadius.toPx() * (1f - (1f - PARTICLE_END_SCALE) * progress),
                        center = center + Offset(cos(angle) * travel, sin(angle) * travel),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon = Icons.Like,
            contentDescription = null,
            filled = liked,
            size = iconSize,
            tint = color,
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        )
    }
}
