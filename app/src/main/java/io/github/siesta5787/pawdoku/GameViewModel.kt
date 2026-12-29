package io.github.siesta5787.pawdoku

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.siesta5787.pawdoku.game.Deduction
import io.github.siesta5787.pawdoku.game.Difficulty
import io.github.siesta5787.pawdoku.game.Levels
import io.github.siesta5787.pawdoku.game.Logic
import io.github.siesta5787.pawdoku.game.Puzzle
import io.github.siesta5787.pawdoku.game.Stats
import io.github.siesta5787.pawdoku.ui.AnimalTheme
import io.github.siesta5787.pawdoku.ui.Cheers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class CellMark { EMPTY, CROSS, PIECE }
enum class GameStatus { LOADING, PLAYING, WON, LOST }

sealed interface GameMode {
    data class Level(val number: Int) : GameMode
    data class Free(val size: Int, val difficulty: Difficulty) : GameMode
    data class Daily(val epochDay: Long) : GameMode
}

data class GameState(
    val mode: GameMode? = null,
    val puzzle: Puzzle? = null,
    val cells: List<CellMark> = emptyList(),
    val lives: Int = MAX_LIVES,
    val status: GameStatus = GameStatus.LOADING,
    val elapsed: Int = 0,
    /** Last wrong placement, for the flash animation. */
    val mistakeCell: Int? = null,
    /** Bumped on every mistake so the board re-flashes even on the same cell. */
    val mistakeCount: Int = 0,
    /** Every wrong placement this game; drawn as red ✕. */
    val mistakes: Set<Int> = emptySet(),
    val hint: Deduction? = null,
    val hintsUsed: Int = 0,
    val canUndo: Boolean = false,
    val newBest: Boolean = false,
    /** Win title or lose text, picked once when the game ends. */
    val endMessage: String = "",
    val streak: Int = 0,
)

data class HomeState(
    val theme: AnimalTheme,
    val seenRules: Boolean,
    val playerName: String,
    val level: Int,
    val autoCross: Boolean,
    val freeDifficulty: Difficulty,
    /** Best free-play time per size, for [freeDifficulty]. */
    val bestTimes: Map<Int, Int>,
    val today: Long,
    val dailyTime: Int?,
    val dailyStreak: Int,
)

data class StatsState(
    val playerName: String,
    val stats: Stats,
    val levelsCompleted: Int,
    val dailyStreak: Int,
    val dailyBestStreak: Int,
    val today: Long,
    /** Last 7 days, oldest first: epoch day to solved? */
    val lastWeek: List<Pair<Long, Boolean>>,
)

const val MAX_LIVES = 3
const val MAX_NAME_LENGTH = 20

