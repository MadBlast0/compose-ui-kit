package com.example.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.designsystem.icon.IconSwap
import com.example.designsystem.component.pressable
import com.example.designsystem.component.PosterIcon
import com.example.designsystem.component.ContentRow
import com.example.designsystem.component.Accordion
import com.example.designsystem.component.ActionState
import com.example.designsystem.component.ActionTile
import com.example.designsystem.component.ActivityHeatmap
import com.example.designsystem.component.AdaptiveSlider
import com.example.designsystem.component.Alert
import com.example.designsystem.component.AlertVariant
import com.example.designsystem.component.AnimatedCounter
import com.example.designsystem.component.AnimatedLabel
import com.example.designsystem.component.Artwork
import com.example.designsystem.component.ArtworkPoster
import com.example.designsystem.component.Avatar
import com.example.designsystem.component.AvatarGroup
import com.example.designsystem.component.Badge
import com.example.designsystem.component.BadgeVariant
import com.example.designsystem.component.BarChart
import com.example.designsystem.component.BarDatum
import com.example.designsystem.component.BottomSheet
import com.example.designsystem.component.BottomSheetAction
import com.example.designsystem.component.BottomSheetTitle
import com.example.designsystem.component.BottomToolbar
import com.example.designsystem.component.Button
import com.example.designsystem.component.ButtonVariant
import com.example.designsystem.component.Card
import com.example.designsystem.component.Carousel
import com.example.designsystem.component.Checkbox
import com.example.designsystem.component.Chip
import com.example.designsystem.component.ChipGroup
import com.example.designsystem.component.ChoiceTile
import com.example.designsystem.component.ColorPicker
import com.example.designsystem.component.ContentSwap
import com.example.designsystem.component.ContextAction
import com.example.designsystem.component.ContextMenu
import com.example.designsystem.component.Dialog
import com.example.designsystem.component.DockBar
import com.example.designsystem.component.DonutChart
import com.example.designsystem.component.DonutDatum
import com.example.designsystem.component.DownloadIconButton
import com.example.designsystem.component.DownloadState
import com.example.designsystem.component.DownloadStateIcon
import com.example.designsystem.component.DragHandle
import com.example.designsystem.component.Drawer
import com.example.designsystem.component.DropdownDivider
import com.example.designsystem.component.DropdownItem
import com.example.designsystem.component.DropdownMenu
import com.example.designsystem.component.DropdownSubmenu
import com.example.designsystem.component.EmptyState
import com.example.designsystem.component.ErrorState
import com.example.designsystem.component.FitWidest
import com.example.designsystem.component.FloatingButtonGroup
import com.example.designsystem.component.FloatingButtonGroupAction
import com.example.designsystem.component.FloatingButtonGroupSeparator
import com.example.designsystem.component.FloatingButtonGroupVariant
import com.example.designsystem.component.HeatDay
import com.example.designsystem.component.HeroCard
import com.example.designsystem.component.HoldToConfirm
import com.example.designsystem.component.HorizontalScroller
import com.example.designsystem.component.IconButton
import com.example.designsystem.component.IconPosition
import com.example.designsystem.component.ImageCropper
import com.example.designsystem.component.ImageExtension
import com.example.designsystem.component.Input
import com.example.designsystem.component.Island
import com.example.designsystem.component.LikeButton
import com.example.designsystem.component.LoadingLine
import com.example.designsystem.component.LoadingSweep
import com.example.designsystem.component.Magnifier
import com.example.designsystem.component.MessageBubble
import com.example.designsystem.component.MetricCard
import com.example.designsystem.component.NavBar
import com.example.designsystem.component.NavBarItem
import com.example.designsystem.component.NavigationMorph
import com.example.designsystem.component.OverlayIconButton
import com.example.designsystem.component.PillToggle
import com.example.designsystem.component.Popover
import com.example.designsystem.component.PortraitChoice
import com.example.designsystem.component.RadioButton
import com.example.designsystem.component.RadioGroup
import com.example.designsystem.component.Reaction
import com.example.designsystem.component.ReorderableList
import com.example.designsystem.component.SearchField
import com.example.designsystem.component.SearchHeader
import com.example.designsystem.component.SearchSuggestion
import com.example.designsystem.component.SegmentedControl
import com.example.designsystem.component.Select
import com.example.designsystem.component.SettingsActionRow
import com.example.designsystem.component.SettingsChoiceRow
import com.example.designsystem.component.SettingsGroup
import com.example.designsystem.component.SettingsMenuRow
import com.example.designsystem.component.SettingsReveal
import com.example.designsystem.component.SettingsRow
import com.example.designsystem.component.SettingsSliderRow
import com.example.designsystem.component.ShareTarget
import com.example.designsystem.component.SheetPageHeader
import com.example.designsystem.component.SheetPages
import com.example.designsystem.component.Shelf
import com.example.designsystem.component.Sidebar
import com.example.designsystem.component.SidebarRow
import com.example.designsystem.component.SidebarSectionHeader
import com.example.designsystem.component.Skeleton
import com.example.designsystem.component.Slider
import com.example.designsystem.component.Spinner
import com.example.designsystem.component.SplitChip
import com.example.designsystem.component.StorageBar
import com.example.designsystem.component.StorageSlice
import com.example.designsystem.component.Story
import com.example.designsystem.component.SweepText
import com.example.designsystem.component.SwipeAction
import com.example.designsystem.component.SwipeActions
import com.example.designsystem.component.Switch
import com.example.designsystem.component.TickDisc
import com.example.designsystem.component.ToastState
import com.example.designsystem.component.ToggleIconButton
import com.example.designsystem.component.ToolbarAction
import com.example.designsystem.component.ToolbarGroup
import com.example.designsystem.component.ToolbarGroupStyle
import com.example.designsystem.component.Tooltip
import com.example.designsystem.component.TopBar
import com.example.designsystem.component.ViewAllCard
import com.example.designsystem.component.VolumeSlider
import com.example.designsystem.component.rememberSheetNavigator
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconMorph
import com.example.designsystem.icon.Icons
import com.example.designsystem.icon.PlayPauseMorph
import com.example.designsystem.material.BackdropScope
import com.example.designsystem.material.BlurEdge
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.MaterialSurface
import com.example.designsystem.material.ProgressiveBlur
import com.example.designsystem.material.menuSource
import com.example.designsystem.material.rememberMenuSource
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Spacing
import java.time.LocalDate

