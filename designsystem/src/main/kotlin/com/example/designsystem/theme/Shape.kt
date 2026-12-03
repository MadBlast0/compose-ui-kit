package com.example.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The radius scale every corner in the design system is built from, in dp. Use these where a component needs a
 * radius as a number (a drawing, a size-dependent shape); use [AppCorners] where it needs a shape.
 */
object Radii {
    val None = 0.dp
    val XXS = 2.dp
    val XS = 4.dp
    val XSPlus = 6.dp
    val SM = 8.dp
    val SMPlus = 10.dp
    val MD = 12.dp
    val MDPlus = 14.dp
    val LG = 16.dp
    val LGPlus = 18.dp
    val XL = 20.dp
    val XLPlus = 22.dp
    val XXL = 24.dp
    val XXXL = 28.dp
    val Huge = 32.dp
    val Massive = 36.dp

    /**
     * The radius of each tier of surface, outermost first. Every inner radius is the one around it less the padding
     * between them ([concentric]), so nested corners share a centre and the gap between them stays even all round.
     */
    object Tier {
        /** Sheets, dialogs, drawers and the largest cards: the surfaces closest to the screen's own corners. */
        val Surface = Massive

        /** Cards, setting groups, menus, popovers, alerts and toasts. */
        val Container = XXXL

        /** Things inside a container: a field, a thumbnail, a selected row. */
        val Element = LG

        /** Small marks inside elements: a checkbox, a badge, a heatmap cell. */
        val Mark = XSPlus

        /** The floating dock. */
        val Dock = XLPlus
    }
}

/**
 * The radius of a shape set [inset] inside one of radius [outer], so the two are concentric: they share a centre,
 * and the gap between them is the same along the straight edges and round the corners. Never below [minimum], so a
 * deeply nested shape keeps a visible curve. This is the rule platform design guides give for nested shapes.
 */
fun concentric(outer: Dp, inset: Dp, minimum: Dp = Radii.SM): Dp = (outer - inset).coerceAtLeast(minimum)

/**
 * The corner radius that content placed here should use to sit concentric in the surface around it, or null where
 * nothing around it has said. Surfaces that pad their content ([ProvideContainer]) set it to their radius less that
 * padding.
 */
val LocalContainerRadius = compositionLocalOf<Dp?> { null }

/** Tells [content], set [padding] inside a surface of corner [radius], which radius keeps it concentric. */
@Composable
fun ProvideContainer(radius: Dp, padding: Dp, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContainerRadius provides concentric(radius, padding), content = content)
}

/**
 * [standalone]'s radius on its own, or, inside a surface that has said ([ProvideContainer]), the radius concentric
 * with it, whichever is smaller, so a card inside a card follows the outer one's curve.
 */
@Composable
@ReadOnlyComposable
fun nestedRadius(standalone: Dp): Dp = LocalContainerRadius.current?.let { minOf(it, standalone) } ?: standalone

private fun continuous(radius: Dp) = ContinuousCornerShape(radius)

/**
 * Every corner shape in the design system, by role. Rounded corners are continuous ([ContinuousCornerShape]): each
 * eases out of its edges instead of meeting them with a circular arc. Circles and capsules stay exact.
 *
 * Pick the role that describes the element (`AppCorners.Cards.Standard`, `AppCorners.Inputs.SearchField`) rather than
 * a size, so changing a role here changes every element that plays it.
 */
object AppCorners {

    // Base scale

    val None: Shape = RectangleShape
    val XS = continuous(Radii.XS)
    val SM = continuous(Radii.SM)
    val MD = continuous(Radii.MD)
    val LG = continuous(Radii.LG)
    val XL = continuous(Radii.XL)
    val XXL = continuous(Radii.XXL)
    val XXXL = continuous(Radii.XXXL)
    val Huge = continuous(Radii.Huge)
    val Massive = continuous(Radii.Massive)

    val Circle: Shape = CircleShape
    val Capsule: Shape = ContinuousCornerShape(percent = 50)

    // The tiers (see Radii.Tier). Roles below pick one; inner roles are concentric with the tier around them.

    private val Surface = continuous(Radii.Tier.Surface)
    private val Container = continuous(Radii.Tier.Container)
    private val Element = continuous(Radii.Tier.Element)
    private val Mark = continuous(Radii.Tier.Mark)

