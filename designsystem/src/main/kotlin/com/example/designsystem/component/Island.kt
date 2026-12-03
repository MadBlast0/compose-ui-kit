package com.example.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.TonedInk
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.rememberBackdropTone
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity

internal const val ISLAND_ALPHA = Opacity.Near

/**
 * The floating surface behind pills and other floating bars: glass in [material], or nearly opaque with none or with
 * nothing recorded behind it. In glass, its content takes the ink that reads on what shows through.
 */
@Composable
fun Island(
    modifier: Modifier = Modifier,
    shape: Shape = AppCorners.Navigation.FloatingNavBar,
    material: Material = LocalMaterial.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val shown = material.over()
    val fill = if (shown.isNone) surface.copy(alpha = ISLAND_ALPHA) else shown.fill(surface)
    val tone = if (shown.isNone) null else rememberBackdropTone()
    Box(modifier.material(shape, fill, shown, tone = tone)) {
        val box = this
        TonedInk(tone) { box.content() }
    }
}
