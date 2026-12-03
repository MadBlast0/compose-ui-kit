package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.menuSource
import com.example.designsystem.material.rememberMenuSource
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/**
 * A main action joined to a chevron that opens a menu of close alternatives. Each half presses on its own; a hairline
 * divides them; the chevron turns over while the menu is open, and the menu grows out of the button.
 */
@Composable
fun SplitButton(
    text: String,
    onClick: () -> Unit,
    menuLabel: String,
    modifier: Modifier = Modifier,
    icon: IconAsset? = null,
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, Motion.Snappy.spec(), label = "splitChevron")
    val source = rememberMenuSource()
    val ink = colors.onPrimary
    Box(modifier) {
        Row(
            Modifier
                .height(Sizes.Control.LG)
                .menuSource(source)
                .background(colors.primary, AppCorners.Capsule),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContentRow(
                firstLine = MaterialTheme.typography.labelLarge,
                fill = false,
                modifier = Modifier
                    .fillMaxHeight()
                    .pressable(onClick = onClick)
                    .padding(start = Spacing.LG, end = Spacing.MD),
                leading = icon?.let { { Icon(it, contentDescription = null, size = Sizes.Icon.MD, tint = ink) } },
                spacing = Spacing.XSPlus,
            ) {
                androidx.compose.material3.Text(
                    text,
                    color = ink,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = TextWeight.Medium,
                    maxLines = 1,
                )
            }
            Box(Modifier.width(Sizes.Stroke.Thin).height(Sizes.Icon.Default).background(ink.copy(alpha = DIVIDER_ALPHA)))
            Box(
                Modifier
                    .fillMaxHeight()
                    .semantics { contentDescription = menuLabel }
                    .pressable(onClick = { open = true }, role = Role.DropdownList)
                    .padding(start = Spacing.SM, end = Spacing.MD),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Chevron,
                    contentDescription = null,
                    size = Sizes.Icon.MD,
                    tint = ink,
                    modifier = Modifier.graphicsLayer { rotationZ = 90f + turn },
                )
            }
        }
        DropdownMenu(open, { open = false }, alignEnd = true, source = source) { menu { open = false } }
    }
}

private const val DIVIDER_ALPHA = 0.35f
