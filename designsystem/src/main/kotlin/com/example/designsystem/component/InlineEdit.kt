package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Spacing

/**
 * A name that becomes a field when tapped, without moving: the same words in the same place, now with a soft fill and
 * all of them selected. Done or leaving the field saves; an empty name is refused and the old one comes back.
 */
@Composable
fun InlineEdit(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    editLabel: String = "Rename",
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    var editing by remember { mutableStateOf(false) }
    var field by remember(value) { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    val focus = remember { FocusRequester() }
    val fill by animateColorAsState(if (editing) colors.surfaceVariant else Color.Transparent, Motion.fade(Duration.Short), label = "inlineFill")
    LaunchedEffect(editing) {
        if (editing) {
            field = TextFieldValue(value, TextRange(0, value.length))
            focus.requestFocus()
        }
    }

    fun save() {
        if (!editing) return
        editing = false
        val next = field.text.trim()
        if (next.isEmpty()) {
            haptics.reject()
            field = TextFieldValue(value)
        } else if (next != value) {
            haptics.confirm()
            onValueChange(next)
        }
    }

    Box(
        modifier
            .width(IntrinsicSize.Max)
            .background(fill, AppCorners.Inputs.TextField)
            .then(
                if (editing) {
                    Modifier
                } else {
                    Modifier
                        .pressable(onClick = { editing = true }, role = Role.Button, pressedScale = MotionScale.PressLight)
                        .semantics { onClick(label = editLabel) { editing = true; true } }
                },
            )
            .padding(horizontal = Spacing.SM, vertical = Spacing.XS),
    ) {
        BasicTextField(
            value = if (editing) field else TextFieldValue(value),
            onValueChange = { field = it },
            enabled = editing,
            readOnly = !editing,
            singleLine = true,
            textStyle = style.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier
                .focusRequester(focus)
                .onFocusChanged { if (!it.isFocused) save() },
        )
    }
}
