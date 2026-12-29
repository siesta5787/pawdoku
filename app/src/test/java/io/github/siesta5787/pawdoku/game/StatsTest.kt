package io.github.siesta5787.pawdoku.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private class MemoryStore : KeyValueStore {
    val map = HashMap<String, Long>()
    override fun getInt(key: String, default: Int) = map[key]?.toInt() ?: default
    override fun putInt(key: String, value: Int) { map[key] = value.toLong() }
    override fun getLong(key: String, default: Long) = map[key] ?: default
    override fun putLong(key: String, value: Long) { map[key] = value }
    override fun remove(keys: Collection<String>) { keys.forEach { map.remove(it) } }
}

class StatsTest {

    @Test
    fun emptyStats() {
        val s = StatsRecorder(MemoryStore()).snapshot()
        assertEquals(0, s.solved)
        assertNull(s.winRate)
        assertNull(s.byDifficulty.getValue(Difficulty.HARD).averageTime)
        assertEquals(emptyMap<Int, Int>(), s.bestBySize)
    }

    @Test
    fun recordsWinsLossesAndBests() {
        val rec = StatsRecorder(MemoryStore())
        rec.recordWin(size = 7, difficulty = Difficulty.MEDIUM, seconds = 120, mistakes = 0, hints = 0)
        rec.recordWin(size = 7, difficulty = Difficulty.MEDIUM, seconds = 90, mistakes = 1, hints = 0)
        rec.recordWin(size = 5, difficulty = Difficulty.EASY, seconds = 30, mistakes = 0, hints = 2)
        rec.recordLoss(seconds = 60, mistakes = 3, hints = 1)

        val s = rec.snapshot()
        assertEquals(3, s.solved)
        assertEquals(1, s.lost)
        assertEquals(1, s.flawless)
        assertEquals(75, s.winRate)
        assertEquals(300L, s.totalSeconds)
        assertEquals(4, s.mistakes)
        assertEquals(3, s.hintsUsed)
        assertEquals(DifficultyStats(2, 90, 105), s.byDifficulty[Difficulty.MEDIUM])
        assertEquals(DifficultyStats(1, 30, 30), s.byDifficulty[Difficulty.EASY])
        assertEquals(DifficultyStats(0, null, null), s.byDifficulty[Difficulty.HARD])
        assertEquals(mapOf(5 to 30, 7 to 90), s.bestBySize)
    }

    @Test
    fun resetClearsEverything() {
        val store = MemoryStore()
        val rec = StatsRecorder(store)
        rec.recordWin(6, Difficulty.HARD, 200, 0, 0)
        rec.recordLoss(10, 3, 0)
        rec.reset()
        assertEquals(StatsRecorder(MemoryStore()).snapshot(), rec.snapshot())
        assertEquals(emptyMap<String, Long>(), store.map)
    }
}
