package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.menuSource
import com.example.designsystem.material.over
import com.example.designsystem.material.rememberMenuSource
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight

/**
 * A field that opens a menu of options. The menu matches the field's width and the value animates as it changes.
 * Give it a [material] to float it over a recorded page.
 */
@Composable
fun Select(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var fieldWidth by remember { mutableStateOf(Sizes.Layout.MenuMinWidth) }
    val rotation by animateFloatAsState(if (expanded) 270f else 90f, Motion.Snappy.spec(), label = "selectChevron")
    val value = selected?.let(options::getOrNull)
    val opener = rememberMenuSource()

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.XSPlus)) {
        label?.let { Text(it, color = colors.onSurface, fontSize = TextSize.MD, fontWeight = TextWeight.Medium) }
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Sizes.Control.LG)
                    .onSizeChanged { fieldWidth = with(density) { it.width.toDp() } - Spacing.XXL }
                    // The menu grows out of the field: in glass out of its glass, otherwise out of all of it.
                    .then(if (shown.isNone) Modifier.menuSource(opener) else Modifier)
                    .material(AppCorners.Inputs.DropdownField, shown.fill(colors.background), shown)
                    .then(if (shown.isNone) Modifier else Modifier.menuSource(opener, shown))
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .padding(horizontal = Spacing.MD),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    AnimatedLabel(
                        text = value ?: placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (value != null) colors.onSurface else colors.onSurfaceVariant,
                            fontSize = TextSize.LG,
                        ),
                        animateSize = false,
                    )
                }
                Icon(
                    icon = Icons.Chevron,
                    contentDescription = null,
                    size = Sizes.Icon.MD,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = rotation },
                )
            }
            DropdownMenu(expanded, { expanded = false }, minWidth = fieldWidth, source = opener) {
                options.forEachIndexed { index, option ->
                    DropdownItem(
                        text = option,
                        onClick = {
                            onSelect(index)
                            expanded = false
                        },
                        checked = index == selected,
                    )
                }
            }
        }
    }
}
