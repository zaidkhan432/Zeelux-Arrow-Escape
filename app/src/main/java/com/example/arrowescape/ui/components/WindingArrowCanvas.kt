package com.example.arrowescape.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.arrowescape.engine.ArrowAnimState
import com.example.arrowescape.engine.ArrowStatus
import com.example.arrowescape.engine.DottedTrailPoint
import com.example.arrowescape.engine.EscapeParticle
import com.example.arrowescape.engine.GridPt
import com.example.arrowescape.engine.PtF
import com.example.arrowescape.engine.SnakePhysics
import com.example.arrowescape.engine.WindingArrow
import com.example.arrowescape.ui.theme.EscapeColors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val MIN_ZOOM = 1.0f
const val MAX_ZOOM = 5.0f

data class CanvasViewport(
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
) {
    val isZoomed: Boolean get() = zoom > 1.04f || abs(panX) > 4f || abs(panY) > 4f
}

/**
 * Minimalist winding-arrow puzzle canvas:
 * - Transparent background so the fixed parent background (color or gallery image) NEVER moves or zooms!
 * - Subtle dot grid revealing open cells
 * - Crisp continuous dark-navy (or white on dark themes) winding orthogonal lines with rounded corners
 * - Fading dotted trail left behind along exited arrows' original paths
 * - Guaranteed valid hint glow + directional exit guide arrow
 * - Vivid RED warning highlight on blocked arrows
 * - Smooth pinch-to-zoom (1.0x..4.5x) & pan with exact nearest-segment hit testing
 */
