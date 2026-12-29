package io.github.siesta5787.pawdoku

import android.content.Context
import androidx.core.content.edit
import io.github.siesta5787.pawdoku.game.Difficulty
import io.github.siesta5787.pawdoku.ui.AnimalTheme

/** Local progress, stored in SharedPreferences. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt("level", 1)
        set(value) = prefs.edit { putInt("level", value) }

    var autoCross: Boolean
        get() = prefs.getBoolean("auto_cross", true)
        set(value) = prefs.edit { putBoolean("auto_cross", value) }

    var freeDifficulty: Difficulty
        get() = Difficulty.entries.getOrNull(prefs.getInt("free_difficulty", 1)) ?: Difficulty.MEDIUM
        set(value) = prefs.edit { putInt("free_difficulty", value.ordinal) }

    var seenRules: Boolean
        get() = prefs.getBoolean("seen_rules", false)
        set(value) = prefs.edit { putBoolean("seen_rules", value) }

    var theme: AnimalTheme
        get() = AnimalTheme.entries.getOrNull(prefs.getInt("theme", 0)) ?: AnimalTheme.DOGS
        set(value) = prefs.edit { putInt("theme", value.ordinal) }

    fun bestTime(size: Int, difficulty: Difficulty): Int? =
        prefs.getInt("best_${size}_${difficulty.name}", 0).takeIf { it > 0 }

    /** Returns true if [seconds] is a new best. */
    fun recordTime(size: Int, difficulty: Difficulty, seconds: Int): Boolean {
        val best = bestTime(size, difficulty)
        if (best != null && seconds >= best) return false
        prefs.edit { putInt("best_${size}_${difficulty.name}", seconds.coerceAtLeast(1)) }
        return true
    }

    fun dailyTime(epochDay: Long): Int? = prefs.getInt("daily_$epochDay", 0).takeIf { it > 0 }

    /** Current streak of consecutive daily puzzles solved, as of [today]. */
    fun dailyStreak(today: Long): Int {
        val last = prefs.getLong("daily_last", Long.MIN_VALUE)
        return if (last >= today - 1) prefs.getInt("daily_streak", 0) else 0
    }

    /** Records a daily solve. Returns true if it's the first solve or a better time. */
    fun recordDaily(epochDay: Long, seconds: Int): Boolean {
        val previous = dailyTime(epochDay)
        val last = prefs.getLong("daily_last", Long.MIN_VALUE)
        prefs.edit {
            if (previous == null || seconds < previous) putInt("daily_$epochDay", seconds.coerceAtLeast(1))
            if (epochDay > last) {
                val streak = if (last == epochDay - 1) prefs.getInt("daily_streak", 0) + 1 else 1
                putInt("daily_streak", streak)
                putLong("daily_last", epochDay)
            }
        }
        return previous == null || seconds < previous
    }
}