/** Every section of the catalog, in order. Every public component of the design system appears in one of them. */
private fun catalogSections(toasts: ToastState): List<Pair<String, @Composable () -> Unit>> = listOf(
    "Glass over a picture" to { GlassOverPicture() },
    "Toolbars" to { Toolbars() },
    "Navigation" to { NavigationDemo() },
    "Buttons" to { Buttons(toasts) },
    "More actions" to { MoreActions() },
    "Button groups" to { ButtonGroups(toasts) },
    "Selection" to { Selection() },
    "Toggles and ratings" to { TogglesAndRatings() },
    "Choice tiles" to { ChoiceTiles() },
    "Sliders" to { Sliders() },
    "Fields and search" to { Fields() },
    "More fields" to { MoreFields() },
    "Date and time" to { DateAndTime() },
    "Settings" to { SettingsDemo(toasts) },
    "Menus" to { Menus(toasts) },
    "Context menu and messages" to { Messages(toasts) },
    "Sheets, dialogs and drawers" to { Overlays(toasts) },
    "Feedback" to { Feedback() },
    "Progress and steps" to { ProgressAndSteps() },
    "Loading" to { Loading() },
    "Empty and error states" to { States(toasts) },
    "Cards and surfaces" to { Surfaces(toasts) },
    "Images" to { Images() },
    "Before and after" to { BeforeAndAfter() },
    "Card stack" to { CardStackDemo() },
    "People and badges" to { People() },
    "Data" to { Data() },
    "Charts and trends" to { ChartsAndTrends() },
    "Timeline" to { TimelineDemo() },
    "Lists" to { Lists(toasts) },
    "Rows that scroll sideways" to { Scrollers(toasts) },
    "Text and icons in motion" to { Motion() },
    "Text that changes" to { TextThatChanges() },
    "Icons" to { IconGallery() },
    "Story" to { StoryDemo() },
    "Magnifier" to { MagnifierDemo() },
    "Progressive blur" to { ProgressiveBlurDemo() },
)

fun LazyListScope.sections(toasts: ToastState) {
    catalogSections(toasts).forEach { (title, content) -> section(title) { content() } }
}

/** Where the section called [title] is among the sections, ignoring case, or null if there is none. */
fun sectionIndex(title: String): Int? =
    catalogSections(ToastState()).indexOfFirst { it.first.equals(title, ignoreCase = true) }.takeIf { it >= 0 }

