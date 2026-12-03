package com.example.designsystem.theme

import androidx.compose.ui.unit.dp

/**
 * Every fixed size in the design system, in dp, by what it measures. Spacing is in [Spacing], corner radii in [Radii]
 * and text sizes in [TextSize]; everything else a component is sized by comes from here.
 */
object Sizes {

    /** Icon glyphs. */
    object Icon {
        val XS = 14.dp
        val SM = 16.dp
        val MD = 18.dp
        val Default = 20.dp
        val LG = 22.dp
        val XL = 24.dp
        val XXL = 26.dp
    }

    /** Heights of controls and rows: buttons, fields, list rows, bars. */
    object Control {
        val XS = 28.dp
        val SM = 32.dp
        val MD = 36.dp
        val Default = 40.dp
        val LG = 44.dp
        val XL = 48.dp
        val XXL = 52.dp

        /** A full-width bar, such as a navigation bar. */
        val Bar = 64.dp
    }

    /** The smallest area a finger can reliably hit. */
    object TouchTarget {
        val Minimum = 44.dp
        val Comfortable = 48.dp
    }

    /** Line widths: borders, dividers and drawn strokes. */
    object Stroke {
        val Hairline = 0.5.dp
        val Thin = 1.dp
        val Regular = 1.5.dp
        val Medium = 2.dp
        val Thick = 2.5.dp

        /** A short bar that marks a selection or progress, such as a tab indicator. */
        val Indicator = 3.dp
    }

    /** Shadow depths, from barely lifted to floating. */
    object Elevation {
        val XS = 1.dp
        val SM = 6.dp
        val MD = 8.dp
        val LG = 12.dp
        val XL = 24.dp
    }

    /** Blur radii for frosted surfaces and soft edges. */
    object Blur {
        val XS = 4.dp
        val SM = 6.dp
        val MD = 10.dp
        val LG = 16.dp
        val XL = 22.dp
        val Huge = 48.dp
    }

    object Avatar {
        val SM = 28.dp
        val MD = 36.dp
        val LG = 48.dp
        val StatusDot = 12.dp
    }

    /** Square images and icon tiles. */
    object Thumbnail {
        val SM = 48.dp
        val MD = 56.dp
        val LG = 76.dp
    }

    /** Small marks: dots, swatches, progress tracks, the sheet grabber and the tooltip arrow. */
    object Indicator {
        val TinyDot = 4.dp
        val Dot = 6.dp
        val ActiveDotWidth = 18.dp
        val Swatch = 10.dp
        val Badge = 18.dp
        val ProgressBar = 6.dp
        val SliderTrack = 5.dp
        val SliderThumbRadius = 8.dp
        val RadioDotRadius = 5.dp
        val GrabberWidth = 36.dp
        val GrabberHeight = 4.dp
        val ArrowWidth = 10.dp
        val ArrowHeight = 5.dp
        val Particle = 2.dp

        /** The bar under the selected tab. */
        val TabIndicatorWidth = 32.dp

        /** The moving segment of an indeterminate loading line. */
        val LoadingSegment = 44.dp

        /** A chunky bar, such as a storage breakdown. */
        val Bar = 12.dp
    }

    /** Widths that bound whole surfaces on large screens. */
    object Layout {
        val SheetMaxWidth = 520.dp
        val DrawerMaxWidth = 360.dp
        val DialogMaxWidth = 340.dp
        val PopoverMinWidth = 260.dp
        val MenuMinWidth = 200.dp
        val ContextMenuWidth = 238.dp
        val HeroSplitHeight = 168.dp
    }

    object Chart {
        val Height = 176.dp
        val DonutSize = 208.dp
        val DonutThickness = 24.dp
        val MaxBarWidth = 28.dp
        val CellMin = 9.dp
        val CellMax = 15.dp
        val CellGap = 3.dp
        val DayLabelWidth = 30.dp
        val MonthLabelHeight = 18.dp
        val Dash = 4.dp
        val SliceLift = 6.dp
    }

    /** How far a finger travels before a gesture counts, and how near an edge it must start. */
    object Gesture {
        val Overdrag = 28.dp
        val Threshold = 40.dp
        val EdgeZone = 56.dp
    }
}
