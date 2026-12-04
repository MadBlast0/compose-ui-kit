<h1 align="center">Compose UI Kit</h1>

<p align="center">
  A brand-neutral design system for Android, built with Jetpack Compose.<br>
  82 components, theme tokens, motion, glass materials and icons: a base to start any app from.
</p>

<p align="center">
  <a href="https://github.com/MadBlast0/compose-ui-kit/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/MadBlast0/compose-ui-kit?include_prereleases&sort=semver&style=flat-square&color=2ea44f"></a>
  <a href="https://github.com/MadBlast0/compose-ui-kit/actions/workflows/release.yml"><img alt="Release build" src="https://img.shields.io/github/actions/workflow/status/MadBlast0/compose-ui-kit/release.yml?style=flat-square&label=release%20build"></a>
  <a href="LICENSE"><img alt="Licence: Apache 2.0" src="https://img.shields.io/github/license/MadBlast0/compose-ui-kit?style=flat-square&color=blue"></a>
  <img alt="Android 13+" src="https://img.shields.io/badge/Android-13%2B%20(API%2033)-3DDC84?style=flat-square&logo=android&logoColor=white">
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white">
</p>

<p align="center">
  <img src="docs/screenshots/light-theme.webp" width="30%" alt="Light theme: theme switches and the material controls, with a clear glass navigation dock">
  &nbsp;
  <img src="docs/screenshots/glass-over-pictures.webp" width="30%" alt="Glass buttons, chips, segmented controls, toolbars and dock bending the pictures behind them">
  &nbsp;
  <img src="docs/screenshots/buttons.webp" width="30%" alt="Buttons, icon buttons, split button, reactions and button groups">
</p>
<p align="center">
  <sub><b>Light theme and material controls</b> &nbsp;·&nbsp; <b>Glass over pictures</b> &nbsp;·&nbsp; <b>Buttons and actions</b></sub>
</p>

<p align="center">
  <a href="https://github.com/MadBlast0/compose-ui-kit/releases/latest"><img alt="Download the catalog APK" src="https://img.shields.io/badge/Download-catalog%20APK-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
</p>

## About

A neutral base for an Android app's UI, built with Jetpack Compose. It has 82 components, a theme (colours, a named
colour palette, type, corner shapes and spacing), motion tokens (durations, easings, springs, staggers, delays and
animated scales), materials (frost and glass for any surface), an icon set with icon morphing, and the Inter font.
It has no product name, logo or app-specific code: rename it and build on it.

