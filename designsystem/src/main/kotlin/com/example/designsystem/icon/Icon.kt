package com.example.designsystem.icon

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.example.designsystem.theme.Sizes

/** The only composable screens use to draw an icon. */
@Composable
fun Icon(
    icon: IconAsset,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = Sizes.Icon.XL,
    tint: Color = LocalContentColor.current,
    bold: Boolean = false,
) {
    MaterialIcon(
        imageVector = when {
            filled -> icon.filled
            bold -> icon.bold
            else -> icon.outline
        },
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}
