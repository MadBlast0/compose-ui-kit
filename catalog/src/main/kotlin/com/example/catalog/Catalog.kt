package com.example.catalog

import androidx.compose.animation.AnimatedVisibility
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import android.app.Activity
import com.example.designsystem.theme.Sizes
import androidx.compose.foundation.background
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.DockBar
import com.example.designsystem.component.NavBarItem
import com.example.designsystem.component.SettingsGroup
import com.example.designsystem.component.SettingsRow
import com.example.designsystem.component.SettingsSliderRow
import com.example.designsystem.component.Switch
import com.example.designsystem.component.ToastHost
import com.example.designsystem.component.ToastState
import com.example.designsystem.component.ChipGroup
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.BackdropScope
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.LocalMaterialFields
import com.example.designsystem.material.LocalSheetMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Spacing
import kotlin.math.roundToInt

/** Everything the catalog lets you change: the theme, and both materials. */
class CatalogSettings {
    // Dark by default.
    var dark by mutableStateOf(true)

    // Whether components draw a material at all. Off, everything is plain and solid, and no glass or blur is drawn,
    // which costs the GPU far less.
    var useMaterial by mutableStateOf(true)
    var frost by mutableFloatStateOf(Material.ClearGlass.frost)
    var refraction by mutableFloatStateOf(Material.ClearGlass.refraction)
    var dispersion by mutableFloatStateOf(Material.ClearGlass.dispersion)
    var sheetFrost by mutableFloatStateOf(Material.FrostedGlass.frost)
    var sheetRefraction by mutableFloatStateOf(Material.FrostedGlass.refraction)
    var sheetDispersion by mutableFloatStateOf(Material.FrostedGlass.dispersion)

    val material get() = if (useMaterial) Material(frost, refraction, dispersion) else Material.None
    val sheetMaterial get() = if (useMaterial) Material(sheetFrost, sheetRefraction, sheetDispersion) else Material.None

    /** The floating controls' material as set, whether or not it is in use, for the preset chips. */
    val chosenMaterial get() = Material(frost, refraction, dispersion)

    fun use(preset: Material) {
        frost = preset.frost
        refraction = preset.refraction
        dispersion = preset.dispersion
    }
}