@Composable
private fun GlassOverPicture() {
    var pill by remember { mutableIntStateOf(0) }
    var segment by remember { mutableIntStateOf(1) }
    var on by remember { mutableStateOf(true) }
    var chip by remember { mutableStateOf(true) }
    val glass = LocalMaterial.current
    OverPicture(height = 340, photo = Photo.Tree) {
        WrapRow {
            Button("Primary", onClick = { tapped("Primary") }, material = glass)
            Button("Secondary", onClick = { tapped("Secondary") }, variant = ButtonVariant.Secondary, material = glass)
            IconButton(Icons.Like, "Like", onClick = { tapped("Like") }, material = glass)
        }
        WrapRow {
            Chip("Glass chip", chip, { chip = it }, material = glass)
            PillToggle(listOf("Photo", "Video"), pill, { pill = it }, material = glass)
            Switch(on, { on = it })
        }
        SegmentedControl(listOf("Day", "Week", "Month"), segment, { segment = it }, material = glass)
        Card(material = glass, onClick = { tapped("Card") }) {
            Text(
                "Glass card",
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun Toolbars() {
    var separated by remember { mutableStateOf(false) }
    var collapse by remember { mutableFloatStateOf(1f) }
    OverPicture(height = 300) {
        TopBar(
            title = "Top bar",
            subtitle = "Scroll the slider to collapse",
            collapse = { collapse },
            navigation = { ToolbarAction(Icons.Back, "Back", onClick = { tapped("Back") }) },
            actions = {
                ToolbarAction(Icons.Share, "Share", onClick = { tapped("Share") })
                ToolbarAction(Icons.Edit, "Edit", onClick = { tapped("Edit") })
                ToolbarAction(Icons.More, "More", onClick = { tapped("More") })
            },
            actionsStyle = if (separated) ToolbarGroupStyle.Separated else ToolbarGroupStyle.Merged,
        )
        Centered {
            ToolbarGroup(style = if (separated) ToolbarGroupStyle.Separated else ToolbarGroupStyle.Merged) {
                ToolbarAction(Icons.Edit, "Edit", onClick = { tapped("Edit") })
                ToolbarAction(Icons.Share, "Share", onClick = { tapped("Share") })
                ToolbarAction(Icons.Trash, "Delete", onClick = { tapped("Delete") })
            }
        }
        BottomToolbar(Modifier.fillMaxWidth()) {
            ToolbarAction(Icons.Home, "Home", onClick = { tapped("Home") })
            ToolbarAction(Icons.Search, "Search", onClick = { tapped("Search") }, selected = true)
            ToolbarAction(Icons.Add, "Add", onClick = { tapped("Add") })
        }
    }
    LabelledSwitch("Separate the group", separated) { separated = it }
    Slider(collapse, { collapse = it }, "Title collapse")
}

@Composable
private fun NavigationDemo() {
    var expanded by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var bar by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val items = listOf(
        NavBarItem(Icons.Home, "Home"),
        NavBarItem(Icons.Search, "Search"),
        NavBarItem(Icons.Library, "Library"),
    )
    SearchHeader(
        title = "Library",
        expanded = searching,
        onExpand = { searching = true },
        onClose = { searching = false; query = "" },
        value = query,
        onValueChange = { query = it },
        placeholder = "Search the library",
        searchLabel = "Search",
        clearLabel = "Clear",
        closeLabel = "Close",
    )
    NavBar(items, bar, { bar = it }, Modifier.clip(AppCorners.Cards.Standard))
    LabelledSwitch("Show the sidebar", expanded) { expanded = it }
    BackdropScope(
        Modifier.fillMaxWidth().height(420.dp).clip(AppCorners.Cards.Standard),
        overlay = {
            NavigationMorph(
                expanded = expanded,
                sidebarWidth = 200.dp,
                // Inset from the edges, so the dock and the sidebar float like the real ones.
                modifier = Modifier.padding(Spacing.SM),
                tabs = {
                    DockBar(
                        items,
                        tab,
                        { tab = it },
                        surface = false,
                        modifier = Modifier.width(280.dp).height(64.dp),
                    )
                },
                sidebar = {
                    Sidebar(surface = false) {
                        SidebarSectionHeader("Places")
                        items.forEachIndexed { index, item ->
                            SidebarRow(item.label, { tab = index }, icon = item.icon, selected = tab == index)
                        }
                    }
                },
            )
        },
    ) { Picture(Modifier.fillMaxSize(), Photo.Forest) }
}

@Composable
private fun Buttons(toasts: ToastState) {
    var liked by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }
    var download by remember { mutableStateOf(DownloadState.Idle) }
    WrapRow {
        Button("Primary", onClick = { toasts.show("Primary pressed") })
        Button("Secondary", onClick = { tapped("Secondary") }, variant = ButtonVariant.Secondary)
        Button("Outline", onClick = { tapped("Outline") }, variant = ButtonVariant.Outline)
        Button("Ghost", onClick = { tapped("Ghost") }, variant = ButtonVariant.Ghost)
        Button("Delete", onClick = { tapped("Delete") }, variant = ButtonVariant.Danger, icon = Icons.Trash)
        Button("Next", onClick = { tapped("Next") }, variant = ButtonVariant.Secondary, icon = Icons.Chevron, iconPosition = IconPosition.End)
        Button("Loading", onClick = { tapped("Loading") }, loading = true)
    }
    WrapRow {
        IconButton(Icons.Share, "Share", onClick = { tapped("Share") })
        ToggleIconButton(Icons.Shuffle, active, "Shuffle", onClick = { active = !active })
        LikeButton(liked, { liked = it }, "Like")
        DownloadIconButton(
            state = download,
            progress = if (download == DownloadState.Downloading) 0.6f else 0f,
            contentDescription = "Download",
            onClick = {
                download = when (download) {
                    DownloadState.Idle -> DownloadState.Downloading
                    DownloadState.Downloading -> DownloadState.Done
                    DownloadState.Done -> DownloadState.Idle
                }
            },
        )
    }
    Picture(Modifier.fillMaxWidth().height(96.dp).clip(AppCorners.Cards.Standard), Photo.Night) {
        Row(
            Modifier.align(Alignment.CenterStart).padding(Spacing.MD),
            horizontalArrangement = Arrangement.spacedBy(Spacing.SM),
        ) {
            OverlayIconButton(Icons.Back, "Back", onClick = { tapped("Back") }, lightInk = { true })
            OverlayIconButton(Icons.More, "More", onClick = { tapped("More") }, lightInk = { true })
        }
    }
    HoldToConfirm("Hold to delete", "Deleted", onConfirmed = { toasts.show("Confirmed") }, icon = Icons.Trash)
}

@Composable
private fun ButtonGroups(toasts: ToastState) {
    var selected by remember { mutableStateOf("list") }
    val items = listOf(
        FloatingButtonGroupAction("list", "List", icon = Icons.ListView),
        FloatingButtonGroupAction("grid", "Grid", icon = Icons.GridView),
        FloatingButtonGroupSeparator,
        FloatingButtonGroupAction("sort", "Sort", icon = Icons.Sort),
    )
    FloatingButtonGroup(items, "View", selectedId = selected, onAction = { if (it != "sort") selected = it else toasts.show("Sort") })
    OverPicture(height = 120, photo = Photo.Night) {
        Centered {
            FloatingButtonGroup(
                items,
                "View",
                variant = FloatingButtonGroupVariant.Floating,
                iconOnly = true,
                selectedId = selected,
                onAction = { if (it != "sort") selected = it },
            )
        }
    }
}

@Composable
private fun Selection() {
    var checked by remember { mutableStateOf(true) }
    var radio by remember { mutableIntStateOf(0) }
    var single by remember { mutableStateOf(true) }
    var chip by remember { mutableStateOf(false) }
    var segment by remember { mutableIntStateOf(0) }
    var pill by remember { mutableIntStateOf(0) }
    var wrapped by remember { mutableStateOf(setOf(1)) }
    var scrolled by remember { mutableStateOf(setOf(0)) }
    var split by remember { mutableStateOf(false) }
    var splitTrailing by remember { mutableStateOf(false) }
    var on by remember { mutableStateOf(true) }
    WrapRow {
        Checkbox(checked, { checked = it })
        RadioButton(single, { single = !single })
        Switch(on, { on = it })
        Chip("Filter", chip, { chip = it }, icon = Icons.Filter, iconPosition = IconPosition.End)
        SplitChip(
            "Sort",
            split,
            { split = !split },
            trailingLabel = "A to Z",
            trailingSelected = splitTrailing,
            onTrailingClick = { splitTrailing = !splitTrailing },
        )
    }
    RadioGroup(listOf("First", "Second", "Third"), radio, { radio = it })
    SegmentedControl(listOf("Day", "Week", "Month"), segment, { segment = it })
    PillToggle(listOf("Photo", "Video"), pill, { pill = it })
    val labels = listOf("Rock", "Jazz", "Classical", "Electronic", "Hip-hop", "Folk", "Ambient")
    ChipGroup(labels, wrapped, { wrapped = if (it in wrapped) wrapped - it else wrapped + it })
    ChipGroup(labels, scrolled, { scrolled = if (it in scrolled) scrolled - it else scrolled + it }, wrap = false)
}

@Composable
private fun ChoiceTiles() {
    var tile by remember { mutableStateOf(true) }
    var portrait by remember { mutableStateOf(setOf(0)) }
    ChoiceTile("Daily mix", "Songs you play most", tile, { tile = !tile })
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        listOf("Ava", "Ben", "Cleo").forEachIndexed { index, name ->
            PortraitChoice(
                name = name,
                artwork = Photo.entries[index].res,
                poster = ArtworkPoster(index),
                selected = index in portrait,
                onToggle = { portrait = if (index in portrait) portrait - index else portrait + index },
                modifier = Modifier.weight(1f),
                entranceIndex = index,
            )
        }
    }
}

@Composable
private fun Sliders() {
    var value by remember { mutableFloatStateOf(0.4f) }
    var volume by remember { mutableFloatStateOf(0.6f) }
    var adaptive by remember { mutableStateOf<Float?>(0.5f) }
    var stops by remember { mutableStateOf<Float?>(0f) }
    Slider(value, { value = it }, "Slider", leadingIcon = Icons.VolumeLow, trailingIcon = Icons.VolumeHigh)
    VolumeSlider(volume, { volume = it }, "Volume")
    AdaptiveSlider(adaptive, { adaptive = it }, "Adaptive")
    AdaptiveSlider(stops, { stops = it }, "Three stops", discrete = true, labels = listOf("Low", "Medium", "High"))
    MoreSliders()
}

@Composable
private fun Fields() {
    var text by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf<Int?>(null) }
    Input(text, { text = it }, label = "Name", placeholder = "Type here")
    Select(listOf("Small", "Medium", "Large"), choice, { choice = it }, placeholder = "Pick a size", label = "Size")
    SearchField(search, { search = it }, placeholder = "Search", clearLabel = "Clear")
    listOf("Morning playlist", "Rain sounds").forEach { SearchSuggestion(it, onClick = { search = it }) }
}

@Composable
private fun SettingsDemo(toasts: ToastState) {
    var size by remember { mutableStateOf("Medium") }
    var mode by remember { mutableIntStateOf(0) }
    var more by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0.5f) }
    var clearing by remember { mutableStateOf(ActionState.Ready) }
    SettingsGroup("Settings rows") {
        SettingsRow(
            "A row with an icon, a switch, and a label long enough to wrap onto a second line",
            description = "SettingsRow",
            icon = Icons.Settings,
        ) { Switch(more, { more = it }) }
        SettingsReveal(more) {
            SettingsRow("Shown by the switch above", description = "SettingsReveal")
        }
        SettingsMenuRow("Text size", listOf("Small", "Medium", "Large"), size, { it }, { size = it })
        SettingsSliderRow("Level", "${(level * 100).toInt()}%", level, { level = it })
        SettingsActionRow(Icons.Trash, "Clear the cache", onClick = { clearing = ActionState.Done }, state = clearing)
    }
    SettingsGroup("Appearance") {
        SettingsChoiceRow(null, listOf("System", "Light", "Dark"), mode, { mode = it })
    }
    SettingsGroup("Storage") {
        Box(Modifier.padding(Spacing.MD)) {
            StorageBar(
                listOf(
                    StorageSlice(0.42f, 0.9f, "Downloads"),
                    StorageSlice(0.18f, 0.5f, "Cache"),
                    StorageSlice(0.08f, 0.25f, "Other"),
                ),
            )
        }
    }
    ActionTile(Icons.Download, "Back up", "Keeps a copy of your library", onClick = { toasts.show("Backing up") })
}

