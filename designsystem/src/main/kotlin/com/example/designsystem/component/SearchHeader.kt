package com.example.designsystem.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.LocalMaterialFields
import com.example.designsystem.material.MaterialSurface
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import kotlinx.coroutines.delay

private val SearchButtonSize = Sizes.TouchTarget.Comfortable
private val SearchFieldHeight = Sizes.Control.XL
private val TitleSlide = Spacing.XXXL
private const val FOCUS_DELAY_MILLIS = Hold.Instant
private const val CLOSE_APPEARS_AT = 0.55f
private const val CLOSE_START_SCALE = MotionScale.Collapsed
private const val CLOSE_TURN = -90f

// The title is gone by the time the field has covered a third of the row.
private const val TITLE_FADE_RATE = 3f

/**
 * A page title with a round search button at its end. Tapping it stretches the button to the left into the field, as
 * one shape: the magnifier rides along at the field's left edge, the title slides away, and a cross grows in at the
 * right end.
 *
 * The cross is the only way out, so there is no Cancel button and no second clear button. With text it clears the
 * text and keeps the keyboard up. With no text it closes search. The caller handles Back.
 *
 * [trailing] is any other button the title row keeps after the search button, [trailingWidth] wide, such as
 * a "new item" button. It fades out as the field takes the whole row. Closing the field, or leaving the page,
 * puts the keyboard away.
 */
@Composable
fun SearchHeader(
    title: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    searchLabel: String,
    clearLabel: String,
    closeLabel: String,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    onSearch: (() -> Unit)? = null,
    onFocused: () -> Unit = {},
    loading: Boolean = false,
    trailingWidth: Dp = Spacing.None,
    trailing: (@Composable () -> Unit)? = null,
    titleModifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = Motion.Expand.spec(),
        label = "searchOpen",
    )
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(FOCUS_DELAY_MILLIS)
            focusRequester.requestFocus()
        } else {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val fill by animateColorAsState(
        if (focused) colors.surfaceVariant else colors.secondaryContainer,
        Motion.fade(Duration.Standard),
        label = "searchFill",
    )
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface, fontSize = TextSize.XL)
    BoxWithConstraints(modifier.fillMaxWidth().height(SearchFieldHeight)) {
        // The spring overshoots, and a width may never pass the room there is.
        val open = progress.coerceIn(0f, 1f)
        // Room kept for the trailing buttons, which the field takes over as it opens.
        val reserve = trailingWidth * (1f - open)
        if (trailing != null && open < 1f) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(trailingWidth)
                    .graphicsLayer { alpha = (1f - open * TITLE_FADE_RATE).coerceIn(0f, 1f) },
                contentAlignment = Alignment.CenterEnd,
            ) {
                trailing()
            }
        }
        if (open < 1f) {
            Text(
                text = title,
                style = titleStyle,
                color = colors.onBackground,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(end = SearchButtonSize + Spacing.SM + trailingWidth)
                    .then(titleModifier)
                    .graphicsLayer {
                        alpha = (1f - open * TITLE_FADE_RATE).coerceIn(0f, 1f)
                        translationX = -TitleSlide.toPx() * open
                    },
            )
        }
        val fieldWidth = SearchButtonSize + (maxWidth - SearchButtonSize) * open
        // Floating over a page the field takes the material, sampling what scrolls under the header. It grows in
        // with the field, as the fill does.
        val floating = LocalMaterialFields.current
        if (floating && open > 0f) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = reserve)
                    .width(fieldWidth)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = open },
            ) {
                MaterialSurface(AppCorners.Circle, Modifier.matchParentSize()) {}
            }
        }
        Row(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = reserve)
                .width(fieldWidth)
                .fillMaxHeight()
                .clip(AppCorners.Circle)
                // Closed, it is a plain icon like the buttons beside it; the field's fill grows in as it opens.
                .then(if (floating) Modifier else Modifier.background(fill.copy(alpha = fill.alpha * open)))
                .then(
                    if (expanded) {
                        Modifier
                    } else {
                        Modifier
                            .pressable(onExpand, pressedScale = 0.9f)
                            .semantics { contentDescription = searchLabel }
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Crossfade(loading, animationSpec = Motion.fade(Duration.Short), label = "searchLeading") {
                Box(Modifier.size(SearchButtonSize), contentAlignment = Alignment.Center) {
                    if (it) {
                        Spinner(color = colors.onSurfaceVariant, size = Sizes.Icon.MD)
                    } else {
                        Icon(Icons.Search, contentDescription = null, size = Sizes.Icon.LG, tint = colors.onSurface)
                    }
                }
            }
            if (open > 0f) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = (open * 2f - 0.5f).coerceIn(0f, 1f) }
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.hasFocus) onFocused() },
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                Text(
                                    placeholder,
                                    style = textStyle.copy(color = colors.onSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            field()
                        }
                    },
                )
                Box(
                    Modifier
                        .size(SearchButtonSize)
                        .graphicsLayer {
                            val shown = ((open - CLOSE_APPEARS_AT) / (1f - CLOSE_APPEARS_AT)).coerceIn(0f, 1f)
                            alpha = shown
                            scaleX = CLOSE_START_SCALE + (1f - CLOSE_START_SCALE) * shown
                            scaleY = scaleX
                            rotationZ = CLOSE_TURN * (1f - shown)
                        }
                        .clip(AppCorners.Circle)
                        .pressable(
                            onClick = {
                                if (value.isNotEmpty()) {
                                    onValueChange("")
                                    focusRequester.requestFocus()
                                } else {
                                    onClose()
                                }
                            },
                            pressedScale = 0.9f,
                        )
                        .semantics { contentDescription = if (value.isNotEmpty()) clearLabel else closeLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Close, contentDescription = null, size = Sizes.Icon.Default, tint = colors.onSurface)
                }
            }
        }
    }
}