@Composable
fun WindingArrowCanvas(
    cols: Int,
    rows: Int,
    maskCells: Set<GridPt>,
    arrows: List<WindingArrow>,
    animStates: Map<Int, ArrowAnimState>,
    selectedArrowId: Int?,
    hintArrowId: Int?,
    dottedTrails: List<DottedTrailPoint>,
    particles: List<EscapeParticle>,
    accentHex: Long,
    isDarkBackground: Boolean,
    boardClockSec: Float,
    viewport: CanvasViewport,
    onViewportChange: (CanvasViewport) -> Unit,
    onArrowPressDown: (Int) -> Unit,
    onArrowPressCancel: () -> Unit,
    onArrowTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val latestArrows by rememberUpdatedState(arrows)
    val latestAnims by rememberUpdatedState(animStates)
    val latestViewport by rememberUpdatedState(viewport)
    val latestOnViewport by rememberUpdatedState(onViewportChange)
    val latestOnPressDown by rememberUpdatedState(onArrowPressDown)
    val latestOnCancel by rememberUpdatedState(onArrowPressCancel)
    val latestOnTap by rememberUpdatedState(onArrowTap)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("winding_arrow_canvas"),
    ) {
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 14.dp.toPx() }

        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val baseCell = remember(boxW, boxH, safeCols, safeRows, padPx) {
            min(
                (boxW - padPx * 2f).coerceAtLeast(64f) / safeCols,
                (boxH - padPx * 2f).coerceAtLeast(64f) / safeRows,
            )
        }

        val lineColor = remember(isDarkBackground) {
            if (isDarkBackground) Color(0xFFF8FAFC) else EscapeColors.InkNavy
        }
        val dotColor = remember(isDarkBackground) {
            if (isDarkBackground) Color(0xFF64748B).copy(alpha = 0.50f) else Color(0xFFCBD5E1).copy(alpha = 0.72f)
        }
        val accentColor = remember(accentHex) { Color(accentHex) }
        val trailColor = remember(isDarkBackground, accentColor) {
            if (isDarkBackground) Color(0xFF38BDF8) else accentColor
        }
        val hintColor = remember(isDarkBackground) {
            if (isDarkBackground) Color(0xFF38BDF8) else EscapeColors.HintBlue
        }

        val curCell by rememberUpdatedState(baseCell * latestViewport.zoom)
        val curOx by rememberUpdatedState((boxW - safeCols * baseCell * latestViewport.zoom) * 0.5f + latestViewport.panX)
        val curOy by rememberUpdatedState((boxH - safeRows * baseCell * latestViewport.zoom) * 0.5f + latestViewport.panY)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(safeCols, safeRows, boxW, boxH) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val gx = (down.position.x - curOx) / curCell
                        val gy = (down.position.y - curOy) / curCell
                        var hit = SnakePhysics.findTappedArrow(
                            tapGx = gx,
                            tapGy = gy,
                            arrows = latestArrows,
                            animStates = latestAnims,
                            maxDistCells = 0.50f,
                        )
                        var moved = 0f
                        var isMulti = false
                        if (hit != null) {
                            latestOnPressDown(hit.id)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val downCount = event.changes.count { it.pressed }
                            if (downCount >= 2) {
                                if (!isMulti && hit != null) latestOnCancel()
                                isMulti = true
                                hit = null

                                val zoomChg = event.calculateZoom()
                                val panChg = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                val vp = latestViewport
                                val newZoom = (vp.zoom * zoomChg).coerceIn(MIN_ZOOM, MAX_ZOOM)
                                val ratio = newZoom / vp.zoom
                                val cx = boxW * 0.5f
                                val cy = boxH * 0.5f
                                val maxPx = if (newZoom <= 1.01f) 0f else safeCols * baseCell * (newZoom - 1f) * 0.65f + boxW * 0.22f
                                val maxPy = if (newZoom <= 1.01f) 0f else safeRows * baseCell * (newZoom - 1f) * 0.65f + boxH * 0.22f
                                val nx = if (newZoom <= 1.01f) 0f else ((vp.panX + panChg.x) * ratio + (1f - ratio) * (centroid.x - cx)).coerceIn(-maxPx, maxPx)
                                val ny = if (newZoom <= 1.01f) 0f else ((vp.panY + panChg.y) * ratio + (1f - ratio) * (centroid.y - cy)).coerceIn(-maxPy, maxPy)
                                latestOnViewport(CanvasViewport(newZoom, nx, ny))
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (downCount == 1) {
                                val chg = event.changes.first()
                                val delta = chg.position - chg.previousPosition
                                moved += delta.getDistance()
                                if (moved > slop) {
                                    if (hit != null) {
                                        latestOnCancel()
                                        hit = null
                                    }
                                    if (!isMulti && latestViewport.zoom > 1.03f) {
                                        val vp = latestViewport
                                        val maxPx = safeCols * baseCell * (vp.zoom - 1f) * 0.65f + boxW * 0.22f
                                        val maxPy = safeRows * baseCell * (vp.zoom - 1f) * 0.65f + boxH * 0.22f
                                        latestOnViewport(
                                            vp.copy(
                                                panX = (vp.panX + delta.x).coerceIn(-maxPx, maxPx),
                                                panY = (vp.panY + delta.y).coerceIn(-maxPy, maxPy),
                                            )
                                        )
                                        chg.consume()
                                    }
                                }
                            } else {
                                if (!isMulti && moved <= slop && hit != null) {
                                    latestOnTap(hit.id)
                                } else {
                                    latestOnCancel()
                                }
                                break
                            }
                        }
                    }
                }
        ) {
            val cell = baseCell * viewport.zoom
            val bw = safeCols * cell
            val bh = safeRows * cell
            val ox = (size.width - bw) * 0.5f + viewport.panX
            val oy = (size.height - bh) * 0.5f + viewport.panY

            // Pale dot grid marking every mask cell
            val dotR = (cell * 0.085f).coerceIn(1.2f, 4.0f)
            for (pt in maskCells) {
                drawCircle(
                    color = dotColor,
                    radius = dotR,
                    center = Offset(ox + (pt.x + 0.5f) * cell, oy + (pt.y + 0.5f) * cell),
                )
            }

            // Temporary fading dotted trail left along exited arrows' original paths
            val trailR = (cell * 0.14f).coerceIn(1.8f, 6.2f)
            for (t in dottedTrails) {
                val frac = (t.life / t.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = trailColor.copy(alpha = frac * 0.52f),
                    radius = trailR * (0.55f + 0.45f * frac),
                    center = Offset(ox + t.x * cell, oy + t.y * cell),
                )
            }

            val strokeW = (cell * 0.175f).coerceIn(1.9f, 8.4f)
            val cornerR = cell * 0.22f
            val hintPulse = 0.5f + 0.5f * sin(boardClockSec * 5.2f)

            val layerError = ArrayList<Pair<WindingArrow, ArrowAnimState>>(2)
            val layerExit = ArrayList<Pair<WindingArrow, ArrowAnimState>>(4)
            var hintedPair: Pair<WindingArrow, ArrowAnimState>? = null

            for (arrow in arrows) {
                val st = animStates[arrow.id] ?: continue
                when (st.status) {
                    ArrowStatus.ESCAPED -> continue
                    ArrowStatus.ERROR_RED -> layerError.add(arrow to st)
                    ArrowStatus.EXITING -> layerExit.add(arrow to st)
                    ArrowStatus.IDLE -> {
                        if (arrow.id == hintArrowId || st.isHinted) {
                            hintedPair = arrow to st
                        } else {
                            val isSelected = arrow.id == selectedArrowId
                            drawWindingArrow(
                                arrow = arrow,
                                travelCells = 0f,
                                exitExt = 1f,
                                ox = ox,
                                oy = oy,
                                cell = cell,
                                strokeW = if (isSelected) strokeW * 1.18f else strokeW,
                                cornerR = cornerR,
                                color = if (isSelected) accentColor else lineColor,
                                nudgeX = 0f,
                                nudgeY = 0f,
                            )
                        }
                    }
                }
            }

            // Glowing hinted arrow + subtle directional exit guide
            hintedPair?.let { (arrow, _) ->
                // Subtle dashed directional exit ray from head toward the edge
                val headCenter = Offset(ox + (arrow.head.x + 0.5f) * cell, oy + (arrow.head.y + 0.5f) * cell)
                val rayLen = maxOf(safeCols, safeRows) * cell * 0.28f + cell * 2f
                val guideEnd = Offset(
                    headCenter.x + arrow.dir.dx * rayLen,
                    headCenter.y + arrow.dir.dy * rayLen,
                )
                drawLine(
                    color = hintColor.copy(alpha = 0.35f + 0.30f * hintPulse),
                    start = headCenter,
                    end = guideEnd,
                    strokeWidth = (strokeW * 0.55f).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.32f, cell * 0.28f), -boardClockSec * cell * 2.2f),
                )

                drawWindingArrow(
                    arrow = arrow,
                    travelCells = 0f,
                    exitExt = 1f,
                    ox = ox,
                    oy = oy,
                    cell = cell,
                    strokeW = strokeW * (1.95f + 0.35f * hintPulse),
                    cornerR = cornerR,
                    color = hintColor.copy(alpha = 0.28f + 0.18f * hintPulse),
                    nudgeX = 0f,
                    nudgeY = 0f,
                )
                drawWindingArrow(
                    arrow = arrow,
                    travelCells = 0f,
                    exitExt = 1f,
                    ox = ox,
                    oy = oy,
                    cell = cell,
                    strokeW = strokeW * 1.16f,
                    cornerR = cornerR,
                    color = hintColor,
                    nudgeX = 0f,
                    nudgeY = 0f,
                )
            }

            // Vivid RED blocked-arrow warning highlight
            for ((arrow, st) in layerError) {
                val nx = arrow.dir.dx * st.nudgeCells * cell
                val ny = arrow.dir.dy * st.nudgeCells * cell
                drawWindingArrow(
                    arrow = arrow,
                    travelCells = 0f,
                    exitExt = 1f,
                    ox = ox,
                    oy = oy,
                    cell = cell,
                    strokeW = strokeW * 1.80f,
                    cornerR = cornerR,
                    color = EscapeColors.ErrorRed.copy(alpha = 0.25f),
                    nudgeX = nx,
                    nudgeY = ny,
                )
                drawWindingArrow(
                    arrow = arrow,
                    travelCells = 0f,
                    exitExt = 1f,
                    ox = ox,
                    oy = oy,
                    cell = cell,
                    strokeW = strokeW * 1.08f,
                    cornerR = cornerR,
                    color = EscapeColors.ErrorRed,
                    nudgeX = nx,
                    nudgeY = ny,
                )
            }

            // Smoothly snaking escaping arrows
            for ((arrow, st) in layerExit) {
                drawWindingArrow(
                    arrow = arrow,
                    travelCells = st.travelCells,
                    exitExt = st.exitDistanceCells + 2f,
                    ox = ox,
                    oy = oy,
                    cell = cell,
                    strokeW = strokeW * 1.06f,
                    cornerR = cornerR,
                    color = lineColor,
                    nudgeX = 0f,
                    nudgeY = 0f,
                )
            }

            // Crisp minimal exit sparks
            for (p in particles) {
                val a = (p.life / p.maxLife).coerceIn(0f, 1f)
                val px = ox + p.x * cell
                val py = oy + p.y * cell
                val col = if (p.colorKey == 0) lineColor else accentColor
                drawCircle(
                    color = col.copy(alpha = a * 0.72f),
                    radius = (p.radius * cell).coerceAtLeast(1.5f),
                    center = Offset(px, py),
                )
            }
        }
    }
}