fun todayEpochDay(): Long {
    val cal = Calendar.getInstance()
    return Levels.epochDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val progress = Progress(app)

    private val _game = MutableStateFlow(GameState())
    val game: StateFlow<GameState> = _game.asStateFlow()

    private val _home = MutableStateFlow(readHome())
    val home: StateFlow<HomeState> = _home.asStateFlow()

    private val _stats = MutableStateFlow(readStats())
    val stats: StateFlow<StatsState> = _stats.asStateFlow()

    private fun readStats(): StatsState {
        val today = todayEpochDay()
        return StatsState(
            playerName = progress.playerName,
            stats = progress.stats.snapshot(),
            levelsCompleted = progress.level - 1,
            dailyStreak = progress.dailyStreak(today),
            dailyBestStreak = maxOf(progress.dailyBestStreak(), progress.dailyStreak(today)),
            today = today,
            lastWeek = (today - 6..today).map { it to (progress.dailyTime(it) != null) },
        )
    }

    fun resetStats() {
        progress.resetStats()
        refreshHome()
    }

    private val history = ArrayDeque<List<CellMark>>()
    private var loadJob: Job? = null
    private var timerJob: Job? = null
    private var dragTarget: CellMark? = null
    private var paused = false

    private fun readHome(): HomeState {
        val today = todayEpochDay()
        val diff = progress.freeDifficulty
        return HomeState(
            theme = progress.theme,
            seenRules = progress.seenRules,
            playerName = progress.playerName,
            level = progress.level,
            autoCross = progress.autoCross,
            freeDifficulty = diff,
            bestTimes = Levels.FREE_PLAY_SIZES.mapNotNull { s -> progress.bestTime(s, diff)?.let { s to it } }.toMap(),
            today = today,
            dailyTime = progress.dailyTime(today),
            dailyStreak = progress.dailyStreak(today),
        )
    }

    fun refreshHome() {
        _home.value = readHome()
        _stats.value = readStats()
    }

    fun setAutoCross(enabled: Boolean) {
        progress.autoCross = enabled
        refreshHome()
    }

    fun setPlayerName(name: String) {
        progress.playerName = name.trim().take(MAX_NAME_LENGTH)
        refreshHome()
    }

    private var lastWinMessage: String? = null
    private var lastLoseMessage: String? = null

    fun markRulesSeen() {
        progress.seenRules = true
        refreshHome()
    }

    fun setTheme(theme: AnimalTheme) {
        progress.theme = theme
        refreshHome()
    }

    fun setFreeDifficulty(difficulty: Difficulty) {
        progress.freeDifficulty = difficulty
        refreshHome()
    }

    /** Stops the clock while the app is in the background. */
    fun setPaused(value: Boolean) {
        paused = value
    }

    fun start(mode: GameMode) {
        loadJob?.cancel()
        timerJob?.cancel()
        history.clear()
        _game.value = GameState(mode = mode, status = GameStatus.LOADING)
        loadJob = viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                when (mode) {
                    is GameMode.Level -> Levels.puzzleFor(mode.number)
                    is GameMode.Free -> Levels.randomPuzzle(mode.size, mode.difficulty)
                    is GameMode.Daily -> Levels.daily(mode.epochDay)
                }
            }
            begin(mode, puzzle)
        }
    }

    /** Replay the current puzzle from scratch (Retry/Restart). */
    fun restart() {
        val s = _game.value
        val puzzle = s.puzzle ?: return
        begin(s.mode ?: return, puzzle)
    }

    fun next() {
        when (val mode = _game.value.mode) {
            is GameMode.Level -> start(GameMode.Level(mode.number + 1))
            is GameMode.Free -> start(mode)
            is GameMode.Daily, null -> Unit
        }
    }

    private fun begin(mode: GameMode, puzzle: Puzzle) {
        timerJob?.cancel()
        history.clear()
        _game.value = GameState(
            mode = mode,
            puzzle = puzzle,
            cells = List(puzzle.size * puzzle.size) { CellMark.EMPTY },
            status = GameStatus.PLAYING,
        )
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                if (!paused) _game.update { if (it.status == GameStatus.PLAYING) it.copy(elapsed = it.elapsed + 1) else it }
            }
        }
    }

    private fun pushHistory() {
        history.addLast(_game.value.cells)
        if (history.size > 200) history.removeFirst()
    }

    /** Single tap: toggle a ✕ marker. */
    fun tap(index: Int) {
        val s = _game.value
        if (s.status != GameStatus.PLAYING) return
        val next = when (s.cells[index]) {
            CellMark.EMPTY -> CellMark.CROSS
            CellMark.CROSS -> CellMark.EMPTY
            CellMark.PIECE -> return
        }
        pushHistory()
        _game.value = s.copy(cells = s.cells.toMutableList().also { it[index] = next }, canUndo = true, hint = null)
    }

    /** Dragging paints ✕ (or erases them, if the drag started on a ✕). */
    fun dragStart(index: Int) {
        val s = _game.value
        if (s.status != GameStatus.PLAYING) return
        dragTarget = when (s.cells[index]) {
            CellMark.EMPTY -> CellMark.CROSS
            CellMark.CROSS -> CellMark.EMPTY
            CellMark.PIECE -> null
        }
        if (dragTarget != null) {
            pushHistory()
            dragOver(index)
        }
    }

    fun dragOver(index: Int) {
        val target = dragTarget ?: return
        val s = _game.value
        if (s.status != GameStatus.PLAYING || s.cells[index] == CellMark.PIECE || s.cells[index] == target) return
        _game.value = s.copy(cells = s.cells.toMutableList().also { it[index] = target }, canUndo = true, hint = null)
    }

    /** Double-tap / long-press: place a piece. Wrong placements cost a life. */
    fun place(index: Int) {
        val s = _game.value
        val puzzle = s.puzzle ?: return
        if (s.status != GameStatus.PLAYING || s.cells[index] == CellMark.PIECE) return

        if (!puzzle.isSolutionCell(index)) {
            val lives = s.lives - 1
            val loseMessage = if (lives <= 0) {
                Cheers.lose(progress.theme, progress.playerName, lastLoseMessage).also { lastLoseMessage = it }
            } else ""
            _game.value = s.copy(
                endMessage = loseMessage,
                cells = s.cells.toMutableList().also { it[index] = CellMark.CROSS },
                lives = lives,
                mistakeCell = index,
                mistakeCount = s.mistakeCount + 1,
                mistakes = s.mistakes + index,
                hint = null,
                status = if (lives <= 0) GameStatus.LOST else GameStatus.PLAYING,
            )
            if (lives <= 0) {
                progress.stats.recordLoss(s.elapsed, MAX_LIVES, s.hintsUsed)
                refreshHome()
            }
            return
        }
        pushHistory()
        commitPiece(s, s.cells.toMutableList(), index)
    }

    private fun commitPiece(s: GameState, cells: MutableList<CellMark>, index: Int) {
        val puzzle = s.puzzle ?: return
        cells[index] = CellMark.PIECE
        if (progress.autoCross) {
            for (j in cells.indices) {
                if (cells[j] == CellMark.EMPTY && puzzle.conflicts(index, j)) cells[j] = CellMark.CROSS
            }
        }
        val won = cells.count { it == CellMark.PIECE } == puzzle.size
        var newBest = false
        var streak = 0
        if (won) {
            timerJob?.cancel()
            progress.stats.recordWin(
                size = puzzle.size,
                difficulty = Difficulty.of(puzzle.difficulty),
                seconds = s.elapsed,
                mistakes = MAX_LIVES - s.lives,
                hints = s.hintsUsed,
            )
            when (val mode = s.mode) {
                is GameMode.Level -> if (mode.number >= progress.level) progress.level = mode.number + 1
                is GameMode.Free -> if (s.hintsUsed == 0) newBest = progress.recordTime(mode.size, mode.difficulty, s.elapsed)
                is GameMode.Daily -> {
                    newBest = progress.recordDaily(mode.epochDay, s.elapsed)
                    streak = progress.dailyStreak(todayEpochDay().coerceAtLeast(mode.epochDay))
                }
                null -> Unit
            }
            refreshHome()
        }
        val winMessage = if (won) {
            Cheers.win(progress.theme, progress.playerName, flawless = s.lives == MAX_LIVES && s.hintsUsed == 0, avoid = lastWinMessage)
                .also { lastWinMessage = it }
        } else ""
        _game.value = s.copy(
            cells = cells,
            canUndo = true,
            hint = null,
            endMessage = winMessage,
            status = if (won) GameStatus.WON else GameStatus.PLAYING,
            newBest = newBest,
            streak = streak,
        )
    }

    /** First press shows the next logical step; pressing "Show me" applies it. */
    fun hint() {
        val s = _game.value
        val puzzle = s.puzzle ?: return
        if (s.status != GameStatus.PLAYING) return
        val pieces = s.cells.indices.filter { s.cells[it] == CellMark.PIECE }.toSet()
        val crossed = s.cells.indices.filter { s.cells[it] == CellMark.CROSS }.toSet()
        val d = Logic(puzzle).next(pieces, crossed) ?: return
        _game.value = s.copy(hint = d, hintsUsed = s.hintsUsed + 1)
    }

    fun applyHint() {
        val s = _game.value
        val d = s.hint ?: return
        if (s.status != GameStatus.PLAYING) return
        pushHistory()
        val cells = s.cells.toMutableList()
        d.unmark.forEach { cells[it] = CellMark.EMPTY }
        d.cross.forEach { if (cells[it] == CellMark.EMPTY) cells[it] = CellMark.CROSS }
        val place = d.place
        if (place != null) {
            commitPiece(s, cells, place)
        } else {
            _game.value = s.copy(cells = cells, canUndo = true, hint = null)
        }
    }

    fun dismissHint() {
        _game.update { it.copy(hint = null) }
    }

    fun undo() {
        val s = _game.value
        if (s.status != GameStatus.PLAYING || history.isEmpty()) return
        val prev = history.removeLast()
        _game.value = s.copy(cells = prev, canUndo = history.isNotEmpty(), hint = null)
    }
}
