package com.example.designsystem.motion

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * Whether the person asked for less motion: Android's "Remove animations", which sets the animator duration scale to 0.
 *
 * Timed animations and springs already finish at once then, since Compose follows that scale. What the scale cannot
 * reach is motion driven by a finger or by a loop: an elastic stretch past a track's end, a sway, a shimmer that runs
 * for ever, a counter rolling its digits. Components read this and keep only the end state, or a plain fade.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Whether motion should be reduced here. See [LocalReducedMotion]. */
val reducedMotion: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalReducedMotion.current

/** The system's reduced-motion setting, kept current while it is shown. */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var reduced by remember { mutableStateOf(readReduced(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readReduced(resolver)
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

private fun readReduced(resolver: android.content.ContentResolver): Boolean =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** [spec], or an instant change when motion is reduced. */
@Composable
@ReadOnlyComposable
fun <T> motionOrSnap(spec: AnimationSpec<T>): AnimationSpec<T> = if (reducedMotion) snap() else spec
