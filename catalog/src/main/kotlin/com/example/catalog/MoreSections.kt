package com.example.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.Button
import com.example.designsystem.component.ButtonVariant
import com.example.designsystem.component.Calendar
import com.example.designsystem.component.CardStack
import com.example.designsystem.component.ConfirmMorph
import com.example.designsystem.component.CopyButton
import com.example.designsystem.component.DatePicker
import com.example.designsystem.component.DropdownItem
import com.example.designsystem.component.ExpandableText
import com.example.designsystem.component.ExpandingSearch
import com.example.designsystem.component.Gauge
import com.example.designsystem.component.ImageCompare
import com.example.designsystem.component.InlineEdit
import com.example.designsystem.component.LineChart
import com.example.designsystem.component.LineSeries
import com.example.designsystem.component.LinearProgress
import com.example.designsystem.component.NumberField
import com.example.designsystem.component.PasswordField
import com.example.designsystem.component.RangeSlider
import com.example.designsystem.component.Rating
import com.example.designsystem.component.ReactionCount
import com.example.designsystem.component.Reactions
import com.example.designsystem.component.RingProgress
import com.example.designsystem.component.Slider
import com.example.designsystem.component.Sparkline
import com.example.designsystem.component.SplitButton
import com.example.designsystem.component.StepIndicator
import com.example.designsystem.component.TagInput
import com.example.designsystem.component.TextMorph
import com.example.designsystem.component.TimePicker
import com.example.designsystem.component.Timeline
import com.example.designsystem.component.TimelineDay
import com.example.designsystem.component.TimelineEvent
import com.example.designsystem.component.ToggleGroup
import com.example.designsystem.component.ToggleOption
import com.example.designsystem.component.UsageMeter
import com.example.designsystem.component.UsagePart
import com.example.designsystem.component.rememberCardStackState
import com.example.designsystem.icon.Icons
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
internal fun MoreActions() {
    var reactions by remember {
        mutableStateOf(listOf(ReactionCount("👍", 12, false), ReactionCount("❤️", 4, true), ReactionCount("🎉", 2, false)))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM), verticalAlignment = Alignment.CenterVertically) {
        SplitButton("Save", onClick = { tapped("Save") }, menuLabel = "More ways to save", icon = Icons.Download) { close ->
            DropdownItem("Save as copy", { tapped("Save as copy"); close() }, icon = Icons.Add)
            DropdownItem("Save to library", { tapped("Save to library"); close() }, icon = Icons.Library)
        }
        CopyButton("https://example.com/share", "Copy link")
    }
    ConfirmMorph(
        text = "Delete playlist",
        confirmText = "Delete",
        cancelText = "Cancel",
        doneText = "Deleted",
        undoText = "Undo",
        onConfirm = { delay(900) },
        onUndo = { tapped("Undo") },
    )
    Reactions(reactions, { i ->
        reactions = reactions.mapIndexed { j, r -> if (j == i) r.copy(count = r.count + if (r.mine) -1 else 1, mine = !r.mine) else r }
    })
}

@Composable
internal fun TogglesAndRatings() {
    var align by remember { mutableStateOf(setOf(0)) }
    var styles by remember { mutableStateOf(setOf(1)) }
    var stars by remember { mutableIntStateOf(3) }
    val views = listOf(
        ToggleOption(Icons.ListView, "List"),
        ToggleOption(Icons.GridView, "Grid"),
        ToggleOption(Icons.Image, "Pictures"),
    )
    val modes = listOf(
        ToggleOption(Icons.Shuffle, "Shuffle"),
        ToggleOption(Icons.Repeat, "Repeat"),
        ToggleOption(Icons.Like, "Liked only"),
        ToggleOption(Icons.Offline, "Downloaded only"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        ToggleGroup(views, align, { align = setOf(it) })
        ToggleGroup(modes, styles, { styles = if (it in styles) styles - it else styles + it }, multiple = true)
    }
    Rating(stars, { stars = it }, "Rating")
}

@Composable
internal fun MoreSliders() {
    var stepped by remember { mutableFloatStateOf(0.5f) }
    var low by remember { mutableFloatStateOf(0.2f) }
    var high by remember { mutableFloatStateOf(0.7f) }
    Slider(stepped, { stepped = it }, "Stepped", steps = 8, valueLabel = { "${(it * 8).toInt()}" })
    RangeSlider(low, high, { a, b -> low = a; high = b }, "Price", steps = 20, valueLabel = { "$${(it * 200).toInt()}" })
}

@Composable
internal fun MoreFields() {
    var password by remember { mutableStateOf("") }
    var guests by remember { mutableIntStateOf(2) }
    val tags = remember { mutableStateListOf("chill", "focus") }
    var name by remember { mutableStateOf("Road trip mix") }
    var query by remember { mutableStateOf("") }
    ExpandingSearch(query, { query = it }, placeholder = "Search songs")
    PasswordField(password, { password = it }, label = "Password", placeholder = "At least 8 characters")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        Text("Guests", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        NumberField(guests, { guests = it }, "Guests", range = 1..10)
    }
    TagInput(tags, { tags.clear(); tags.addAll(it) })
    InlineEdit(name, { name = it })
}

@Composable
internal fun DateAndTime() {
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var day by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var hour by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(30) }
    DatePicker(date, { date = it }, placeholder = "Pick a date", label = "Date")
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Calendar(day, { day = it }, allowed = { !it.isBefore(LocalDate.now().minusDays(30)) })
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TimePicker(hour, minute, { h, m -> hour = h; minute = m }, minuteStep = 5)
    }
}

