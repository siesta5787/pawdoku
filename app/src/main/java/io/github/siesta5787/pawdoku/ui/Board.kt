package io.github.siesta5787.pawdoku.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.siesta5787.pawdoku.CellMark
import io.github.siesta5787.pawdoku.game.Puzzle
import io.github.siesta5787.pawdoku.ui.theme.Ink
import io.github.siesta5787.pawdoku.ui.theme.Mistake
import io.github.siesta5787.pawdoku.ui.theme.Sea

@Composable
fun Board(
    puzzle: Puzzle,
    cells: List<CellMark>,
    mistakeCell: Int?,
    mistakes: Set<Int>,
    focus: Set<Int>,
    targets: Set<Int>,
    onTap: (Int) -> Unit,
    onPlace: (Int) -> Unit,
    onDragStart: (Int) -> Unit,
    onDragOver: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = puzzle.size
    val theme = LocalAnimalTheme.current
    val tap by rememberUpdatedState(onTap)
    val place by rememberUpdatedState(onPlace)
    /** [cell, uptime] of the last single tap, for double-tap detection. */
    val lastTap = remember { longArrayOf(-1L, 0L) }
    val dragStart by rememberUpdatedState(onDragStart)
    val dragOver by rememberUpdatedState(onDragOver)

    fun cellAt(offset: Offset, area: IntSize): Int? {
        val cs = area.width.toFloat() / n
        val c = (offset.x / cs).toInt()
        val r = (offset.y / cs).toInt()
        return if (offset.x >= 0 && offset.y >= 0 && r in 0 until n && c in 0 until n) r * n + c else null
    }

    // Brief red flash on the cell where a wrong piece was placed.
    val flash = remember { Animatable(0f) }
    LaunchedEffect(mistakeCell) {
        if (mistakeCell != null) {
            flash.snapTo(1f)
            flash.animateTo(0f, androidx.compose.animation.core.tween(700))
        }
    }

    Canvas(
        modifier
            .aspectRatio(1f)
            .pointerInput(puzzle) {
                // No onDoubleTap here: that would delay every single tap by the double-tap timeout.
                // Instead the ✕ toggles instantly, and a second tap on the same cell within the
                // timeout places a piece.
                val doubleTapMs = viewConfiguration.doubleTapTimeoutMillis
                detectTapGestures(
                    onTap = { o ->
                        val cell = cellAt(o, size)
                        if (cell != null) {
                            val now = SystemClock.uptimeMillis()
                            if (cell == lastTap[0].toInt() && now - lastTap[1] <= doubleTapMs) {
                                lastTap[0] = -1
                                place(cell)
                            } else {
                                lastTap[0] = cell.toLong()
                                lastTap[1] = now
                                tap(cell)
                            }
                        }
                    },
                    onLongPress = { o -> cellAt(o, size)?.let(place) },
                )
            }
            .pointerInput(puzzle) {
                detectDragGestures(
                    onDragStart = { o -> cellAt(o, size)?.let(dragStart) },
                    onDrag = { change, _ -> cellAt(change.position, size)?.let(dragOver) },
                )
            },
    ) {
        val cs = size.width / n
        val thin = 1.dp.toPx()
        val thick = 3.dp.toPx()

        for (i in 0 until n * n) {
            val tl = Offset(puzzle.col(i) * cs, puzzle.row(i) * cs)
            drawRect(theme.regionColor(puzzle.region(i)), tl, Size(cs, cs))
            if (i == mistakeCell && flash.value > 0f) {
                drawRect(Mistake.copy(alpha = 0.6f * flash.value), tl, Size(cs, cs))
            }
        }
        for (k in 1 until n) {
            drawLine(Ink.copy(alpha = 0.18f), Offset(k * cs, 0f), Offset(k * cs, size.height), thin)
            drawLine(Ink.copy(alpha = 0.18f), Offset(0f, k * cs), Offset(size.width, k * cs), thin)
        }
        // Region borders.
        for (r in 0 until n) for (c in 0 until n) {
            val i = r * n + c
            if (c < n - 1 && puzzle.region(i) != puzzle.region(i + 1)) {
                drawLine(Ink, Offset((c + 1) * cs, r * cs), Offset((c + 1) * cs, (r + 1) * cs), thick, StrokeCap.Square)
            }
            if (r < n - 1 && puzzle.region(i) != puzzle.region(i + n)) {
                drawLine(Ink, Offset(c * cs, (r + 1) * cs), Offset((c + 1) * cs, (r + 1) * cs), thick, StrokeCap.Square)
            }
        }
        drawRect(Ink, style = Stroke(thick * 1.5f))

        // Hint spotlight: dim everything except the cells that explain the step.
        if (focus.isNotEmpty() || targets.isNotEmpty()) {
            for (i in 0 until n * n) {
                if (i !in focus && i !in targets && cells[i] != CellMark.PIECE) {
                    drawRect(Ink.copy(alpha = 0.28f), Offset(puzzle.col(i) * cs, puzzle.row(i) * cs), Size(cs, cs))
                }
            }
            val inset = thick * 1.2f
            for (i in targets) {
                drawRoundRect(
                    Sea,
                    topLeft = Offset(puzzle.col(i) * cs + inset, puzzle.row(i) * cs + inset),
                    size = Size(cs - 2 * inset, cs - 2 * inset),
                    cornerRadius = CornerRadius(cs * 0.15f),
                    style = Stroke(thick),
                )
            }
        }

        for (i in cells.indices) {
            val center = Offset((puzzle.col(i) + 0.5f) * cs, (puzzle.row(i) + 0.5f) * cs)
            when (cells[i]) {
                CellMark.CROSS -> {
                    val d = cs * 0.13f
                    val color = if (i in mistakes) Mistake else Ink.copy(alpha = 0.55f)
                    drawLine(color, center + Offset(-d, -d), center + Offset(d, d), cs * 0.05f, StrokeCap.Round)
                    drawLine(color, center + Offset(-d, d), center + Offset(d, -d), cs * 0.05f, StrokeCap.Round)
                }
                CellMark.PIECE -> theme.drawPiece(this, center, cs * 0.95f)
                CellMark.EMPTY -> Unit
            }
        }
    }
}
