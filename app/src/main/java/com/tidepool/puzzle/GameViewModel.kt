package com.tidepool.puzzle

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tidepool.puzzle.game.Levels
import com.tidepool.puzzle.game.Puzzle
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

enum class CellMark { EMPTY, CROSS, PIECE }
enum class GameStatus { LOADING, PLAYING, WON, LOST }

sealed interface GameMode {
    data class Level(val number: Int) : GameMode
    data class Free(val size: Int) : GameMode
}

data class GameState(
    val mode: GameMode? = null,
    val puzzle: Puzzle? = null,
    val cells: List<CellMark> = emptyList(),
    val lives: Int = MAX_LIVES,
    val status: GameStatus = GameStatus.LOADING,
    val elapsed: Int = 0,
    val mistakeCell: Int? = null,
    /** Bumped on every mistake so the board re-flashes even on the same cell. */
    val mistakeCount: Int = 0,
    val canUndo: Boolean = false,
    val newBest: Boolean = false,
)

data class HomeState(
    val level: Int,
    val autoCross: Boolean,
    val bestTimes: Map<Int, Int>,
)

const val MAX_LIVES = 3

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val progress = Progress(app)

    private val _game = MutableStateFlow(GameState())
    val game: StateFlow<GameState> = _game.asStateFlow()

    private val _home = MutableStateFlow(readHome())
    val home: StateFlow<HomeState> = _home.asStateFlow()

    private val history = ArrayDeque<List<CellMark>>()
    private var loadJob: Job? = null
    private var timerJob: Job? = null
    private var dragTarget: CellMark? = null

    private fun readHome() = HomeState(
        level = progress.level,
        autoCross = progress.autoCross,
        bestTimes = Levels.FREE_PLAY_SIZES.mapNotNull { s -> progress.bestTime(s)?.let { s to it } }.toMap(),
    )

    fun setAutoCross(enabled: Boolean) {
        progress.autoCross = enabled
        _home.value = readHome()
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
                    is GameMode.Free -> Levels.randomPuzzle(mode.size)
                }
            }
            begin(mode, puzzle)
        }
    }

    /** Replay the current puzzle from scratch (used for Retry/Restart). */
    fun restart() {
        val s = _game.value
        val puzzle = s.puzzle ?: return
        begin(s.mode!!, puzzle)
    }

    fun next() {
        when (val mode = _game.value.mode) {
            is GameMode.Level -> start(GameMode.Level(mode.number + 1))
            is GameMode.Free -> start(GameMode.Free(mode.size))
            null -> Unit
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
                _game.update { if (it.status == GameStatus.PLAYING) it.copy(elapsed = it.elapsed + 1) else it }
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
        _game.value = s.copy(cells = s.cells.toMutableList().also { it[index] = next }, canUndo = true)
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
        _game.value = s.copy(cells = s.cells.toMutableList().also { it[index] = target }, canUndo = true)
    }

    /** Double-tap / long-press: place a crab. Wrong placements cost a life. */
    fun place(index: Int) {
        val s = _game.value
        val puzzle = s.puzzle ?: return
        if (s.status != GameStatus.PLAYING || s.cells[index] == CellMark.PIECE) return

        if (!puzzle.isSolutionCell(index)) {
            val lives = s.lives - 1
            _game.value = s.copy(
                cells = s.cells.toMutableList().also { it[index] = CellMark.CROSS },
                lives = lives,
                mistakeCell = index,
                mistakeCount = s.mistakeCount + 1,
                status = if (lives <= 0) GameStatus.LOST else GameStatus.PLAYING,
            )
            return
        }

        pushHistory()
        val cells = s.cells.toMutableList()
        cells[index] = CellMark.PIECE
        if (progress.autoCross) {
            for (j in cells.indices) {
                if (cells[j] == CellMark.EMPTY && puzzle.conflicts(index, j)) cells[j] = CellMark.CROSS
            }
        }
        val won = cells.count { it == CellMark.PIECE } == puzzle.size
        var newBest = false
        if (won) {
            timerJob?.cancel()
            when (val mode = s.mode) {
                is GameMode.Level -> if (mode.number >= progress.level) progress.level = mode.number + 1
                is GameMode.Free -> newBest = progress.recordTime(mode.size, s.elapsed)
                null -> Unit
            }
            _home.value = readHome()
        }
        _game.value = s.copy(
            cells = cells,
            canUndo = true,
            status = if (won) GameStatus.WON else GameStatus.PLAYING,
            newBest = newBest,
        )
    }

    fun undo() {
        val s = _game.value
        if (s.status != GameStatus.PLAYING || history.isEmpty()) return
        val prev = history.removeLast()
        _game.value = s.copy(cells = prev, canUndo = history.isNotEmpty())
    }
}