@Composable
internal fun ProgressAndSteps() {
    var progress by remember { mutableFloatStateOf(0.35f) }
    var step by remember { mutableIntStateOf(1) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.LG)) {
        RingProgress(progress)
        LinearProgress(progress, Modifier.weight(1f), label = "Uploading", showValue = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM)) {
        Button("Add 25%", onClick = { progress = (progress + 0.25f).coerceAtMost(1f) }, variant = ButtonVariant.Secondary)
        Button("Reset", onClick = { progress = 0f }, variant = ButtonVariant.Ghost)
    }
    StepIndicator(listOf("Account", "Plan", "Payment", "Done"), step)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM)) {
        Button("Back", onClick = { step = (step - 1).coerceAtLeast(0) }, variant = ButtonVariant.Secondary)
        Button("Next", onClick = { step = (step + 1).coerceAtMost(3) })
    }
    var extra by remember { mutableFloatStateOf(1.2f) }
    UsageMeter(
        "Storage",
        listOf(UsagePart("Songs", 6.4f), UsagePart("Podcasts", 2.1f), UsagePart("Videos", extra)),
        limit = 12f,
        unit = " GB",
    )
    Button("Download more", onClick = { extra = (extra + 1.2f).coerceAtMost(6f) }, variant = ButtonVariant.Secondary)
}

@Composable
internal fun ChartsAndTrends() {
    var load by remember { mutableFloatStateOf(0.42f) }
    var range by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.SM)) {
        TrendRow("Listeners", "12,480", listOf(4f, 6f, 5f, 8f, 7f, 10f, 12f))
        TrendRow("Skips", "312", listOf(9f, 8f, 8.5f, 6f, 6.5f, 5f, 4f))
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.LG)) {
        Gauge(load, "Cache used")
        Button("Fill", onClick = { load = if (load > 0.9f) 0.2f else load + 0.25f }, variant = ButtonVariant.Secondary)
    }
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val a = if (range == 0) listOf(32f, 45f, 28f, 60f, 52f, 75f, 40f) else listOf(50f, 38f, 62f, 44f, 70f, 58f, 66f)
    val b = if (range == 0) listOf(20f, 25f, 35f, 30f, 42f, 38f, 50f) else listOf(28f, 40f, 30f, 46f, 34f, 52f, 44f)
    LineChart(listOf(LineSeries("This week", a), LineSeries("Last week", b)), days)
    Button(if (range == 0) "Show other data" else "Show first data", onClick = { range = 1 - range }, variant = ButtonVariant.Ghost)
}

@Composable
private fun TrendRow(label: String, value: String, values: List<Float>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = TextWeight.Semibold)
        }
        Sparkline(values, "$label trend")
    }
}

@Composable
internal fun TimelineDemo() {
    Timeline(
        listOf(
            TimelineDay(
                "Today",
                listOf(
                    TimelineEvent("Playlist shared with Ava", "10:42", icon = Icons.Share, tint = AppTheme.colors.success),
                    TimelineEvent("12 songs downloaded", "09:15", detail = "Ready to play offline.", icon = Icons.Download),
                ),
            ),
            TimelineDay(
                "Yesterday",
                listOf(
                    TimelineEvent("Library synced", "21:03"),
                    TimelineEvent("Couldn't reach the server", "18:30", detail = "Tried again later and it worked.", icon = Icons.Alert, tint = AppTheme.colors.warning),
                ),
            ),
        ),
    )
}

@Composable
internal fun CardStackDemo() {
    val state = rememberCardStackState()
    val cards = remember { listOf("Morning", "Focus", "Evening", "Night", "Road trip") }
    val tints = listOf(Color(0xFF2E4A3A), Color(0xFF2B3456), Color(0xFF55382A), Color(0xFF3B2A55), Color(0xFF24474E))
    CardStack(
        cards,
        onSwiped = { item, direction -> tapped("$item ${direction.name.lowercase()}") },
        modifier = Modifier.fillMaxWidth().height(260.dp).padding(horizontal = Spacing.XL),
        state = state,
    ) { item ->
        val i = cards.indexOf(item)
        Box(Modifier.fillMaxSize()) {
            Picture(Modifier.fillMaxSize(), Photo.entries[i % 3])
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, tints[i].copy(alpha = 0.9f)))))
            Text(item, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = TextWeight.Semibold, modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.LG))
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button("Undo", onClick = { state.undo() }, variant = ButtonVariant.Secondary, enabled = state.canUndo, icon = Icons.Retry)
    }
}

@Composable
internal fun BeforeAndAfter() {
    ImageCompare(
        before = photoBitmap(Photo.Night),
        after = photoBitmap(Photo.Forest),
        contentDescription = "Compare two photos",
        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
        beforeLabel = "Before",
        afterLabel = "After",
    )
}

@Composable
internal fun TextThatChanges() {
    var following by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        Box(
            Modifier
                .background(MaterialTheme.colorScheme.secondaryContainer, AppCorners.Capsule)
                .padding(horizontal = Spacing.LG, vertical = Spacing.SM),
        ) {
            TextMorph(if (following) "Following" else "Follow", MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = TextWeight.Medium))
        }
        Button(if (following) "Unfollow" else "Follow", onClick = { following = !following }, variant = ButtonVariant.Ghost)
    }
    ExpandableText(
        "Formed on a rainy weekend in a borrowed garage, the band spent its first year playing small rooms for friends. " +
            "Their second record, written on the road between shows, mixed quiet piano with loud guitars and found " +
            "listeners far beyond the cities they toured. They still record everything live, in one room, in as few " +
            "takes as they can, and every album ends with the same song played a little differently.",
    )
}

