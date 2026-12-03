package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/**
 * Short values typed into a field become tags. Done or a comma adds the typed word; a tag pops in and its neighbours
 * make room; its × removes it as it shrinks away; Backspace in an empty field removes the last one. Duplicates are
 * refused with a haptic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagInput(
    tags: List<String>,
    onTagsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Add a tag",
    removeLabel: String = "Remove",
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    var draft by remember { mutableStateOf("") }

    fun add() {
        val word = draft.trim().trimEnd(',')
        if (word.isEmpty()) return
        if (tags.any { it.equals(word, ignoreCase = true) }) {
            haptics.reject()
            return
        }
        haptics.tick()
        onTagsChange(tags + word)
        draft = ""
    }

    FlowRow(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.Control.LG)
            .background(colors.secondaryContainer, AppCorners.Inputs.TextField)
            .animateContentSize(Motion.Soft.spec())
            .padding(horizontal = Spacing.SM, vertical = Spacing.XSPlus),
        horizontalArrangement = Arrangement.spacedBy(Spacing.XSPlus),
        verticalArrangement = Arrangement.spacedBy(Spacing.XSPlus),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        tags.forEach { tag ->
            key(tag) {
                val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                AnimatedVisibility(
                    visibleState = shown,
                    enter = scaleIn(Motion.Pop.spec(), MotionScale.Pop) + fadeIn(Motion.fade(Duration.Short)),
                    exit = scaleOut(Motion.Snappy.spec(), MotionScale.Pop) + fadeOut(Motion.fade(Duration.Instant)),
                ) {
                    Row(
                        Modifier
                            .height(Sizes.Control.XS)
                            .background(colors.background, AppCorners.Capsule)
                            .padding(start = Spacing.SMPlus, end = Spacing.XSPlus),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.XXS),
                    ) {
                        Text(tag, style = MaterialTheme.typography.labelLarge, color = colors.onSurface, fontWeight = TextWeight.Medium, maxLines = 1)
                        // A compact ×: the pill stays the height of its words, and the whole pill end is the target.
                        Box(
                            Modifier
                                .size(Sizes.Icon.Default)
                                .semantics { contentDescription = "$removeLabel $tag" }
                                .pressable(onClick = {
                                    haptics.tick()
                                    onTagsChange(tags - tag)
                                }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Close, contentDescription = null, size = Sizes.Icon.XS, tint = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        BasicTextField(
            value = draft,
            onValueChange = {
                if (it.endsWith(",")) {
                    draft = it
                    add()
                } else {
                    draft = it
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
            modifier = Modifier
                .widthIn(min = 96.dp)
                .weight(1f)
                .padding(horizontal = Spacing.XS)
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Backspace && draft.isEmpty() && tags.isNotEmpty()) {
                        onTagsChange(tags.dropLast(1))
                        true
                    } else {
                        false
                    }
                },
            decorationBox = { field ->
                if (draft.isEmpty() && tags.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
                }
                field()
            },
        )
    }
}

