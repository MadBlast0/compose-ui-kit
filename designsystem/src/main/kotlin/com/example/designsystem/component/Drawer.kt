package com.example.designsystem.component

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.min
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes

enum class DrawerSide { Start, End }

private const val WIDTH_FRACTION = 0.88f

/** A full-height side panel. Let go past halfway, or flicked shut, it closes. */
@Composable
fun Drawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    side: DrawerSide = DrawerSide.End,
    content: @Composable (dismiss: () -> Unit) -> Unit,
) {
    val atEnd = side == DrawerSide.End
    ModalPanel(
        visible = visible,
        onDismiss = onDismiss,
        edge = if (atEnd) PanelEdge.End else PanelEdge.Start,
        alignment = if (atEnd) Alignment.CenterEnd else Alignment.CenterStart,
        shape = if (atEnd) {
            AppCorners.Sheets.DrawerFromEnd
        } else {
            AppCorners.Sheets.DrawerFromStart
        },
        panelModifier = { maxWidth, _ ->
            Modifier
                .width(min(maxWidth * WIDTH_FRACTION, Sizes.Layout.DrawerMaxWidth))
                .fillMaxHeight()
        },
        content = content,
    )
}