private fun DrawScope.drawWindingArrow(
    arrow: WindingArrow,
    travelCells: Float,
    exitExt: Float,
    ox: Float,
    oy: Float,
    cell: Float,
    strokeW: Float,
    cornerR: Float,
    color: Color,
    nudgeX: Float,
    nudgeY: Float,
) {
    val pts = SnakePhysics.sampleSnakePolyline(arrow, travelCells, exitExt)
    if (pts.size < 2) return

    fun toScreen(p: PtF) = Offset(ox + p.x * cell + nudgeX, oy + p.y * cell + nudgeY)

    val tip = toScreen(pts.last())
    val beforeTip = toScreen(pts[pts.lastIndex - 1])
    val dx = tip.x - beforeTip.x
    val dy = tip.y - beforeTip.y
    val angle = atan2(dy, dx)
    val headLen = (strokeW * 2.15f).coerceIn(4.8f, 22f)
    val headHalfW = headLen * 0.62f
    val shaftEnd = Offset(
        tip.x - cos(angle) * (headLen * 0.62f),
        tip.y - sin(angle) * (headLen * 0.62f),
    )

    val path = Path()
    path.moveTo(toScreen(pts.first()).x, toScreen(pts.first()).y)

    if (pts.size == 2) {
        path.lineTo(shaftEnd.x, shaftEnd.y)
    } else {
        for (i in 1 until pts.lastIndex) {
            val prev = pts[i - 1]
            val cur = pts[i]
            val next = pts[i + 1]
            val cScreen = toScreen(cur)
            if (SnakePhysics.hasCornerAt(prev, cur, next)) {
                val trimCells = SnakePhysics.cornerTrim(prev, cur, next, cornerR / cell)
                val pScreen = toScreen(prev)
                val nScreen = toScreen(next)
                val d1 = kotlin.math.hypot(cScreen.x - pScreen.x, cScreen.y - pScreen.y).coerceAtLeast(1e-4f)
                val d2 = kotlin.math.hypot(nScreen.x - cScreen.x, nScreen.y - cScreen.y).coerceAtLeast(1e-4f)
                val tPx = (trimCells * cell).coerceAtMost(min(d1, d2) * 0.48f)
                val startCorner = Offset(
                    cScreen.x - (cScreen.x - pScreen.x) / d1 * tPx,
                    cScreen.y - (cScreen.y - pScreen.y) / d1 * tPx,
                )
                val endCorner = Offset(
                    cScreen.x + (nScreen.x - cScreen.x) / d2 * tPx,
                    cScreen.y + (nScreen.y - cScreen.y) / d2 * tPx,
                )
                path.lineTo(startCorner.x, startCorner.y)
                path.quadraticTo(cScreen.x, cScreen.y, endCorner.x, endCorner.y)
            } else {
                path.lineTo(cScreen.x, cScreen.y)
            }
        }
        path.lineTo(shaftEnd.x, shaftEnd.y)
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    val baseCenter = Offset(tip.x - cos(angle) * headLen, tip.y - sin(angle) * headLen)
    val perpX = -sin(angle)
    val perpY = cos(angle)
    val leftWing = Offset(baseCenter.x + perpX * headHalfW, baseCenter.y + perpY * headHalfW)
    val rightWing = Offset(baseCenter.x - perpX * headHalfW, baseCenter.y - perpY * headHalfW)

    val headPath = Path().apply {
        moveTo(tip.x + cos(angle) * (headLen * 0.14f), tip.y + sin(angle) * (headLen * 0.14f))
        lineTo(leftWing.x, leftWing.y)
        lineTo(baseCenter.x + cos(angle) * (headLen * 0.18f), baseCenter.y + sin(angle) * (headLen * 0.18f))
        lineTo(rightWing.x, rightWing.y)
        close()
    }
    drawPath(headPath, color = color)
    drawPath(headPath, color = color, style = Stroke(width = (strokeW * 0.22f).coerceAtLeast(0.8f), join = StrokeJoin.Round))
}
