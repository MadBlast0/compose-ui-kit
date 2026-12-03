package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.delay

/**
 * A search button that grows into a field. Tapped, the capsule widens to fill its row on a spring, the field takes
 * focus, and a close button fades in at its end; closed, it draws back into the icon and the query is cleared.
 */
@Composable
fun ExpandingSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    openLabel: String = "Search",
    closeLabel: String = "Close search",
    onSearch: (String) -> Unit = {},
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            delay(Hold.Instant)
            focus.requestFocus()
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        val closedWidth = Sizes.Control.LG
        val width by animateDpAsState(if (open) maxWidth else closedWidth, Motion.ShapeMorph.spec(), label = "searchWidth")
        Row(
            Modifier
                .width(width)
                .height(Sizes.Control.LG)
                .material(AppCorners.Capsule, shown.fill(colors.secondaryContainer), shown),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(Sizes.Control.LG)
                    .pressable(onClick = { if (!open) open = true else onSearch(query) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Search, contentDescription = if (open) null else openLabel, size = Sizes.Icon.Default, tint = colors.onSurface)
            }
            AnimatedVisibility(
                visible = open,
                modifier = Modifier.weight(1f),
                enter = fadeIn(Motion.fadeAfter(Duration.Short, Duration.Short)) + expandHorizontally(Motion.ShapeMorph.spec()),
                exit = fadeOut(Motion.fade(Duration.Instant)) + shrinkHorizontally(Motion.ShapeMorph.spec()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                        modifier = Modifier.weight(1f).focusRequester(focus),
                        decorationBox = { field ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
                                }
                                field()
                            }
                        },
                    )
                    IconButton(
                        Icons.Close,
                        closeLabel,
                        {
                            onQueryChange("")
                            focusManager.clearFocus()
                            open = false
                        },
                        size = Sizes.Control.LG,
                        iconSize = Sizes.Icon.MD,
                    )
                }
            }
        }
    }
}

