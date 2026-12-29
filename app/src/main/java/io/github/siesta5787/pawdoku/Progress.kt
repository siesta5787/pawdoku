package io.github.siesta5787.pawdoku

import android.content.Context
import androidx.core.content.edit
import io.github.siesta5787.pawdoku.game.Difficulty
import io.github.siesta5787.pawdoku.game.KeyValueStore
import io.github.siesta5787.pawdoku.game.StatsRecorder
import io.github.siesta5787.pawdoku.ui.AnimalTheme

/** Local progress, stored in SharedPreferences. */
class Progress(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    val stats = StatsRecorder(this)

    override fun getInt(key: String, default: Int) = prefs.getInt(key, default)
    override fun putInt(key: String, value: Int) = prefs.edit { putInt(key, value) }
    override fun getLong(key: String, default: Long) = prefs.getLong(key, default)
    override fun putLong(key: String, value: Long) = prefs.edit { putLong(key, value) }
    override fun remove(keys: Collection<String>) = prefs.edit { keys.forEach { remove(it) } }

    var level: Int
        get() = prefs.getInt("level", 1)
        set(value) = prefs.edit { putInt("level", value) }

    var autoCross: Boolean
        get() = prefs.getBoolean("auto_cross", true)
        set(value) = prefs.edit { putBoolean("auto_cross", value) }

    var freeDifficulty: Difficulty
        get() = Difficulty.entries.getOrNull(prefs.getInt("free_difficulty", 1)) ?: Difficulty.MEDIUM
        set(value) = prefs.edit { putInt("free_difficulty", value.ordinal) }

    /** Optional player name, used in greetings. Stored only on this device. */
    var playerName: String
        get() = prefs.getString("player_name", "") ?: ""
        set(value) = prefs.edit { putString("player_name", value) }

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

    fun dailyBestStreak(): Int = prefs.getInt("daily_best_streak", 0)

    /** Clears lifetime stats and free-play best times (keeps level progress and daily history). */
    fun resetStats() {
        stats.reset()
        remove(Difficulty.entries.flatMap { d -> (4..10).map { "best_${it}_${d.name}" } } + "daily_best_streak")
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
                if (streak > prefs.getInt("daily_best_streak", 0)) putInt("daily_best_streak", streak)
                putLong("daily_last", epochDay)
            }
        }
        return previous == null || seconds < previous
    }
}
