package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.MenuSource
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

private val ItemShape = AppCorners.Menus.DropdownItem

/**
 * A menu anchored to the composable that contains it. Fill it with [DropdownItem] and [DropdownDivider].
 *
 * It grows out of that control as one liquid shape, its rows coming into focus as it lands, and draws back into the
 * control when closed. Pass the control's [source] (see [com.example.designsystem.material.menuSource]) so its own
 * drawing flows into the menu and back.
 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    alignEnd: Boolean = false,
    minWidth: Dp = Sizes.Layout.MenuMinWidth,
    source: MenuSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnchoredPanel(
        expanded = expanded,
        onDismiss = onDismiss,
        alignEnd = alignEnd,
        shape = AppCorners.Menus.Dropdown,
        minWidth = minWidth,
        padding = Spacing.XSPlus,
        source = source,
        content = content,
    )
}

/**
 * One option of a [DropdownMenu]: [text] with an optional [icon] at [iconPosition], either end, and a tick when
 * [checked]. A [destructive] option is in the danger colour. Icon, tick and words stay lined up wherever the icon is.
 */
@Composable
fun DropdownItem(
    text: String,
    onClick: () -> Unit,
    icon: IconAsset? = null,
    destructive: Boolean = false,
    checked: Boolean = false,
    iconPosition: IconPosition = IconPosition.Start,
) {
    val color = if (destructive) AppTheme.colors.danger else MaterialTheme.colorScheme.onSurface
    val style = MaterialTheme.typography.bodyMedium
    val mark: (@Composable () -> Unit)? = icon?.let { { Icon(it, contentDescription = null, size = Sizes.Icon.MD, tint = color) } }
    val tick: (@Composable () -> Unit)? = if (checked) {
        { Icon(Icons.Tick, contentDescription = null, size = Sizes.Icon.SM, tint = color) }
    } else {
        null
    }
    val atEnd = iconPosition == IconPosition.End
    ContentRow(
        firstLine = style,
        modifier = Modifier
            .menuRowAlpha(LocalMenuHost.current)
            .fillMaxWidth()
            .heightIn(min = Sizes.Control.LG)
            .highlightOnPress(ItemShape, onClick)
            .padding(horizontal = Spacing.SMPlus, vertical = Spacing.SM),
        // A tick goes before the words when the icon takes the end, so the two never share a side.
        leading = if (atEnd) tick else mark,
        trailing = if (atEnd) mark else tick,
        spacing = Spacing.SMPlus,
    ) {
        Text(text = text, color = color, style = style, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun DropdownDivider() {
    Box(
        Modifier
            .menuRowAlpha(LocalMenuHost.current)
            .padding(vertical = Spacing.XSPlus)
            .fillMaxWidth()
            .height(Sizes.Stroke.Thin)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}