Every component can be drawn solid, frosted or in glass. The catalog app shows them all and lets you switch between
light and dark, turn materials off, and try each preset (`None`, `Frosted`, `Frosted glass`, `Glass`, `Clear glass`,
`Prism glass`) or tune frost, refraction and dispersion yourself. Download it from the
[latest release](https://github.com/MadBlast0/compose-ui-kit/releases/latest) (Android 13 or newer).

## Layout

```
compose-ui-kit/                    The Gradle project (rename freely)
  settings.gradle.kts              Project name and modules
  build.gradle.kts                 Settings shared by every module
  gradle/libs.versions.toml        Every dependency and its version, in one place
  gradle/wrapper/, gradlew         The Gradle wrapper, so no Gradle install is needed
  LICENSE, NOTICE                  Apache License 2.0, and the credit to keep when you reuse this
  LICENSES/, THIRD_PARTY_NOTICES.md  Licences for the bundled font and icons
  .github/workflows/release.yml    Builds and publishes the catalog APK when a version tag is pushed
  catalog/                         A demo app showing every component
  temporary/                       Sample pictures used only by the catalog
  docs/screenshots/                The screenshots in this README
  designsystem/                    The design system module
    build.gradle.kts
    src/main/kotlin/com/example/designsystem/
      component/                   UI components: buttons, cards, sheets, dialogs, menus, charts, ...
      icon/                        Icons.kt (every icon), Icon, IconMorph, PlayPauseMorph
      material/                    Material (frost, refraction, dispersion), Modifier.material, MaterialSurface,
                                   Backdrop and BackdropScope, PressGlow, Lens, BackdropTone, ProgressiveBlur,
                                   MorphMotion and MorphSurface (panels growing out of controls), MenuSource,
                                   LiquidGlass (shapes joined into one), Optics (the shaders)
      motion/                      Motion.kt: Duration, Ease, Stagger, Hold, MotionScale and Motion (springs);
                                   SheetMotion (sheets and drawers), AlertMotion (dialogs), ReactionMotion,
                                   SidebarMotion, LoupeMotion (the magnifier)
      theme/                       ColorTokens, Color, Tone, Ink, Type, Shape (corners), ContinuousCornerShape,
                                   Spacing, Sizes, ScreenCorners, Theme
    src/main/res/font/             inter.ttf
    src/test/kotlin/...            Unit tests, in the same folders as the code they test
```

## Make it yours

1. Rename the folder and set `rootProject.name` in `settings.gradle.kts`.
2. Change the package `com.example.designsystem` to your own: set `namespace` in `designsystem/build.gradle.kts`,
   then rename the package (Android Studio: right-click the `example` folder, Refactor, Rename).
3. Add your app as a new module, include it in `settings.gradle.kts`, and give it
   `implementation(project(":designsystem"))`.

To use it in an existing project instead, copy the `designsystem` folder in, include it in `settings.gradle.kts`,
and copy the entries from `gradle/libs.versions.toml` into yours.

## Use it

```kotlin
AppTheme {
    // Components go here. AppTheme.colors gives the extra colour tokens (success, warning, danger, ...).
    Box(
        Modifier
            .padding(Spacing.LG)
            .background(MaterialTheme.colorScheme.surface, AppCorners.Cards.Standard),
    ) {
        Text("Hello", fontSize = TextSize.XXL)
    }
}
```

## Change colours and fonts

Everything has a default, so `AppTheme { ... }` is all you need. To restyle the whole system, pass your own
tokens, usually a copy of a default with a few changes:

```kotlin
AppTheme(
    lightColors = ColorTokens.Light.copy(primary = Color(0xFF2255EE), onPrimary = Palette.White),
    darkColors = ColorTokens.Dark.copy(primary = Color(0xFF7FA2FF)),
    typography = defaultTypography(fontFamily = myFontFamily),
) {
    // ...
}
```

Or change the defaults themselves in `theme/`, so every project built on this starts from your values.

## Materials: frost and glass

A material is how a surface treats what is behind it. Any component can be drawn in any material; the component
keeps its own colour, drawn over the material.

| Control | 0 | 1 |
|---|---|---|
| `frost` | What is behind shows sharp | Deep frost |
| `refraction` | Flat edges | Edges bend what is behind like thick curved glass, with light caught along the rim |
| `dispersion` | None | Bent light splits into colours at the edges (needs some refraction) |

Presets: `Material.None` (solid), `Frosted`, `FrostedGlass`, `Glass`, `ClearGlass`, `PrismGlass`. Floating controls,
bars and fields use `LocalMaterial` (default `ClearGlass`); sheets, dialogs, menus and popovers use
`LocalSheetMaterial` (default `FrostedGlass`). Provide either to change every surface of that kind.

A material can only show what has been recorded behind it, so wrap a screen in `BackdropScope`: its `content` is
recorded, and its `overlay` floats over it and samples it.

```kotlin
BackdropScope(
    Modifier.fillMaxSize(),
    overlay = {
        DockBar(items, selected, onSelect, modifier = Modifier.align(Alignment.BottomCenter))  // ClearGlass
    },
) {
    LazyColumn { /* the page */ }
}

// Any element, in any material:
Box(Modifier.material(AppCorners.Cards.Standard, Material.Glass.fill(surface), Material.Glass))
MaterialSurface(AppCorners.Circle, Modifier.size(Sizes.TouchTarget.Minimum), onClick = { }) { Icon(Icons.More, contentDescription = "More") }
```

Use `Material.fill(color)` for a surface's colour: solid with no material, a light wash otherwise.

### Which components take a material

Floating controls and in-page surfaces take a `material` parameter, and its default says who decides. Sheets,
dialogs, drawers, menus and popovers take none: they always read `LocalSheetMaterial`, so provide it around one to
change it.

| Default | Components |
|---|---|
| `LocalMaterial` (the user's setting, `ClearGlass` unless provided) | `DockBar`, `Island`, `Toast`, `Tooltip`, `FloatingButtonGroup` (floating variant), `MaterialSurface`, search fields where `LocalMaterialFields` is true, and the lens thumbs of `Switch` and `Slider` |
| `LocalSheetMaterial` (the user's setting, `FrostedGlass` unless provided) | Bottom sheets, dialogs, drawers, dropdown menus, popovers |
| `Material.None`, opt in per use | `Button`, `IconButton`, `Chip`, `ChipGroup`, `SplitChip`, `PillToggle`, `SegmentedControl`, `Card`, `Input`, `Select`, `Alert`, `ActionTile`, `ChoiceTile`, `SettingsGroup`, `NavBar` |
| Never | Badges, progress bars, charts, avatars, images, and buttons drawn over artwork (`OverlayIconButton`) |

To let the user control one of the opt-in components, pass `LocalMaterial.current`; to fix it, pass a preset or your
own `Material(frost, refraction, dispersion)`; to keep it solid where the user picked glass, pass `Material.None`.
With nothing recorded behind it (outside a `BackdropScope`), a component falls back to its solid look on its own.

Tinted variants (a primary or danger button, a selected chip or choice tile) keep their colour over glass at
`Opacity.Secondary`, so the tint still reads.

### Glass interactions

| Interaction | Where | How to use it elsewhere |
|---|---|---|
| Press glow: a soft light comes up under the finger, follows it, and spreads out as it fades. Small controls brighten all over; large ones only under the finger. | Clickable glass: `MaterialSurface`, `Button`, `IconButton`, `Chip`, `Card`, `ActionTile`, `ChoiceTile` | `val glow = rememberPressGlow(material)`, then `Modifier.pressGlow(glow).material(..., glow = glow)` |
| Lens: a thumb or indicator lifts into clear glass while held, swells, magnifies what is under it, and stretches as it moves. A tap still shows it for at least `Hold.Press`. | `Switch` and `Slider` thumbs (in any material), the `SegmentedControl` and `PillToggle` thumbs and the `DockBar` pill (in glass over a recorded page) | `LensScope` records the control and draws the lens over it; `rememberLensLift`, `Modifier.lens`, `Material.Lens` |
| Drag to choose: drag the thumb or pill and let go over a choice. | `Switch`, `SegmentedControl`, `DockBar` | — |
| Adaptive ink: words and icons on glass switch between light and dark ink to read on what shows through. A few pixels of what is behind are read off the main thread, at most every `Hold.Settle` and only after it changes. | `MaterialSurface` (so `DockBar`), `Island`, `Toast` | `val tone = rememberBackdropTone()`, `Modifier.material(..., tone = tone)`, and `TonedInk(tone) { content }` |

The springs are `Motion.LensLift`, `LensSettle`, `IndicatorLift`, `IndicatorSlide`, `GlowIn` and `GlowOut`; the lifted
sizes are `MotionScale.LensThumb`, `LensIndicator` and `LensTab`.

### Menus, sheets and alerts

| What | How it moves | Where |
|---|---|---|
| Menu morph | A droplet leaves the control and swells into the menu while the control shrinks after it, the two joined by one smoothed liquid outline until they part. The edge carries an extra lens and everything inside is blurred while in flight; the rows fade in, come into focus and settle from a slight zoom. Closing reverses it into the control, with a small recoil. Interrupted either way, it turns back from where it is. | `DropdownMenu`, `Popover`, `Select`, `SettingsMenuRow` (all through `MorphMotion` and `MorphSurface`) |
| Sheet | Asked to open or close, it moves over half a second on a spring with no overshoot, and the dim follows the same curve. Under the finger it follows exactly; pulled past open it resists, up to the status bar and at most 100 dp. Let go, it settles open or closed by where its speed would carry it, and a fast flick settles with a little overshoot. | `BottomSheet`, `Drawer` (through `SheetMotion`) |
| Alert | Arrives from 1.2 times its size as it fades up and the page dims, all over 404 ms on a spring with no overshoot; leaves by fading only. | `Dialog` (through `AlertMotion`) |

To let a menu carry its control into it, give the control a source and pass it on:

```kotlin
val opener = rememberMenuSource()
Box(Modifier.menuSource(opener)) {            // after the control's material, if it has one, passing that material
    IconButton(Icons.More, "More", onClick = { open = true })
    DropdownMenu(open, { open = false }, source = opener) { /* items */ }
}
```

Without a source the menu still grows out of the control, and the control simply stays where it is.

### Liquid controls

| Component | What it does | Motion |
|---|---|---|
| `ContextMenu` | Long-press an item to lift it: it grows a little as the page dims, a bar of reactions grows out of a bubble beside it, and its actions open below. Any choice sets it back down and then runs. | Opens on a spring of damping 0.8; closes on 0.85, quicker after an action. The reaction bar's pill and three trailing bubbles each have their own spring and start time (`ReactionMotion`). |
| `DropdownSubmenu` | A row in a `DropdownMenu` that opens a submenu as a panel of its own, with the row as its heading. | The panel grows out of the row and swings from the menu's opening point to its own top; its rows come in quickly and go slowly; the menu behind dims by half and settles back 3%. |
| `ToolbarGroup`, `ToolbarAction`, `BottomToolbar`, `TopBar` | Actions on glass, merged on one capsule or each on its own; a bottom bar; a top bar whose middle title surfaces as the page scrolls under it. | The capsule parts into pieces joined by liquid necks that break 80% of the way through (`Motion.ToolbarSeparate`). The title fades in, grows from 92% and sharpens from an 8 dp blur. |
| `Sidebar`, `SidebarRow`, `SidebarSectionHeader`, `NavigationMorph` | A glass column of navigation, and a bar of tabs that turns into it. | One piece of glass moves and reshapes between the two, going by way of a middle capsule when they are far apart; each side's content dissolves into the other's (`SidebarMotion`). |
| `ColorPicker` | A sheet to choose a colour from a grid of shades, a spectrum to drag across, or red, green and blue; with opacity and swatches. | |
| `Magnifier` | A glass lens over a finger, for a caret or selection handle. | Grows out of the caret, then lifts; trails the finger through a filter and a spring; stretches as the finger speeds up or slows down, never past about 30% (`LoupeMotion`). |
| `MessageBubble` | A message in a conversation, with a curl on the sender's side. | |
| `HorizontalScroller`, `Modifier.edgeToEdgeHorizontally` | A sideways row whose viewport reaches the screen's physical edges while its items line up with the page. | |
| `VolumeSlider` | A tall capsule that fills with white as the volume rises, with a speaker icon that reads on both halves. | Follows the finger, not the value coming back. |
| `AdaptiveSlider` | A slider across low, middle and high with a glass thumb, optionally snapping to the three. | The thumb swells to 1.3 and clears while held, and springs to where it was let go. |

`Modifier.liquidGlass` is the glass these share: any set of up to eight rounded shapes drawn as one liquid outline,
with necks growing between shapes that come close.

## Design rules

- **Units.** Every dimension is in dp: corner radii, spacing, padding, borders, heights and widths. Text sizes are in
  sp so they follow the user's font size setting. Physical pixels appear only where a drawing API needs them, converted
  from dp at that point (`toPx()`), never written by hand.
- **One source per kind of value.** Use the tokens rather than new numbers:
  - Corners: `AppCorners` (shapes, by role) and `Radii` (the dp scale they are built from), in `theme/Shape.kt`.
  - Spacing: `Spacing`, in `theme/Spacing.kt`: XXS 2, XS 4, XSPlus 6, SM 8, SMPlus 10, MD 12, MDPlus 14, LG 16,
    LGPlus 18, XL 20, XXL 24, XXXL 28, Huge 32 dp. The steps and names match `Radii`. Also used for the distances
    things travel as they animate.
  - Sizes: `Sizes`, in `theme/Sizes.kt`, by what they measure: `Icon`, `Control` (heights), `TouchTarget`, `Stroke`,
    `Elevation`, `Blur`, `Avatar`, `Thumbnail`, `Indicator`, `Layout`, `Chart` and `Gesture`. Components hold no dp
    numbers of their own.
  - Each component keeps short local names for the values it uses, such as `RowHeight` and `TagGap`. Each of
    these names points at a token, so its value is still set in one place.
  - Colours: `ColorTokens` (every role, with `Light` and `Dark` defaults), `Palette` (the raw values) and
    `Opacity` (every alpha), in `theme/ColorTokens.kt`. Components read roles through `MaterialTheme.colorScheme`
    and `AppTheme.colors`.
  - Text: `MaterialTheme.typography` for whole styles (defaults in `DefaultTypography`), and `AppFont`,
    `TextWeight`, `TextSize`, `Tracking` and `LineHeight` for single properties, in `theme/Type.kt`.
  - Motion, in `motion/Motion.kt`:
    - `Duration` (ms): Flash 90, Instant 120, Short 160, Brief 200, Standard 240, Moderate 280, Medium 320, Slow 400,
      Long 520, Slower 700; loops Spin 800, Sweep 1300, Shimmer 1400; Melt 2400 (up to MeltLongest 4000) and
      StoryPage 7000.
    - `Ease`: Out (the default), InOut, Linear, Accelerate (leaving) and Decelerate (arriving).
    - `Motion`: every spring (`SpringToken`, in stiffness and damping), base springs Snappy, Soft, Bouncy and Smooth
      and a spring per role (Press, Pane, Sheet, Overlay, ...), plus ready specs: `fade()`, `fadeAfter()`,
      `morphOut()`, `linear()`, `imageMelt()`, `pageOut()` and `pageIn()`.
    - `Stagger` (ms between list items): Tight 30, Standard 40, Loose 90.
    - `Hold` (ms waited or shown): Instant 90, Press 220 (tap or hold), Settle 400, Linger 700, Brief 1500
      (tooltips), Notice 3200 (toasts), Long 4500 (toasts with an action).
    - `MotionScale`: PressDeep 0.92, Press 0.95, PressLight 0.97, PressGrow 1.02, Appear 0.94, AppearSubtle 0.97,
      Pop 0.5, Collapsed 0.4.
  - Materials: `Material` and its presets, in `material/Material.kt`.
  - Icons: `Icons`, in `icon/Icons.kt`.
- **Continuous corners.** Rounded corners are `ContinuousCornerShape`: each corner eases out of its straight edges
  instead of meeting them with a circular arc, which reads softer at every size. `smoothing` (0 to 1, default 0.6)
  sets how far the ease reaches; 0 gives ordinary rounded corners. Circles and capsules stay exact. Material
  components pick the same corners up through the theme's shapes.

Corner roles cover buttons, cards, inputs, menus, sheets and dialogs, pills, chips, badges, navigation, lists,
media, floating elements, selection controls, pickers, dashboards, profiles, feedback, commerce, sign-in screens and
miscellaneous pieces (`AppCorners.Misc`). Pick the role that describes the element, so changing a role changes every
element that plays it.

## Re-theming

- Colours: `theme/ColorTokens.kt` (`ColorTokens.Light`, `ColorTokens.Dark`, `Palette`, `Opacity`). The named
  `Tone` palette is in `theme/Tone.kt`.
- Type and font: `theme/Type.kt` (`AppFont`, `TextWeight`, `TextSize`, `Tracking`, `LineHeight`,
  `defaultTypography`) and `res/font/`.
- Corners: `theme/Shape.kt` (`Radii` for the scale, `AppCorners` for the roles; `DEFAULT_CORNER_SMOOTHING` in
  `theme/ContinuousCornerShape.kt` for how soft they are).
- Spacing: `theme/Spacing.kt`. Sizes: `theme/Sizes.kt`. Text sizes: `TextSize` in `theme/Type.kt`.
- Motion: `motion/Motion.kt`. Change a token to retime every component that uses it; change a role spring in
  `Motion` (such as `Motion.Sheet`) to retune only that role.
- Materials: the presets and `LocalMaterial` defaults in `material/Material.kt`; how strongly each control acts
  (largest frost, lens reach and pull) at the bottom of the same file.
- Icons: add or edit entries in `icon/Icons.kt` (24 by 24 stroke SVG path data).

## Build and test

Point `local.properties` at your Android SDK (`sdk.dir=...`) or set `ANDROID_HOME`, then:

- Build: `./gradlew :designsystem:assembleRelease`
- Test: `./gradlew :designsystem:testDebugUnitTest`

## Requirements

- Android 13 (API 33) minimum, because glass refraction uses runtime shaders. Compile SDK 37.
- Kotlin 2.4, Android Gradle Plugin 9.5, Gradle 9.6 (wrapper included), JDK 17 to build. Unit tests run on Java 21,
  which Gradle downloads by itself.

## Dependencies

| Library | Why |
|---|---|
| Compose (BOM): ui, foundation, material3 | Everything is drawn with Compose |
| androidx.activity:activity-compose | Back handling in sheets and drawers |
| androidx.core:core-ktx | Bitmap helpers |
| androidx.palette | Reads colours from images |
| Coil 3 (coil-compose) | Loads images in the artwork components |
| JUnit 4, Robolectric (tests only) | Unit tests |

## Release the catalog APK

Push a version tag and GitHub Actions runs the unit tests, builds a signed release APK of the catalog, and publishes
it on the repository's Releases page, with notes listing the commits since the previous tag:

```
git tag v1.0.0
git push origin v1.0.0
```

A tag with a suffix (`v1.1.0-beta.1`) becomes a pre-release. The tag sets the app's version name and code. Every
release is signed with the same key, so a new version installs over the old one. The workflow reads the key from these
repository secrets: `SIGNING_KEYSTORE_BASE64` (the keystore file, base64), `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`. To build a signed release locally, put the same values in a
`keystore.properties` at the project root, with `SIGNING_KEYSTORE_PATH` pointing at the keystore file, then run
`./gradlew :catalog:assembleRelease`. Without that file, the release build is signed with the debug key.

## Licence

Apache License 2.0: free to use, change and ship, commercially or not. If you redistribute this work or something
built from it, keep the [LICENSE](LICENSE) and the [NOTICE](NOTICE) file, which credits the author and links back to
this repository.

The bundled Inter font (SIL OFL 1.1) and icon path data (MIT) keep their own licences; see
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
