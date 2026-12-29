package com.tidepool.puzzle

import android.content.Context
import androidx.core.content.edit

/** Local progress, stored in SharedPreferences. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt("level", 1)
        set(value) = prefs.edit { putInt("level", value) }

    var autoCross: Boolean
        get() = prefs.getBoolean("auto_cross", true)
        set(value) = prefs.edit { putBoolean("auto_cross", value) }

    fun bestTime(size: Int): Int? = prefs.getInt("best_$size", 0).takeIf { it > 0 }

    /** Returns true if [seconds] is a new best for [size]. */
    fun recordTime(size: Int, seconds: Int): Boolean {
        val best = bestTime(size)
        if (best == null || seconds < best) {
            prefs.edit { putInt("best_$size", seconds) }
            return true
        }
        return false
    }
}