@Composable
private fun Menus(toasts: ToastState) {
    var menu by remember { mutableStateOf(false) }
    var popover by remember { mutableStateOf(false) }
    val opener = rememberMenuSource()
    WrapRow {
        Box(Modifier.menuSource(opener)) {
            Button("Open menu", onClick = { menu = true }, variant = ButtonVariant.Secondary)
            DropdownMenu(menu, { menu = false }, source = opener) {
                DropdownItem("Copy", { menu = false; toasts.show("Copied") }, icon = Icons.Share)
                DropdownItem("Edit", { menu = false }, icon = Icons.Edit, iconPosition = IconPosition.End)
                DropdownSubmenu("Sort by", icon = Icons.Sort) {
                    DropdownItem("Name", { menu = false }, checked = true)
                    DropdownItem("Date", { menu = false })
                    DropdownItem("Size", { menu = false })
                }
                DropdownDivider()
                DropdownItem("Delete", { menu = false }, icon = Icons.Trash, destructive = true)
            }
        }
        Box {
            Button("Popover", onClick = { popover = true }, variant = ButtonVariant.Outline)
            Popover(popover, { popover = false }) {
                Text("A popover holds anything.", color = MaterialTheme.colorScheme.onSurface)
                Button("Close", onClick = { popover = false }, variant = ButtonVariant.Ghost)
            }
        }
    }
}

