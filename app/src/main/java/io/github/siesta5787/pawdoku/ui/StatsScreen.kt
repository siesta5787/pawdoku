package io.github.siesta5787.pawdoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.siesta5787.pawdoku.StatsState
import io.github.siesta5787.pawdoku.game.Difficulty
import io.github.siesta5787.pawdoku.game.Levels
import io.github.siesta5787.pawdoku.ui.theme.Ink
import io.github.siesta5787.pawdoku.ui.theme.Sea
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Compact duration: 45s, 12m, 3h 05m. */
fun formatDuration(seconds: Long): String = when {
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60}m"
    else -> "%dh %02dm".format(seconds / 3600, (seconds % 3600) / 60)
}

private val Muted = Ink.copy(alpha = 0.65f)
private val Tabular = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun StatsScreen(state: StatsState, onBack: () -> Unit, onReset: () -> Unit) {
    val s = state.stats
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) { Text("‹ Home") }
            Text(if (state.playerName.isBlank()) "Stats" else "${state.playerName}'s stats", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
        }

        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Hero figure: the one number this screen leads with.
            Spacer(Modifier.height(16.dp))
            Text("%,d".format(s.solved), fontSize = 56.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text("Puzzles solved", style = MaterialTheme.typography.bodyMedium, color = Muted)
            Spacer(Modifier.height(20.dp))

            TileRow(
                "Flawless" to "%,d".format(s.flawless),
                "Win rate" to (s.winRate?.let { "$it%" } ?: "—"),
                "Play time" to formatDuration(s.totalSeconds),
            )

            Section("Daily puzzle")
            TileRow(
                "Current streak" to days(state.dailyStreak),
                "Best streak" to days(state.dailyBestStreak),
            )
            Spacer(Modifier.height(12.dp))
            WeekStrip(state)

            Section("By difficulty")
            StatsTable(
                header = listOf("", "Solved", "Best", "Average"),
                rows = Difficulty.entries.map { d ->
                    val ds = s.byDifficulty.getValue(d)
                    listOf(d.label, "%,d".format(ds.solved), ds.bestTime.time(), ds.averageTime.time())
                },
            )

            Section("Best time by size")
            StatsTable(
                header = listOf("") + Levels.FREE_PLAY_SIZES.map { "$it×$it" },
                rows = listOf(listOf("Best") + Levels.FREE_PLAY_SIZES.map { s.bestBySize[it].time() }),
            )

            Section("Totals")
            StatsTable(
                header = null,
                rows = listOf(
                    listOf("Levels completed", "%,d".format(state.levelsCompleted)),
                    listOf("Puzzles lost", "%,d".format(s.lost)),
                    listOf("Mistakes made", "%,d".format(s.mistakes)),
                    listOf("Hints used", "%,d".format(s.hintsUsed)),
                ),
            )

            Spacer(Modifier.height(24.dp))
            TextButton(onClick = { confirmReset = true }) { Text("Reset stats", color = Muted) }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset stats?") },
            text = { Text("This clears your solve counts, times and best streak. Your level progress and daily history are kept.") },
            confirmButton = { Button(onClick = { onReset(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

private fun Int?.time() = this?.let { formatTime(it) } ?: "—"
private fun days(n: Int) = if (n == 1) "1 day" else "$n days"

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(28.dp))
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}

@Composable
private fun TileRow(vararg tiles: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((label, value) in tiles) StatTile(label, value, Modifier.weight(1f))
    }
}

/** Stat tile: label (sentence case) above a semibold value, both in text inks. */
@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    Surface(color = Sea.copy(alpha = 0.08f), shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Muted, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1)
        }
    }
}

/** Last 7 days. Solved days get a filled dot with a check, so state never relies on colour alone. */
@Composable
private fun WeekStrip(state: StatsState) {
    val dayLetter = SimpleDateFormat("EEEEE", Locale.getDefault())
    val dayName = SimpleDateFormat("EEEE", Locale.getDefault())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for ((day, solved) in state.lastWeek) {
            val date = Date(day * 86_400_000L + 43_200_000L)
            val isToday = day == state.today
            val label = (if (isToday) "Today" else dayName.format(date)) + if (solved) ": solved" else ": not solved"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(40.dp).clearAndSetSemantics { contentDescription = label },
            ) {
                Text(
                    dayLetter.format(date),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) Ink else Muted,
                )
                Spacer(Modifier.height(4.dp))
                val dot = Modifier.size(30.dp)
                Box(
                    if (solved) dot.background(Sea, CircleShape)
                    else dot.border(if (isToday) 2.dp else 1.dp, Ink.copy(alpha = if (isToday) 0.6f else 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (solved) Text("✓", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Simple table; numeric columns use tabular figures so they align. */
@Composable
private fun StatsTable(header: List<String>?, rows: List<List<String>>) {
    Surface(color = Sea.copy(alpha = 0.05f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            if (header != null) {
                TableRow(header, header = true)
                HorizontalDivider(color = Ink.copy(alpha = 0.12f))
            }
            rows.forEachIndexed { i, row ->
                if (i > 0) HorizontalDivider(color = Ink.copy(alpha = 0.06f))
                TableRow(row, header = false)
            }
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, header: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { i, cell ->
            val first = i == 0
            Text(
                cell,
                modifier = Modifier.weight(if (first && cells.size > 2) 1.3f else 1f),
                textAlign = if (first) TextAlign.Start else TextAlign.End,
                style = (if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium).merge(Tabular),
                color = if (header) Muted else Ink,
                fontWeight = if (first && !header) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}