    /** A row or highlight set a small inset inside a container, concentric with it. */
    private val InContainer = continuous(concentric(Radii.Tier.Container, Spacing.SM))

    /** Controls are capsules, as on current phone platforms: their radius is half their height at any size. */
    object Buttons {
        val Primary = AppCorners.Capsule
        val Secondary = AppCorners.Capsule
        val Tertiary = AppCorners.Capsule
        val Small = AppCorners.Capsule
        val Large = AppCorners.Capsule
        val Icon = AppCorners.Capsule
        val Floating = AppCorners.Capsule
        val Capsule = AppCorners.Capsule
        val Segmented = AppCorners.Capsule
    }

    object Cards {
        val Standard = Container
        val Small = Container
        val Large = Surface
        val Featured = Surface
        val Elevated = Container
        val Outlined = Container
        val Horizontal = Container
        val Compact = continuous(Radii.XL)
        val Profile = Surface
        val Statistics = Container
        val Product = Container
        val Media = Container
    }

    object Inputs {
        val TextField = continuous(Radii.LGPlus)
        val OutlinedTextField = continuous(Radii.LGPlus)
        val FilledTextField = continuous(Radii.LGPlus)
        val SearchBar = Capsule
        val SearchField = Capsule
        val PasswordField = continuous(Radii.LGPlus)
        val NumberField = continuous(Radii.LGPlus)
        val MultilineField = continuous(Radii.LGPlus)
        val CommentField = continuous(Radii.LGPlus)
        val DatePickerField = continuous(Radii.LGPlus)
        val DropdownField = continuous(Radii.LGPlus)
        val FormContainer = Container
    }

    object Menus {
        val Dropdown = Container
        val DropdownItem = InContainer
        val Popup = Container
        val ContextMenu = Container
        val OverflowMenu = Container
        val SelectionMenu = Container
        val Submenu = Container
        val Autocomplete = Container
        val CommandMenu = Container
        val Tooltip = continuous(Radii.MD)
    }

    object Sheets {
        val BottomSheet = ContinuousCornerShape(topStart = Radii.Tier.Surface, topEnd = Radii.Tier.Surface)
        val ModalBottomSheet = ContinuousCornerShape(topStart = Radii.Tier.Surface, topEnd = Radii.Tier.Surface)
        val PersistentSheet = ContinuousCornerShape(topStart = Radii.Tier.Surface, topEnd = Radii.Tier.Surface)
        val FullScreenSheet = ContinuousCornerShape(topStart = Radii.Tier.Surface, topEnd = Radii.Tier.Surface)
        val Dialog = Surface
        val AlertDialog = Surface
        val ConfirmationDialog = Surface
        val ActionSheet = Surface
        val Drawer = Surface

        /** A drawer that slides in from the start edge: rounded only on its inner (end) side. */
        val DrawerFromStart = ContinuousCornerShape(topEnd = Radii.Tier.Surface, bottomEnd = Radii.Tier.Surface)

        /** A drawer that slides in from the end edge: rounded only on its inner (start) side. */
        val DrawerFromEnd = ContinuousCornerShape(topStart = Radii.Tier.Surface, bottomStart = Radii.Tier.Surface)
        val SidePanel = Surface
    }

    object Pills {
        val Standard = Capsule
        val Filter = Capsule
        val Choice = Capsule
        val Suggestion = Capsule
        val Status = Capsule
        val Notification = Capsule
        val Counter = Capsule
        val Tag = Capsule
        val Category = Capsule
        val Label = Capsule
    }

    object Chips {
        val Standard = Capsule
        val Filter = Capsule
        val Input = Capsule
        val Assist = Capsule
        val Suggestion = Capsule
    }

    object Badges {
        val Standard = Capsule
        val Small = Capsule
        val Status = Capsule
        val Count = Capsule
        val Dot = Circle
    }

    object Navigation {
        val BottomBar = None
        val NavigationRail = None
        val NavigationDrawer = Surface
        val NavigationItem = InContainer
        val SelectedItem = InContainer
        val TabIndicator = Capsule
        val TabItem = Capsule
        val TopBar = None

