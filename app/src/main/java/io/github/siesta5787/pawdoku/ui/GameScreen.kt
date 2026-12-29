package io.github.siesta5787.pawdoku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.siesta5787.pawdoku.GameMode
import io.github.siesta5787.pawdoku.GameState
import io.github.siesta5787.pawdoku.GameStatus
import io.github.siesta5787.pawdoku.MAX_LIVES
import io.github.siesta5787.pawdoku.game.Difficulty
import io.github.siesta5787.pawdoku.ui.theme.Coral
import io.github.siesta5787.pawdoku.ui.theme.Ink
import io.github.siesta5787.pawdoku.ui.theme.Sea

fun formatTime(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
fun GameScreen(
    state: GameState,
    onBack: () -> Unit,
    onTap: (Int) -> Unit,
    onPlace: (Int) -> Unit,
    onDragStart: (Int) -> Unit,
    onDragOver: (Int) -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onApplyHint: () -> Unit,
    onDismissHint: () -> Unit,
    onRestart: () -> Unit,
    onNext: () -> Unit,
) {
    val title = when (val m = state.mode) {
        is GameMode.Level -> "Level ${m.number}"
        is GameMode.Free -> "Free play"
        is GameMode.Daily -> "Daily puzzle"
        null -> ""
    }
    val puzzle = state.puzzle
    val subtitle = puzzle?.let { "${it.size}×${it.size} · ${Difficulty.of(it.difficulty).label}" } ?: ""
    val playing = state.status == GameStatus.PLAYING
    val theme = LocalAnimalTheme.current

    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Home") }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = Ink.copy(alpha = 0.6f))
            }
            Spacer(Modifier.weight(1f))
            Text(formatTime(state.elapsed), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
        }
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(MAX_LIVES) { i ->
                Text("♥", fontSize = 26.sp, color = if (i < state.lives) Coral else Ink.copy(alpha = 0.2f))
            }
        }
    }

    // The board is always a square that fits the space it's given (never wider or taller).
    val board: @Composable (Modifier) -> Unit = { modifier ->
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, maxHeight).coerceAtMost(760.dp)
            if (state.status == GameStatus.LOADING || puzzle == null) {
                CircularProgressIndicator()
            } else {
                val hint = state.hint
                Board(
                    puzzle = puzzle,
                    cells = state.cells,
                    mistakeCell = state.mistakeCell?.takeIf { state.mistakeCount > 0 },
                    mistakes = state.mistakes,
                    focus = hint?.focus ?: emptySet(),
                    targets = hint?.targets ?: emptySet(),
                    onTap = onTap,
                    onPlace = onPlace,
                    onDragStart = onDragStart,
                    onDragOver = onDragOver,
                    modifier = Modifier.size(side),
                )
            }
        }
    }

    val controls: @Composable () -> Unit = {
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
            val hint = state.hint
            if (hint != null && playing) {
                HintCard(theme.fill(hint.message), onApplyHint, onDismissHint)
            } else {
                Text(
                    "Tap or drag to mark ✕  ·  Double-tap or hold to place a ${theme.piece}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onUndo, enabled = state.canUndo && playing) { Text("Undo") }
            OutlinedButton(onClick = onHint, enabled = playing && puzzle != null && state.hint == null) { Text("Hint") }
            OutlinedButton(onClick = onRestart, enabled = puzzle != null) { Text("Restart") }
        }
    }

    // Keep the board out of the system's edge-swipe (back gesture) zones so drags that
    // start on an edge cell aren't taken over by the system.
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val gestures = WindowInsets.systemGestures
    val edgeZone = with(density) {
        maxOf(gestures.getLeft(density, layoutDirection), gestures.getRight(density, layoutDirection)).toDp()
    }
    val screenPadding = 16.dp
    val boardInset = (edgeZone - screenPadding + 4.dp).coerceAtLeast(0.dp)

    BoxWithConstraints(Modifier.fillMaxSize().padding(screenPadding)) {
        val panelWidth = minOf(420.dp, maxWidth * 0.4f)
        if (maxWidth > maxHeight) {
            // Wide (tablet or phone held sideways): board on the left, everything else on the right.
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                board(Modifier.weight(1f).fillMaxHeight().padding(start = boardInset))
                Spacer(Modifier.width(24.dp))
                Column(
                    Modifier.width(panelWidth).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    header()
                    Spacer(Modifier.height(16.dp))
                    controls()
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max = 760.dp), horizontalAlignment = Alignment.CenterHorizontally) { header() }
                board(Modifier.weight(1f).fillMaxWidth().padding(horizontal = boardInset))
                Spacer(Modifier.height(12.dp))
                controls()
            }
        }
    }

    when (state.status) {
        GameStatus.WON -> WinDialog(state, onNext, onBack)
        GameStatus.LOST -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Out of lives") },
            text = { Text(state.endMessage) },
            confirmButton = { Button(onClick = onRestart) { Text("Retry") } },
            dismissButton = { TextButton(onClick = onBack) { Text("Home") } },
        )
        else -> Unit
    }
}

@Composable
private fun HintCard(message: String, onApply: () -> Unit, onDismiss: () -> Unit) {
    Surface(color = Sea.copy(alpha = 0.12f), shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Close") }
                TextButton(onClick = onApply) { Text("Show me") }
            }
        }
    }
}

@Composable
private fun WinDialog(state: GameState, onNext: () -> Unit, onBack: () -> Unit) {
    val lines = buildList {
        add("Solved in ${formatTime(state.elapsed)}" + if (state.newBest) " — a new best!" else "")
        add("Mistakes: ${MAX_LIVES - state.lives}   ·   Hints: ${state.hintsUsed}")
        if (state.mode is GameMode.Daily && state.streak > 0) {
            add("Daily streak: ${state.streak} day${if (state.streak == 1) "" else "s"}")
        }
        if (state.mode is GameMode.Free && state.hintsUsed > 0) add("Best times only count without hints.")
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(state.endMessage) },
        text = { Text(lines.joinToString("\n")) },
        confirmButton = {
            when (state.mode) {
                is GameMode.Level -> Button(onClick = onNext) { Text("Next level") }
                is GameMode.Free -> Button(onClick = onNext) { Text("New puzzle") }
                else -> Button(onClick = onBack) { Text("Home") }
            }
        },
        dismissButton = if (state.mode is GameMode.Daily) null else ({ TextButton(onClick = onBack) { Text("Home") } }),
    )
}
