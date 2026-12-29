package io.github.siesta5787.pawdoku.game

/** Minimal key-value storage, so stats logic can be tested without Android. */
interface KeyValueStore {
    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)
    fun getLong(key: String, default: Long): Long
    fun putLong(key: String, value: Long)
    fun remove(keys: Collection<String>)
}

data class DifficultyStats(val solved: Int, val bestTime: Int?, val averageTime: Int?)

data class Stats(
    val solved: Int,
    val lost: Int,
    /** Solved with no mistakes and no hints. */
    val flawless: Int,
    val totalSeconds: Long,
    val hintsUsed: Int,
    val mistakes: Int,
    val byDifficulty: Map<Difficulty, DifficultyStats>,
    /** Fastest solve per grid size, in any mode. */
    val bestBySize: Map<Int, Int>,
) {
    /** Percentage of finished games that were solved, or null before any game ends. */
    val winRate: Int? get() = if (solved + lost == 0) null else (100 * solved + (solved + lost) / 2) / (solved + lost)
}

/** Lifetime stats across levels, free play and daily puzzles. */
class StatsRecorder(private val kv: KeyValueStore) {

    fun recordWin(size: Int, difficulty: Difficulty, seconds: Int, mistakes: Int, hints: Int) {
        val secs = seconds.coerceAtLeast(1)
        inc(SOLVED)
        if (mistakes == 0 && hints == 0) inc(FLAWLESS)
        addTotals(secs, mistakes, hints)
        inc(solvedKey(difficulty))
        kv.putLong(timeKey(difficulty), kv.getLong(timeKey(difficulty), 0) + secs)
        keepBest(bestKey(difficulty), secs)
        keepBest(sizeKey(size), secs)
    }

    fun recordLoss(seconds: Int, mistakes: Int, hints: Int) {
        inc(LOST)
        addTotals(seconds.coerceAtLeast(0), mistakes, hints)
    }

    fun snapshot(): Stats = Stats(
        solved = kv.getInt(SOLVED, 0),
        lost = kv.getInt(LOST, 0),
        flawless = kv.getInt(FLAWLESS, 0),
        totalSeconds = kv.getLong(TIME, 0),
        hintsUsed = kv.getInt(HINTS, 0),
        mistakes = kv.getInt(MISTAKES, 0),
        byDifficulty = Difficulty.entries.associateWith { d ->
            val n = kv.getInt(solvedKey(d), 0)
            DifficultyStats(
                solved = n,
                bestTime = kv.getInt(bestKey(d), 0).takeIf { it > 0 },
                averageTime = if (n == 0) null else (kv.getLong(timeKey(d), 0) / n).toInt(),
            )
        },
        bestBySize = SIZES.mapNotNull { s -> kv.getInt(sizeKey(s), 0).takeIf { it > 0 }?.let { s to it } }.toMap(),
    )

    fun reset() {
        kv.remove(
            listOf(SOLVED, LOST, FLAWLESS, TIME, HINTS, MISTAKES) +
                Difficulty.entries.flatMap { listOf(solvedKey(it), timeKey(it), bestKey(it)) } +
                SIZES.map { sizeKey(it) },
        )
    }

    private fun inc(key: String) = kv.putInt(key, kv.getInt(key, 0) + 1)

    private fun addTotals(seconds: Int, mistakes: Int, hints: Int) {
        kv.putLong(TIME, kv.getLong(TIME, 0) + seconds)
        kv.putInt(MISTAKES, kv.getInt(MISTAKES, 0) + mistakes)
        kv.putInt(HINTS, kv.getInt(HINTS, 0) + hints)
    }

    private fun keepBest(key: String, seconds: Int) {
        val best = kv.getInt(key, 0)
        if (best == 0 || seconds < best) kv.putInt(key, seconds)
    }

    private companion object {
        val SIZES = 4..Generator.MAX_SIZE
        const val SOLVED = "st_solved"
        const val LOST = "st_lost"
        const val FLAWLESS = "st_flawless"
        const val TIME = "st_time"
        const val HINTS = "st_hints"
        const val MISTAKES = "st_mistakes"
        fun solvedKey(d: Difficulty) = "st_solved_${d.name}"
        fun timeKey(d: Difficulty) = "st_time_${d.name}"
        fun bestKey(d: Difficulty) = "st_best_${d.name}"
        fun sizeKey(size: Int) = "st_best_size_$size"
    }
}