@Composable
private fun Messages(toasts: ToastState) {
    var open by remember { mutableStateOf(false) }
    var reaction by remember { mutableStateOf<String?>(null) }
    val reactions = listOf(
        Reaction("love", "Love", "❤"),
        Reaction("like", "Like", "👍"),
        Reaction("laugh", "Laugh", "😂"),
        Reaction("wow", "Wow", "😮"),
        Reaction("sad", "Sad", "😢"),
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        MessageBubble(outgoing = false, tail = false) { Text("Hi! Long-press my reply.") }
        MessageBubble(outgoing = false) { Text("It lifts out with reactions and actions.") }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            ContextMenu(
                expanded = open,
                onExpandedChange = { open = it },
                actions = listOf(
                    ContextAction("Reply", { toasts.show("Reply") }, icon = Icons.Back),
                    ContextAction("Copy", { toasts.show("Copied") }, icon = Icons.Share),
                    ContextAction("Delete", { toasts.show("Deleted") }, icon = Icons.Trash, destructive = true, separatorBefore = true),
                ),
                reactions = reactions,
                onReaction = { reaction = it.id },
                selectedReaction = reaction,
                alignEnd = true,
                shape = AppCorners.Cards.Standard,
            ) {
                MessageBubble(outgoing = true) {
                    Text(if (reaction == null) "Long-press me" else "Reacted: ${reactions.first { it.id == reaction }.symbol}")
                }
            }
        }
    }
}

