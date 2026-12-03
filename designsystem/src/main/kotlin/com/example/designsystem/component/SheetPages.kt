package com.example.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/** A new page comes in from this far across, as a share of the sheet's width; going back runs the other way. */
private const val PAGE_TRAVEL = 0.25f

/**
 * The pages of one sheet, so an option opens in the same sheet instead of a second sheet over it. [root] is the first
 * page; [push] opens another on top, [pop] goes back one. Remembered with the sheet's content, so a sheet that closes
 * opens on its first page again.
 */
@Stable
class SheetNavigator<T : Any> internal constructor(root: T) {
    private val stack = mutableStateListOf(root)

    /** The page showing. */
    val current: T get() = stack.last()

    /** How many pages are open over the first. */
    val depth: Int get() = stack.size - 1

    /** Set by the last change, so the pages slide the way it went. */
    internal var forward = true
        private set

    fun push(page: T) {
        forward = true
        stack.add(page)
    }

    /** Goes back one page; false when already on the first. */
    fun pop(): Boolean {
        if (stack.size == 1) return false
        forward = false
        stack.removeAt(stack.lastIndex)
        return true
    }
}

@Composable
fun <T : Any> rememberSheetNavigator(root: T): SheetNavigator<T> = remember { SheetNavigator(root) }

/**
 * Shows [navigator]'s current page. A new page slides in from the side over the old one, which slides a little the
 * other way and fades; going back reverses it; the sheet's height eases to the new page's. The back gesture goes back
 * a page before it closes the sheet. Pages can hold pages of their own: the innermost open one goes back first.
 */
@Composable
fun <T : Any> SheetPages(
    navigator: SheetNavigator<T>,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    BackHandler(enabled = navigator.depth > 0) { navigator.pop() }
    AnimatedContent(
        targetState = navigator.current,
        modifier = modifier,
        transitionSpec = {
            val sign = if (navigator.forward) 1 else -1
            (
                slideInHorizontally(Motion.Pane.spec()) { (it * PAGE_TRAVEL * sign).toInt() } +
                    fadeIn(Motion.fade(Duration.Standard))
                ) togetherWith (
                slideOutHorizontally(Motion.Pane.spec()) { (-it * PAGE_TRAVEL * sign).toInt() } +
                    fadeOut(Motion.fade(Duration.Short))
                ) using SizeTransform(clip = false) { _, _ -> Motion.Pane.spec<IntSize>() }
        },
        label = "sheetPages",
    ) { page ->
        Column(Modifier.fillMaxWidth()) { content(page) }
    }
}

/**
 * The top of a page within a sheet: back (when [onBack] is given), the page's [title] and anything [trailing], such as
 * a switch.
 */
@Composable
fun SheetPageHeader(
    title: String,
    onBack: (() -> Unit)?,
    backDescription: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(end = Spacing.XS, bottom = Spacing.XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(Icons.Back, backDescription, onBack)
            Spacer(Modifier.width(Spacing.XS))
        } else {
            Spacer(Modifier.width(Spacing.MD))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = TextWeight.Semibold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
    Spacer(Modifier.height(Spacing.XS))
}
