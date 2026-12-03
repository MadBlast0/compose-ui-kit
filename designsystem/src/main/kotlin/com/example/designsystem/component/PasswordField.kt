package com.example.designsystem.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.designsystem.icon.IconSwap
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.theme.Sizes

/**
 * A field for a password, with an eye at its end that shows or hides what was typed; the eye morphs between open and
 * closed. [showLabel] and [hideLabel] describe the eye for screen readers.
 */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    error: String? = null,
    showLabel: String = "Show password",
    hideLabel: String = "Hide password",
    material: Material = Material.None,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    Input(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        error = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (revealed) VisualTransformation.None else PasswordVisualTransformation(),
        material = material,
        trailing = {
            IconButton(
                contentDescription = if (revealed) hideLabel else showLabel,
                onClick = { revealed = !revealed },
                size = Sizes.Control.SM,
            ) {
                IconSwap(
                    if (revealed) Icons.Hide else Icons.Show,
                    contentDescription = null,
                    size = Sizes.Icon.Default,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