        /** The floating dock. */
        val FloatingNavBar = continuous(Radii.Tier.Dock)
        val BottomNavigationPill = Capsule
    }

    object Lists {
        val Container = AppCorners.Container
        val Group = AppCorners.Container
        val GroupedList = AppCorners.Container
        val ListItem = InContainer
        val SelectedItem = InContainer
        val ExpandableItem = InContainer
        val Accordion = AppCorners.Container
        val Section = AppCorners.Container
        val Table = AppCorners.Container
        val TableHeader = InContainer
    }

    object Media {
        val Thumbnail = continuous(Radii.MD)
        val Image = Element
        val LargeImage = Container
        val HeroImage = Surface
        val Video = Container
        val VideoPlayer = Container
        val Gallery = Container
        val Carousel = Container
        val Avatar = Circle
        val ProfileImage = Circle
        val Banner = Container
        val Cover = Surface
    }

    object Floating {
        val FAB = Capsule
        val ExtendedFAB = Capsule
        val MiniFAB = Circle
        val FloatingToolbar = Capsule
        val FloatingPanel = Surface
        val FloatingCard = Container
        val FloatingMenu = Container
        val Snackbar = Container
        val Toast = Container
    }

    object Selection {
        val Checkbox = Mark
        val RadioButton = Circle
        val Switch = Capsule
        val SwitchThumb = Circle
        val SliderTrack = Capsule
        val SliderThumb = Circle
        val ProgressTrack = Capsule
        val ProgressIndicator = Capsule
        val SegmentedControl = Capsule
        val SegmentedItem = Capsule
    }

    object Pickers {
        val DatePicker = Surface
        val DatePickerDialog = Surface
        val TimePicker = Surface
        val Calendar = Container
        val CalendarDay = Circle
        val CalendarSelectedDay = Circle
        val YearSelector = Capsule
        val WheelPicker = Container
        val ColorPicker = Element
    }

    object Dashboard {
        val Widget = Container
        val LargeWidget = Surface
        val SmallWidget = Container
        val MetricCard = Container
        val ChartCard = Container
        val GraphContainer = Container
        val StatisticsCard = Container
        val InfoPanel = Container
        val EmptyState = Container

        /** One square of a heatmap or calendar grid. */
        val GridCell = continuous(Radii.XS)
    }

    object Profile {
        val Avatar = Circle
        val ProfileCard = Surface
        val AccountCard = Container
        val ProfileHeader = Container
        val CoverImage = Container
        val AccountMenu = Container
        val ProfileAction = Capsule
    }

    object Feedback {
        val Notification = Container
        val NotificationCard = Container
        val Banner = Container
        val Snackbar = Container
        val Toast = Container
        val ErrorMessage = Container
        val SuccessMessage = Container
        val WarningMessage = Container
        val Tooltip = continuous(Radii.MD)
    }

    object Commerce {
        val ProductCard = Container
        val ProductImage = Element
        val PriceTag = Capsule
        val CartButton = Capsule
        val CartCard = Container
        val QuantityButton = Capsule
        val CheckoutCard = Container
        val PaymentCard = Container
        val Coupon = Element
        val RatingBadge = Capsule
    }

    object Authentication {
        val LoginCard = Surface
        val SignupCard = Surface
        val OTPField = continuous(Radii.MD)
        val AuthButton = Capsule
        val SocialButton = Capsule
        val WelcomeCard = Surface
    }

    object Misc {
        val QRCode = Element
        val CodeBlock = Element
        val MapCard = Container
        val MapMarker = Circle
        val LocationCard = Container
        val Attachment = Element
        val FileCard = Container
        val UploadArea = Container
        val LoadingSkeleton = continuous(Radii.MD)
        val EmptyPlaceholder = Container

        /** The small handle at the top of a sheet. */
        val Grabber = Capsule
    }
}

/** Material's shape roles, so Material components inherit the same continuous corners. */
internal val AppShapes = Shapes(
    extraSmall = ContinuousCornerShape(Radii.XS),
    small = ContinuousCornerShape(Radii.SM),
    medium = ContinuousCornerShape(Radii.MD),
    large = ContinuousCornerShape(Radii.LG),
    extraLarge = ContinuousCornerShape(Radii.XXXL),
)
