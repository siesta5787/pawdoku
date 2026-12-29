package io.github.siesta5787.pawdoku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.siesta5787.pawdoku.HomeState
import io.github.siesta5787.pawdoku.MAX_NAME_LENGTH
import io.github.siesta5787.pawdoku.game.Difficulty
import io.github.siesta5787.pawdoku.game.Levels
import io.github.siesta5787.pawdoku.ui.theme.Ink
import io.github.siesta5787.pawdoku.ui.theme.Sea
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: HomeState,
    onPlayLevel: (Int) -> Unit,
    onPlayDaily: (Long) -> Unit,
    onFreePlay: (Int) -> Unit,
    onFreeDifficulty: (Difficulty) -> Unit,
    onAutoCross: (Boolean) -> Unit,
    onTheme: (AnimalTheme) -> Unit,
    onRulesSeen: () -> Unit,
    onStats: () -> Unit,
    onPlayerName: (String) -> Unit,
) {
    var editingName by rememberSaveable { mutableStateOf(false) }
    val theme = state.theme
    var showRules by rememberSaveable { mutableStateOf(!state.seenRules) }
    val wide = Modifier.widthIn(max = 400.dp).fillMaxWidth()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimalPiece(theme, Modifier.size(110.dp))
        Text("Pawdoku", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = Sea)
        Text(
            theme.tagline,
            style = MaterialTheme.typography.bodyLarge,
            color = Ink.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = { editingName = true }) {
            Text(if (state.playerName.isBlank()) "Add your name" else "Hi, ${state.playerName}!  ✎")
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in AnimalTheme.entries) {
                FilterChip(
                    selected = t == theme,
                    onClick = { onTheme(t) },
                    label = { Text(t.label) },
                    leadingIcon = { AnimalPiece(t, Modifier.size(28.dp)) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        val size = Levels.sizeFor(state.level)
        Button(onClick = { onPlayLevel(state.level) }, modifier = wide.height(56.dp)) {
            Text("Play level ${state.level}  ·  $size×$size", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(16.dp))
        DailyCard(state, onPlayDaily, wide)

        Spacer(Modifier.height(24.dp))
        Text("Free play", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (d in Difficulty.entries) {
                FilterChip(selected = d == state.freeDifficulty, onClick = { onFreeDifficulty(d) }, label = { Text(d.label) })
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in Levels.FREE_PLAY_SIZES) {
                OutlinedButton(onClick = { onFreePlay(s) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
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

        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = wide) {
            Column(Modifier.weight(1f)) {
                Text("Auto-mark ✕", style = MaterialTheme.typography.bodyLarge)
                Text("Cross out blocked cells after placing a ${theme.piece}", style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.6f))
            }
            Switch(checked = state.autoCross, onCheckedChange = onAutoCross)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showRules = true }) { Text("How to play") }
            TextButton(onClick = onStats) { Text("Stats") }
        }
    }

    if (editingName) {
        NameDialog(
            current = state.playerName,
            onSave = { onPlayerName(it); editingName = false },
            onDismiss = { editingName = false },
        )
    }
    if (showRules) RulesDialog(theme, onDismiss = { showRules = false; onRulesSeen() })
}

@Composable
private fun DailyCard(state: HomeState, onPlayDaily: (Long) -> Unit, modifier: Modifier) {
    val date = remember(state.today) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(state.today * 86_400_000L + 43_200_000L))
    }
    val weekend = Levels.isWeekend(state.today)
    Surface(color = Sea.copy(alpha = 0.10f), shape = RoundedCornerShape(20.dp), modifier = modifier) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Daily puzzle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "$date · " + if (weekend) "8×8 Hard" else "7×7 Medium",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.copy(alpha = 0.7f),
                )
                val status = state.dailyTime?.let { "Solved in ${formatTime(it)} ✓" } ?: "Not solved yet"
                val streak = if (state.dailyStreak > 0) "  ·  Streak ${state.dailyStreak}" else ""
                Text(status + streak, style = MaterialTheme.typography.bodySmall, color = Sea)
            }
            Button(onClick = { onPlayDaily(state.today) }) { Text(if (state.dailyTime == null) "Play" else "Replay") }
        }
    }
}

@Composable
private fun NameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What's your name?") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(MAX_NAME_LENGTH) },
                singleLine = true,
                placeholder = { Text("Your name") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(text) }),
            )
        },
        confirmButton = { Button(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = {
            Row {
                if (current.isNotBlank()) TextButton(onClick = { onSave("") }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
fun RulesDialog(theme: AnimalTheme, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How to play") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• Every coloured ${theme.region} needs exactly one ${theme.piece}.")
                Text("• Only one ${theme.piece} per row and one per column.")
                Text("• ${theme.apartRule}")
                Text("• Placing a ${theme.piece} in the wrong spot costs a ♥. Lose all three and you start over.")
                Text("Tap or drag to mark cells with ✕. Double-tap or hold a cell to place a ${theme.piece}. Stuck? Hint shows the next logical step. Every puzzle has exactly one solution, and you can reach it by logic alone.")
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Got it") } },
    )
}