@Composable
private fun Overlays(toasts: ToastState) {
    var sheet by remember { mutableStateOf(false) }
    var pages by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    var drawer by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    var color by remember { mutableStateOf(Color(0xFF3A7D44)) }
    WrapRow {
        Button("Sheet", onClick = { sheet = true }, variant = ButtonVariant.Secondary)
        Button("Sheet pages", onClick = { pages = true }, variant = ButtonVariant.Secondary)
        Button("Dialog", onClick = { dialog = true }, variant = ButtonVariant.Secondary)
        Button("Drawer", onClick = { drawer = true }, variant = ButtonVariant.Secondary)
    }
    WrapRow {
        Button("Colour", onClick = { picker = true }, variant = ButtonVariant.Outline)
        Box(Modifier.size(32.dp).clip(AppCorners.Circle).background(color))
        Button("Toast", onClick = { toasts.show("Saved", "Undo") { toasts.show("Undone") } }, variant = ButtonVariant.Ghost)
        Tooltip("A tooltip") { Text("Hold me", color = MaterialTheme.colorScheme.onBackground) }
    }
    BottomSheet(sheet, { sheet = false }) {
        BottomSheetTitle("A sheet")
        BottomSheetAction(Icons.Share, "Share", onClick = { tapped("Share") })
        BottomSheetAction(Icons.Edit, "Edit", onClick = { tapped("Edit") }, detail = "Change its details")
        BottomSheetAction(Icons.Trash, "Delete", onClick = { tapped("Delete") }, iconPosition = IconPosition.End)
    }
    BottomSheet(pages, { pages = false }) {
        val navigator = rememberSheetNavigator("Options")
        SheetPages(navigator) { page ->
            if (page == "Options") {
                SheetPageHeader("Options", onBack = null, backDescription = "Back")
                BottomSheetAction(Icons.Sort, "Sort by", onClick = { navigator.push("Sort by") }, detail = "Opens a second page")
            } else {
                SheetPageHeader(page, onBack = { navigator.pop() }, backDescription = "Back")
                listOf("Name", "Date", "Size").forEach { BottomSheetAction(Icons.Sort, it, onClick = { navigator.pop() }) }
            }
        }
    }
    Dialog(
        visible = dialog,
        onDismiss = { dialog = false },
        title = "Delete this?",
        description = "It cannot be undone.",
        actions = {
            Button("Cancel", onClick = { dialog = false }, variant = ButtonVariant.Ghost)
            Button("Delete", onClick = { dialog = false }, variant = ButtonVariant.Danger)
        },
    )
    Drawer(drawer, { drawer = false }) { close ->
        Column(Modifier.fillMaxSize().padding(Spacing.LG), verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
            Text("A drawer", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Button("Close", onClick = close)
        }
    }
    ColorPicker(picker, color, { color = it }, { picker = false }, "Colour")
}

@Composable
private fun Feedback() {
    var expanded by remember { mutableStateOf(false) }
    Alert("Heads up", description = "Something worth knowing.", variant = AlertVariant.Info)
    Alert("Saved", description = "Your changes are kept.", variant = AlertVariant.Success)
    Alert("Storage almost full", description = "Free some space soon.", variant = AlertVariant.Warning)
    Alert("Something went wrong", variant = AlertVariant.Danger)
    var shown by remember { mutableStateOf(true) }
    Alert(
        "Your library finished syncing across all of your devices",
        description = "1,284 songs are up to date.",
        variant = AlertVariant.Success,
        iconPosition = IconPosition.End,
        visible = shown,
        onDismiss = { shown = false },
        dismissLabel = "Dismiss",
    )
    if (!shown) Button("Show it again", onClick = { shown = true }, variant = ButtonVariant.Ghost)
    Accordion("An accordion", expanded, { expanded = !expanded }) {
        Text("Its content folds away.", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(Spacing.MD))
    }
}

@Composable
private fun Loading() {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.MD), verticalAlignment = Alignment.CenterVertically) {
        Spinner()
        LoadingLine()
    }
    Skeleton(Modifier.fillMaxWidth().height(48.dp))
    LoadingSweep(Modifier.fillMaxWidth().height(96.dp))
    SweepText("Loading your library…")
}

@Composable
private fun States(toasts: ToastState) {
    EmptyState(Icons.Library, "Nothing here yet", description = "Saved items show up here.", actionLabel = "Browse", onAction = { tapped("Nothing here yet") })
    ErrorState("Couldn't load this", "Try again", onRetry = { toasts.show("Retrying") }, description = "Check the connection.")
}

