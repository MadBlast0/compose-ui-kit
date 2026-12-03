package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.LocalMaterialFields
import com.example.designsystem.material.Material
import com.example.designsystem.material.MaterialSurface
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight

private val SearchFieldHeight = Sizes.Control.XXL

/**
 * A text field. With `singleLine = false` it becomes a textarea. Give it a [material] to float it over a recorded
 * page.
 */
@Composable
fun Input(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: IconAsset? = null,
    trailing: (@Composable () -> Unit)? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val danger = AppTheme.colors.danger
    val shown = material.over()
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    // A soft filled shape that lifts a little while typing. Only an error draws an edge.
    val fill by animateColorAsState(
        shown.fill(if (focused) colors.surfaceVariant else colors.secondaryContainer),
        Motion.fade(Duration.Short),
        label = "inputFill",
    )
    val border by animateColorAsState(
        if (error != null) danger else Color.Transparent,
        Motion.fade(Duration.Short),
        label = "inputBorder",
    )
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface, fontSize = TextSize.LG)

    Column(modifier.alpha(if (enabled) 1f else DISABLED_ALPHA), verticalArrangement = Arrangement.spacedBy(Spacing.XSPlus)) {
        label?.let {
            Text(it, color = colors.onSurface, fontSize = TextSize.MD, fontWeight = TextWeight.Medium)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { field ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = Sizes.Control.LG)
                        .material(AppCorners.Inputs.TextField, fill, shown)
                        .border(Sizes.Stroke.Thin, border, AppCorners.Inputs.TextField)
                        .padding(horizontal = Spacing.MD, vertical = if (singleLine) Spacing.None else Spacing.SMPlus),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.SM),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                ) {
                    leadingIcon?.let { icon ->
                        Icon(icon, contentDescription = null, size = Sizes.Icon.MD, tint = colors.onSurfaceVariant)
                    }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = textStyle.copy(color = colors.onSurfaceVariant), maxLines = 1)
                        }
                        field()
                    }
                    trailing?.let {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Sizes.TouchTarget.Minimum, content = it)
                    }
                }
            },
        )
        // Keeps the last message on screen while the row collapses.
        var shownError by remember { mutableStateOf(error) }
        if (error != null) shownError = error
        AnimatedVisibility(
            visible = error != null,
            enter = expandVertically(Motion.Smooth.spec()) + fadeIn(),
            exit = shrinkVertically(Motion.Smooth.spec()) + fadeOut(),
        ) {
            AnimatedLabel(
                shownError.orEmpty(),
                TextStyle(color = danger, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, fontSize = TextSize.SM),
                maxLines = 2,
            )
        }
    }
}

/**
 * The app's search bar: one soft filled shape with the dock's corners and no outline.
 *
 * With [showCancel] a [cancelLabel] slides in beside it, for leaving search altogether. [modifier] goes on the whole
 * row, so a focus requester placed there reaches the text field.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    loading: Boolean = false,
    cancelLabel: String? = null,
    showCancel: Boolean = false,
    onCancel: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val fill by animateColorAsState(
        if (focused) colors.surfaceVariant else colors.secondaryContainer,
        Motion.fade(Duration.Standard),
        label = "searchFill",
    )
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface, fontSize = TextSize.XL)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
            interactionSource = interactionSource,
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                // Floating over a page the bar takes the material, sampling what scrolls under it. Elsewhere, such as
                // inside a sheet, it keeps its soft fill.
                val glass = LocalMaterialFields.current
                Box(contentAlignment = Alignment.CenterStart) {
                    if (glass) {
                        MaterialSurface(
                            AppCorners.Inputs.SearchBar,
                            Modifier.fillMaxWidth().height(SearchFieldHeight),
                            contentAlignment = Alignment.CenterStart,
                        ) {}
                    }
                    Row(
                        modifier = Modifier
                            .height(SearchFieldHeight)
                            .then(if (glass) Modifier else Modifier.background(fill, AppCorners.Inputs.SearchBar))
                            .padding(start = Spacing.LGPlus, end = Spacing.XSPlus),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.MD),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Crossfade(
                            loading,
                            animationSpec = Motion.fade(Duration.Short),
                            label = "searchLeading",
                        ) {
                            Box(Modifier.size(Sizes.Icon.LG), contentAlignment = Alignment.Center) {
                                if (it) {
                                    Spinner(color = colors.onSurfaceVariant, size = Sizes.Icon.MD)
                                } else {
                                    Icon(
                                        Icons.Search,
                                        contentDescription = null,
                                        size = Sizes.Icon.LG,
                                        tint = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                Text(placeholder, style = textStyle.copy(color = colors.onSurfaceVariant), maxLines = 1)
                            }
                            field()
                        }
                        // The slot stays reserved so the text area keeps its width as the button comes and goes.
                        SearchClearButton(value.isNotEmpty(), clearLabel) { onValueChange("") }
                    }
                }
            },
        )
        AnimatedVisibility(
            visible = showCancel && cancelLabel != null,
            enter = expandHorizontally(Motion.Expand.spec()) + fadeIn(Motion.fade(Duration.Medium)),
            exit = shrinkHorizontally(Motion.Expand.spec()) + fadeOut(Motion.fade(Duration.Short)),
        ) {
            Box(
                modifier = Modifier
                    .padding(start = Spacing.SM)
                    .height(SearchFieldHeight)
                    .clip(AppCorners.Inputs.SearchBar)
                    .background(colors.secondaryContainer)
                    .pressable(onCancel)
                    .padding(horizontal = Spacing.LGPlus),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cancelLabel.orEmpty(),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = TextWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SearchClearButton(visible: Boolean, label: String, onClear: () -> Unit) {
    Box(Modifier.size(Sizes.Control.Default), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(Motion.Snappy.spec(), initialScale = 0.8f) + fadeIn(),
            exit = scaleOut(Motion.Snappy.spec(), targetScale = 0.8f) + fadeOut(),
        ) {
            IconButton(Icons.Close, label, onClear, size = Sizes.Control.SM, iconSize = Sizes.Icon.MD)
        }
    }
}

/** One completion offered under a [SearchField]. */
@Composable
fun SearchSuggestion(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.Control.LG)
            .pressable(onClick, pressedScale = 0.98f),
        horizontalArrangement = Arrangement.spacedBy(Spacing.MD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Search, contentDescription = null, size = Sizes.Icon.MD, tint = colors.onSurfaceVariant)
        Text(
            text = text,
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