/** The catalog: every component on one long page, over a coloured wash, with a glass dock floating at the bottom. */
@Composable
fun Catalog(openAt: String? = null, startDark: Boolean? = null, startMaterial: String? = null) {
    val settings = remember {
        CatalogSettings().apply {
            startDark?.let { dark = it }
            if (startMaterial.equals("None", ignoreCase = true)) {
                useMaterial = false
            } else {
                Material.Presets.firstOrNull { it.first.equals(startMaterial, ignoreCase = true) }?.let { use(it.second) }
            }
        }
    }
    val toasts = CatalogToasts
    var tab by remember { mutableIntStateOf(0) }
    // The status and navigation bar icons follow the catalog's theme, not the phone's: light icons on the dark page.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !settings.dark
            isAppearanceLightNavigationBars = !settings.dark
        }
    }
    AppTheme(darkTheme = settings.dark) {
        CompositionLocalProvider(
            LocalMaterial provides settings.material,
            LocalSheetMaterial provides settings.sheetMaterial,
            LocalMaterialFields provides true,
        ) {
            BackdropScope(
                Modifier.fillMaxSize(),
                overlay = {
                    StatusBarFade(settings.dark, Modifier.align(Alignment.TopCenter))
                    DockBar(
                        items = listOf(
                            NavBarItem(Icons.Home, "Home"),
                            NavBarItem(Icons.Search, "Search"),
                            NavBarItem(Icons.Library, "Library"),
                            NavBarItem(Icons.Settings, "Settings"),
                        ),
                        selected = tab,
                        onSelect = { tab = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = Spacing.LG, vertical = Spacing.SM)
                            .widthIn(max = MaxDockWidth)
                            .height(64.dp),
                    )
                    ToastHost(
                        toasts,
                        Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 96.dp),
                    )
                },
            ) {
                // On a wide screen, such as an unfolded phone or a tablet, the page keeps a readable width.
                PageBackground(settings.dark, Modifier.fillMaxSize())
                val side = (LocalConfiguration.current.screenWidthDp.dp - MaxPageWidth).coerceAtLeast(0.dp) / 2 + Spacing.MD
                val list = rememberLazyListState()
                LaunchedEffect(openAt) {
                    if (openAt != null) {
                        snapshotFlow { list.layoutInfo.totalItemsCount }.first { it > 0 }
                        sectionIndex(openAt)?.let { list.scrollToItem(it + ITEMS_BEFORE_SECTIONS) }
                    }
                }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = list,
                    contentPadding = PaddingValues(
                        start = side,
                        end = side,
                        top = Spacing.MD,
                        bottom = 140.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.XL),
                ) {
                    item { Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars)) }
                    item { Header() }
                    item { Controls(settings) }
                    sections(toasts)
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column {
        Text("Catalog", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun Controls(settings: CatalogSettings) {
    val presets = Material.Presets
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        SettingsGroup("Theme") {
            SettingsRow("Dark theme") { Switch(settings.dark, { settings.dark = it }) }
            SettingsRow("Use material") { Switch(settings.useMaterial, { settings.useMaterial = it }) }
        }
        // With no material, its settings have nothing to change, so they fold away.
        AnimatedVisibility(settings.useMaterial) {
            MaterialControls(settings, presets)
        }
    }
}

@Composable
private fun MaterialControls(settings: CatalogSettings, presets: List<Pair<String, Material>>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        Section("Glass on floating controls and menus") {
            ChipGroup(
                labels = presets.map { it.first },
                selected = presets.indexOfFirst { it.second == settings.chosenMaterial }.takeIf { it >= 0 }?.let { setOf(it) } ?: emptySet(),
                onToggle = { settings.use(presets[it].second) },
            )
        }
        SettingsGroup(null) {
            SettingsSliderRow("Frost", percent(settings.frost), settings.frost, { settings.frost = it })
            SettingsSliderRow("Refraction", percent(settings.refraction), settings.refraction, { settings.refraction = it })
            SettingsSliderRow("Dispersion", percent(settings.dispersion), settings.dispersion, { settings.dispersion = it })
        }
        SettingsGroup("Glass on sheets and dialogs") {
            SettingsSliderRow("Frost", percent(settings.sheetFrost), settings.sheetFrost, { settings.sheetFrost = it })
            SettingsSliderRow("Refraction", percent(settings.sheetRefraction), settings.sheetRefraction, {
                settings.sheetRefraction = it
            })
            SettingsSliderRow("Dispersion", percent(settings.sheetDispersion), settings.sheetDispersion, {
                settings.sheetDispersion = it
            })
        }
    }
}

private val MaxPageWidth = 760.dp
private val MaxDockWidth = 560.dp

private fun percent(value: Float) = "${(value * 100).roundToInt()}%"

/** A titled block of the catalog. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.LG)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        content()
    }
}

/** A titled block of the catalog, as a list item. */
fun LazyListScope.section(title: String, content: @Composable ColumnScope.() -> Unit) {
    item(key = title) {
        // A rule and generous room above every section, so where one ends and the next begins is plain.
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XL)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(Sizes.Stroke.Thin)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Section(title, content = content)
        }
    }
}

/** Something to put glass over, with its content floating on it. */
@Composable
fun OverPicture(height: Int = 220, photo: Photo = Photo.Forest, content: @Composable ColumnScope.() -> Unit) {
    BackdropScope(
        Modifier.fillMaxWidth().height(height.dp).clip(AppCorners.Cards.Standard),
        overlay = {
            Column(
                Modifier.fillMaxSize().padding(Spacing.MD),
                verticalArrangement = Arrangement.spacedBy(Spacing.SM, Alignment.CenterVertically),
                content = content,
            )
        },
    ) { Picture(Modifier.fillMaxSize(), photo) }
}

@Composable
fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}

/** The status bar spacer, the header and the controls come before the first section. */
private const val ITEMS_BEFORE_SECTIONS = 3

/** The catalog's toasts, shared so any example can show one. */
val CatalogToasts = ToastState()

/** Shows that [what] was tapped, so every example answers a tap. */
fun tapped(what: String) = CatalogToasts.show(what)
