package com.tidepool.puzzle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tidepool.puzzle.GameMode
import com.tidepool.puzzle.GameState
import com.tidepool.puzzle.GameStatus
import com.tidepool.puzzle.MAX_LIVES
import com.tidepool.puzzle.ui.theme.Coral
import com.tidepool.puzzle.ui.theme.Ink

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
    onRestart: () -> Unit,
    onNext: () -> Unit,
) {
    val title = when (val m = state.mode) {
        is GameMode.Level -> "Level ${m.number}"
        is GameMode.Free -> "Free play ${m.size}×${m.size}"
        null -> ""
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Home") }
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(formatTime(state.elapsed), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
        }
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(MAX_LIVES) { i ->
                Text("♥", fontSize = 26.sp, color = if (i < state.lives) Coral else Ink.copy(alpha = 0.2f))
            }
        }

        Box(Modifier.fillMaxWidth().widthIn(max = 520.dp).weight(1f, fill = false), contentAlignment = Alignment.Center) {
            val puzzle = state.puzzle
            if (state.status == GameStatus.LOADING || puzzle == null) {
                CircularProgressIndicator(Modifier.padding(48.dp))
            } else {
                Board(
                    puzzle = puzzle,
                    cells = state.cells,
                    mistakeCell = state.mistakeCell?.takeIf { state.mistakeCount > 0 },
                    onTap = onTap,
                    onPlace = onPlace,
                    onDragStart = onDragStart,
                    onDragOver = onDragOver,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Tap or drag to mark ✕  ·  Double-tap or hold to place a crab",
            style = MaterialTheme.typography.bodySmall,
            color = Ink.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onUndo, enabled = state.canUndo && state.status == GameStatus.PLAYING) { Text("Undo") }
            OutlinedButton(onClick = onRestart, enabled = state.puzzle != null) { Text("Restart") }
        }
    }

    when (state.status) {
        GameStatus.WON -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Every crab has a pool!") },
            text = {
                Text(
                    "Solved in ${formatTime(state.elapsed)}" +
                        (if (state.newBest) " — a new best time!" else "") +
                        "\nMistakes: ${MAX_LIVES - state.lives}",
                )
            },
            confirmButton = { Button(onClick = onNext) { Text(if (state.mode is GameMode.Level) "Next level" else "New puzzle") } },
            dismissButton = { TextButton(onClick = onBack) { Text("Home") } },
        )
        GameStatus.LOST -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Out of lives") },
            text = { Text("The crabs got crabby. Try this puzzle again?") },
            confirmButton = { Button(onClick = onRestart) { Text("Retry") } },
            dismissButton = { TextButton(onClick = onBack) { Text("Home") } },
        )
        else -> Unit
    }
}
