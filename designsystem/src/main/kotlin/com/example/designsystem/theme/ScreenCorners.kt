package com.example.designsystem.theme

import android.view.RoundedCorner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp

/**
 * The radius of this display's corners, or 0 when the device does not report one.
 *
 * Only for surfaces that reach the screen's edge. Android reports this from version 12.
 */
@Composable
fun rememberScreenCorner(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    return remember(view, density, configuration.screenWidthDp, configuration.screenHeightDp) {
        val radius = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
        with(density) { radius.toDp() }
    }
}
