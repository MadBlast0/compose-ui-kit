package com.example.designsystem.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** How far a continuous corner eases into its straight edges, from 0 (a plain circular arc) to 1. */
const val DEFAULT_CORNER_SMOOTHING = 0.6f

/**
 * A rectangle with continuous corners: each corner leaves its straight edges gradually along a curve rather than
 * switching abruptly into a circular arc, so the outline has no visible join. [smoothing] sets how far the easing
 * reaches into the edges: 0 draws ordinary rounded corners, 1 the longest ease. A corner whose ease would not fit in
 * the space available gives up smoothing first, then radius, so small shapes stay correct.
 *
 * It is a [CornerBasedShape], so anything that reads corner sizes from a shape (glass surfaces, for one) reads these.
 */
class ContinuousCornerShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val smoothing: Float = DEFAULT_CORNER_SMOOTHING,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = ContinuousCornerShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) return Outline.Rectangle(size.toRect())
        val ltr = layoutDirection == LayoutDirection.Ltr
        val topLeft = if (ltr) topStart else topEnd
        val topRight = if (ltr) topEnd else topStart
        val bottomRight = if (ltr) bottomEnd else bottomStart
        val bottomLeft = if (ltr) bottomStart else bottomEnd
        val budget = min(size.width, size.height) / 2f
        val path = Path()
        // Clockwise from the top edge: each corner is drawn in the frame of the top-right one, then turned into place.
        val corners = listOf(
            Offset(size.width, 0f) to topRight,
            Offset(size.width, size.height) to bottomRight,
            Offset(0f, size.height) to bottomLeft,
            Offset(0f, 0f) to topLeft,
        )
        corners.forEachIndexed { quarterTurns, (corner, radius) ->
            val segments = cornerSegments(radius.coerceAtMost(budget), smoothing, budget)
            fun place(point: Offset): Offset = corner + turn(point, quarterTurns)
            val start = place(segments.start)
            if (quarterTurns == 0) path.moveTo(start.x, start.y) else path.lineTo(start.x, start.y)
            for (curve in segments.curves) {
                val (c1, c2, end) = curve.map(::place)
                path.cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
            }
        }
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is ContinuousCornerShape &&
        topStart == other.topStart && topEnd == other.topEnd && bottomEnd == other.bottomEnd &&
        bottomStart == other.bottomStart && smoothing == other.smoothing

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        return 31 * result + smoothing.hashCode()
    }

    override fun toString(): String =
        "ContinuousCornerShape(topStart = $topStart, topEnd = $topEnd, bottomEnd = $bottomEnd, " +
            "bottomStart = $bottomStart, smoothing = $smoothing)"
}

/** A continuous-corner shape with every corner [radius]. */
fun ContinuousCornerShape(radius: Dp, smoothing: Float = DEFAULT_CORNER_SMOOTHING) =
    ContinuousCornerShape(CornerSize(radius), CornerSize(radius), CornerSize(radius), CornerSize(radius), smoothing)

/** A continuous-corner shape with its own radius at each corner. Start and end follow the layout direction. */
fun ContinuousCornerShape(
    topStart: Dp = 0.dp,
    topEnd: Dp = 0.dp,
    bottomEnd: Dp = 0.dp,
    bottomStart: Dp = 0.dp,
    smoothing: Float = DEFAULT_CORNER_SMOOTHING,
) = ContinuousCornerShape(
    CornerSize(topStart),
    CornerSize(topEnd),
    CornerSize(bottomEnd),
    CornerSize(bottomStart),
    smoothing,
)

/** A continuous-corner shape whose corners are [percent] of its shorter side; 50 makes a capsule. */
fun ContinuousCornerShape(percent: Int, smoothing: Float = DEFAULT_CORNER_SMOOTHING) =
    ContinuousCornerShape(CornerSize(percent), CornerSize(percent), CornerSize(percent), CornerSize(percent), smoothing)

/** One corner as cubic curves, relative to the corner point, in the frame of the top-right corner. */
private class CornerSegments(val start: Offset, val curves: List<List<Offset>>)

/**
 * The top-right corner of [radius], eased by [smoothing] within [budget] (half the shorter side), as offsets from the
 * corner point: it starts on the top edge, left of the corner, and ends on the right edge, below it. The curve runs
 * in a straight line into an easing curve, a circular arc, then the mirror image of the easing curve.
 */
private fun cornerSegments(radius: Float, smoothing: Float, budget: Float): CornerSegments {
    if (radius <= 0f) return CornerSegments(Offset.Zero, emptyList())
    // A corner whose ease would not fit keeps its radius and eases less.
    val s = smoothing.coerceIn(0f, min(1f, budget / radius - 1f).coerceAtLeast(0f))
    val reach = min((1f + s) * radius, budget)
    val arcDegrees = 90f * (1f - s)
    val arcChord = sin(radians(arcDegrees / 2f)) * radius * sqrt(2f)
    val alpha = (90f - arcDegrees) / 2f
    val p3ToP4 = radius * tan(radians(alpha / 2f))
    val beta = 45f * s
    val c = p3ToP4 * cos(radians(beta))
    val d = c * tan(radians(beta))
    val b = (reach - arcChord - c - d) / 3f
    val a = 2f * b

    // The circle the arc lies on, and the arc's ends, symmetric about the corner's diagonal.
    val centre = Offset(-radius, radius)
    val startAngle = radians(-90f + alpha)
    val sweep = radians(arcDegrees)
    val arcStart = centre + Offset(cos(startAngle), sin(startAngle)) * radius
    val arcEnd = centre + Offset(cos(startAngle + sweep), sin(startAngle + sweep)) * radius

    val start = Offset(-reach, 0f)
    val easeIn = listOf(Offset(-reach + a, 0f), Offset(-reach + a + b, 0f), arcStart)
    val handle = 4f / 3f * tan(sweep / 4f) * radius
    val arc = listOf(
        arcStart + tangent(startAngle) * handle,
        arcEnd - tangent(startAngle + sweep) * handle,
        arcEnd,
    )
    // The ease out mirrors the ease in across the corner's diagonal, run backwards.
    val easeOut = listOf(mirror(easeIn[1]), mirror(easeIn[0]), mirror(start))
    return CornerSegments(start, if (sweep > 0f) listOf(easeIn, arc, easeOut) else listOf(easeIn, easeOut))
}

private fun radians(degrees: Float): Float = degrees * PI.toFloat() / 180f

private fun tangent(angle: Float) = Offset(-sin(angle), cos(angle))

private fun mirror(point: Offset) = Offset(-point.y, -point.x)

/** [point] turned a quarter clockwise [times] times, on screen, where y runs down. */
private fun turn(point: Offset, times: Int): Offset {
    var turned = point
    repeat(times) { turned = Offset(-turned.y, turned.x) }
    return turned
}