@Composable
private fun Surfaces(toasts: ToastState) {
    val glass = LocalMaterial.current
    Card(onClick = { tapped("Card") }) {
        Text("Card", color = MaterialTheme.colorScheme.onSurface)
    }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
            Text("Outer card", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
            Card(Modifier.fillMaxWidth(), contentPadding = Spacing.MD) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.SM)) {
                    Text("Inner card", color = MaterialTheme.colorScheme.onSurface)
                    Card(Modifier.fillMaxWidth(), contentPadding = Spacing.SM) {
                        Text("Innermost card", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
    OverPicture(height = 180, photo = Photo.Forest) {
        Centered {
            Island(Modifier.height(48.dp)) {
                Text(
                    "An island",
                    Modifier.align(Alignment.Center).padding(horizontal = Spacing.LG),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        MaterialSurface(AppCorners.Cards.Standard, Modifier.fillMaxWidth().height(64.dp), material = glass) {
            Text("A material surface", color = MaterialTheme.colorScheme.onSurface)
        }
    }
    HeroCard(
        artwork = Photo.Tree.res,
        poster = ArtworkPoster(3),
        title = "Morning light",
        subtitle = "A playlist",
        onClick = { tapped("Hero card") },
        onPlay = { toasts.show("Playing") },
        playLabel = "Play",
    )
}

@Composable
private fun Images() {
    // Top-aligned: the View all card carries its label under it, and the artworks line up with its square.
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.MD), verticalAlignment = Alignment.Top) {
        Artwork(Photo.Forest.res, null, Modifier.size(96.dp), poster = ArtworkPoster(1))
        Artwork(null, null, Modifier.size(96.dp), poster = ArtworkPoster(5, icon = Icons.Library))
        ViewAllCard("View all", onClick = { tapped("View all") }, width = 96.dp)
    }
    Box(Modifier.fillMaxWidth().height(120.dp).clip(AppCorners.Cards.Standard)) {
        ImageExtension(Photo.Night.res, Modifier.fillMaxSize())
    }
    val image: ImageBitmap = photoBitmap(Photo.Tree)
    Centered { ImageCropper(image, onCropReady = {}, modifier = Modifier.height(280.dp)) }
}

@Composable
private fun People() {
    // One kind of thing per row, so sizes line up and each reads on its own.
    WrapRow {
        Avatar("AB", online = true)
        AvatarGroup(listOf("AB", "CD", "EF", "GH", "IJ"), max = 3)
    }
    WrapRow {
        Badge("New", variant = BadgeVariant.Primary)
        Badge("Done", variant = BadgeVariant.Success)
        Badge("Draft")
    }
    WrapRow {
        TickDisc(MaterialTheme.colorScheme.primary)
        DownloadStateIcon(DownloadState.Downloading, 0.4f)
        DownloadStateIcon(DownloadState.Done, 1f)
        PosterIcon(ArtworkPoster(2, icon = Icons.Library), 48.dp)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.LG)) {
        ShareTarget("Messages", onClick = { tapped("Messages") }) { Icon(Icons.Share, null) }
        ShareTarget("Copy link", onClick = { tapped("Copy link") }) { Icon(Icons.Add, null) }
    }
}

@Composable
private fun Data() {
    var count by remember { mutableIntStateOf(1280) }
    MetricCard("Plays", 12480, "this month", change = "+12%")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        AnimatedCounter(count.toLong(), MaterialTheme.typography.headlineMedium)
        Button("Add 37", onClick = { count += 37 }, variant = ButtonVariant.Secondary)
    }
    BarChart(
        data = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").mapIndexed { index, day ->
            BarDatum(day, day, listOf(32f, 45f, 28f, 60f, 52f, 75f, 40f)[index])
        },
        label = "Minutes listened",
        period = "This week",
        averageLabel = "Average",
    )
    DonutChart(
        data = listOf(
            DonutDatum("pop", "Pop", 42f),
            DonutDatum("rock", "Rock", 25f),
            DonutDatum("jazz", "Jazz", 18f),
            DonutDatum("other", "Classical", 15f),
        ),
        label = "Genres",
        totalLabel = "Total",
        otherLabel = "Other",
        emptyLabel = "Nothing yet",
    )
    val today = remember { LocalDate.now() }
    val days = remember { (0 until 120).map { HeatDay(today.minusDays(it.toLong()), (it * 7 + it / 3) % 6) } }
    ActivityHeatmap(days, "120 days", { "${it.count} plays on ${it.date}" }, "Less", "More")
}

