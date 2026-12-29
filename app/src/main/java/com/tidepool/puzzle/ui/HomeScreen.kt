package com.tidepool.puzzle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tidepool.puzzle.HomeState
import com.tidepool.puzzle.game.Levels
import com.tidepool.puzzle.ui.theme.Ink
import com.tidepool.puzzle.ui.theme.Sea

@Composable
fun HomeScreen(
    state: HomeState,
    onPlayLevel: (Int) -> Unit,
    onFreePlay: (Int) -> Unit,
    onAutoCross: (Boolean) -> Unit,
) {
    var showRules by rememberSaveable { mutableStateOf(state.level == 1) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        HermitCrab(Modifier.size(140.dp))
        Text("Tidepool", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = Sea)
        Text(
            "Give every hermit crab a pool of its own.",
            style = MaterialTheme.typography.bodyLarge,
            color = Ink.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))

        val size = Levels.sizeFor(state.level)
        Button(onClick = { onPlayLevel(state.level) }, modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(56.dp)) {
            Text("Play level ${state.level}  ·  $size×$size", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(28.dp))
        Text("Free play", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in Levels.FREE_PLAY_SIZES) {
                OutlinedButton(onClick = { onFreePlay(s) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$s×$s")
                        Text(
                            state.bestTimes[s]?.let { formatTime(it) } ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = Ink.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Auto-mark ✕", style = MaterialTheme.typography.bodyLarge)
                Text("Cross out blocked cells after placing a crab", style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.6f))
            }
            Switch(checked = state.autoCross, onCheckedChange = onAutoCross)
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { showRules = true }) { Text("How to play") }
    }

    if (showRules) RulesDialog(onDismiss = { showRules = false })
}

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How to play") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• Every coloured pool needs exactly one hermit crab.")
                Text("• Only one crab per row and one per column.")
                Text("• Crabs are loners: no two may touch, not even diagonally.")
                Text("• Placing a crab in the wrong spot costs a ♥. Lose all three and you start over.")
                Text("Tap or drag to mark cells with ✕. Double-tap or hold a cell to place a crab. Every puzzle has exactly one solution, and you can reach it by logic alone.")
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Got it") } },
    )
}
