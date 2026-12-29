package io.github.siesta5787.pawdoku.game

import kotlin.random.Random

enum class Difficulty(val label: String, val levels: IntRange) {
    EASY("Easy", 1..2),
    MEDIUM("Medium", 3..3),
    HARD("Hard", 4..4);

    companion object {
        fun of(level: Int) = entries.firstOrNull { level in it.levels } ?: HARD
    }
}

/** Fixed, deterministic puzzles: level N and the daily puzzle for a date are the same for everyone. */
object Levels {
    val FREE_PLAY_SIZES = 5..9

    fun sizeFor(level: Int): Int = when {
        level <= 5 -> 5
        level <= 15 -> 6
        level <= 30 -> 7
        level <= 50 -> 8
        else -> 9
    }

    /** Technique levels allowed for a level number: ramps up, with a harder puzzle every few levels. */
    fun difficultyFor(level: Int): IntRange = when {
        level <= 3 -> 1..1
        level <= 5 -> 1..2
        level <= 15 -> if (level % 5 == 0) 3..3 else 2..3
        level <= 30 -> if (level % 5 == 0) 4..4 else 2..3
        level <= 50 -> if (level % 4 == 0) 4..4 else 3..3
        else -> if (level % 3 == 0) 4..4 else 3..4
    }

    fun puzzleFor(level: Int): Puzzle =
        rated(Random(level * 1_000_003L + 17), sizeFor(level), difficultyFor(level))

    fun randomPuzzle(size: Int, difficulty: Difficulty, seed: Long = System.nanoTime()): Puzzle =
        rated(Random(seed), size, difficulty.levels)

    /** Daily puzzle: 7×7 Medium on weekdays, 8×8 Hard at the weekend. [epochDay] = days since 1970-01-01. */
    fun daily(epochDay: Long): Puzzle {
        val weekend = isWeekend(epochDay)
        return rated(Random(epochDay * 7919L + 3), if (weekend) 8 else 7, if (weekend) 4..4 else 3..3)
    }

    fun isWeekend(epochDay: Long): Boolean {
        val dow = Math.floorMod(epochDay + 4, 7L) // 0 = Sunday (1970-01-01 was a Thursday)
        return dow == 0L || dow == 6L
    }

    /** Days since 1970-01-01 for a civil date (month 1..12). Avoids java.time, which needs API 26. */
    fun epochDay(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1 else year
        val era = Math.floorDiv(y, 400)
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468
    }

    /**
     * Generate until the logic rating falls in [range]. Puzzles that need guessing are never returned;
     * if the range is never hit, the closest logic-solvable puzzle is used.
     */
    fun rated(random: Random, size: Int, range: IntRange): Puzzle {
        val gen = Generator(random)
        var best: Puzzle? = null
        var bestDistance = Int.MAX_VALUE
        repeat(400) {
            val p = gen.generate(size)
            val level = Logic(p).rate().level
            if (level in range) return p.withDifficulty(level)
            if (level < Rating.UNSOLVABLE) {
                val d = if (level < range.first) range.first - level else level - range.last
                if (d < bestDistance) {
                    bestDistance = d
                    best = p.withDifficulty(level)
                }
            }
        }
        return best ?: error("no logic-solvable $size×$size puzzle found")
    }
}