@Composable
private fun Lists(toasts: ToastState) {
    val rows = remember { mutableStateListOf("First", "Second", "Third", "Fourth") }
    // The row layout every icon-and-words component is built on, with an icon at each end.
    ContentRow(
        firstLine = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth().clip(AppCorners.Lists.ListItem).background(MaterialTheme.colorScheme.surfaceContainer).padding(Spacing.LG),
        leading = { Icon(Icons.Download, null, tint = MaterialTheme.colorScheme.onSurface) },
        trailing = { Icon(Icons.Chevron, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    ) {
        Column {
            Text("Downloads", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text("248 songs, 1.2 GB", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    SwipeActions(
        actions = listOf(
            SwipeAction(Icons.Share, "Share", { toasts.show("Shared") }),
            SwipeAction(Icons.Trash, "Delete", { toasts.show("Deleted") }, primary = true),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Text("Swipe me", Modifier.fillMaxWidth().padding(Spacing.MD), color = MaterialTheme.colorScheme.onSurface)
    }
    ReorderableList(
        items = rows,
        key = { it },
        onMove = { from, to -> rows.add(to, rows.removeAt(from)) },
        moveUpLabel = "Move up",
        moveDownLabel = "Move down",
        modifier = Modifier.fillMaxWidth().height(200.dp).clip(AppCorners.Lists.Group),
    ) { item, handle, dragging ->
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = Spacing.MD),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(item, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
            DragHandle(handle, "Reorder $item", active = dragging)
        }
    }
}

@Composable
private fun Scrollers(toasts: ToastState) {
    HorizontalScroller(contentPadding = PaddingValues(0.dp)) {
        items(6) { index ->
            Picture(Modifier.size(width = 140.dp, height = 96.dp).clip(AppCorners.Cards.Standard), Photo.entries[index % 3])
        }
    }
    Shelf(
        items = (1..6).toList(),
        key = { it },
        sidePadding = 0.dp,
        trailing = { ViewAllCard("View all", onClick = { toasts.show("View all") }, width = 120.dp) },
    ) { index ->
        Artwork(Photo.entries[index % 3].res, null, Modifier.size(120.dp), poster = ArtworkPoster(index))
    }
    Carousel(3, Modifier.fillMaxWidth().height(180.dp)) { page ->
        Picture(Modifier.fillMaxSize().clip(AppCorners.Cards.Large), Photo.entries[page])
    }
}

@Composable
private fun Motion() {
    var flip by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(0) }
    Button(if (flip) "Change back" else "Change", onClick = { flip = !flip }, variant = ButtonVariant.Secondary)
    AnimatedLabel(if (flip) "Now playing" else "Paused", MaterialTheme.typography.titleMedium)
    ContentSwap(flip) { shown ->
        if (shown) Badge("On", variant = BadgeVariant.Success) else Badge("Off")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.LG)) {
        IconMorph(Icons.Add, Icons.Tick, flip, null)
        PlayPauseMorph(flip, null)
        // Tap to step through three states, each with its own icon.
        IconSwap(
            listOf(Icons.Repeat, Icons.RepeatOne, Icons.Shuffle)[repeatMode],
            "Repeat mode",
            Modifier.pressable(onClick = { repeatMode = (repeatMode + 1) % 3 }),
        )
    }
    FitWidest(widest = { Text("The longest line of the three", style = MaterialTheme.typography.headlineSmall) }) {
        Text(if (flip) "Short" else "The longest line of the three", style = MaterialTheme.typography.headlineSmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconGallery() {
    val icons = listOf(
        Icons.Home, Icons.Search, Icons.Library, Icons.Edit, Icons.Play, Icons.Pause, Icons.Next, Icons.Prev,
        Icons.Shuffle, Icons.Repeat, Icons.RepeatOne, Icons.VolumeHigh, Icons.VolumeLow, Icons.Mute, Icons.Like,
        Icons.Show, Icons.Hide, Icons.OutputDevice, Icons.OutputHeadphones, Icons.OutputBluetooth, Icons.OutputSpeaker,
        Icons.OutputTv, Icons.OutputUsb, Icons.Drag, Icons.More, Icons.Collapse, Icons.Fullscreen, Icons.ExitFullscreen,
        Icons.Back, Icons.Chevron, Icons.Clock, Icons.Close, Icons.Add, Icons.Share, Icons.Trash, Icons.Download,
        Icons.Transfer, Icons.Storage, Icons.Offline, Icons.Retry, Icons.Alert, Icons.Success, Icons.Tick, Icons.User,
        Icons.Settings, Icons.Moon, Icons.Sun, Icons.System, Icons.WhatsNew, Icons.Help, Icons.About, Icons.Feedback,
        Icons.Login, Icons.Logout, Icons.Translate, Icons.Romanize, Icons.PanelClose, Icons.PanelOpen, Icons.GridView,
        Icons.ListView, Icons.Sort, Icons.Adjust, Icons.Filter, Icons.Image, Icons.Minus, Icons.Star, Icons.Copy,
        Icons.Calendar,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.MD), verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        icons.forEach { Icon(it, null, tint = MaterialTheme.colorScheme.onBackground) }
    }
}

@Composable
private fun StoryDemo() {
    var closed by remember { mutableStateOf(false) }
    if (closed) {
        Button("Show the story again", onClick = { closed = false }, variant = ButtonVariant.Secondary)
        return
    }
    Box(Modifier.fillMaxWidth().height(420.dp).clip(AppCorners.Cards.Large)) {
        Story(
            pageCount = 3,
            closeLabel = "Close",
            onClose = { closed = true },
            background = { listOf(Color(0xFF1F3B2D), Color(0xFF2B2F4A), Color(0xFF4A3B26))[it] },
            ink = { Color.White },
        ) { page ->
            Text(
                listOf("Your year in music", "312 hours listened", "Thanks for listening")[page],
                Modifier.align(Alignment.Center).padding(Spacing.LG),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun MagnifierDemo() {
    var touch by remember { mutableStateOf(Offset.Zero) }
    var holding by remember { mutableStateOf(false) }
    BackdropScope(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { touch = it; holding = true },
                    onDragEnd = { holding = false },
                    onDragCancel = { holding = false },
                    onDrag = { change, _ -> touch = change.position },
                )
            },
        overlay = { Magnifier(visible = holding, sourcePosition = touch) },
    ) {
        Text(
            "The quick brown fox jumps over the lazy dog. Glass lenses magnify what lies under the finger, " +
                "trail it on a soft spring, and stretch as it speeds up or slows down.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 96.dp),
        )
    }
}

@Composable
private fun ProgressiveBlurDemo() {
    BackdropScope(
        Modifier.fillMaxWidth().height(200.dp).clip(AppCorners.Cards.Standard),
        overlay = {
            LocalBackdrop.current?.let { backdrop ->
                ProgressiveBlur(backdrop, BlurEdge.Top, Modifier.fillMaxWidth().height(96.dp))
            }
        },
    ) { Picture(Modifier.fillMaxSize(), Photo.Tree) }
}

@Composable
private fun LabelledSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.MD), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

/** Items in a line that wraps onto a new one on a narrow screen, instead of squeezing or running off the edge. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrapRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.SM),
        verticalArrangement = Arrangement.spacedBy(Spacing.SM),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}
