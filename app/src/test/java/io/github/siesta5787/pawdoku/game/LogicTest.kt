package io.github.siesta5787.pawdoku.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LogicTest {

    @Test
    fun ratingIsSoundAndPrintsDistribution() {
        for (size in 5..9) {
            val hist = IntArray(6)
            val start = System.currentTimeMillis()
            repeat(200) { seed ->
                val p = Generator(Random(seed * 7L + size * 1000)).generate(size)
                hist[Logic(p).rate().level]++   // rate() asserts every step is sound
            }
            println("HIST size $size: ${(1..5).joinToString { "L$it=${hist[it]}" }}  (${System.currentTimeMillis() - start} ms)")
        }
    }

    @Test
    fun hintsWithRevealAlwaysFinishThePuzzle() {
        repeat(30) { seed ->
            val p = Generator(Random(seed.toLong())).generate(5 + seed % 5)
            val logic = Logic(p)
            val pieces = HashSet<Int>()
            val crossed = HashSet<Int>()
            var guard = 0
            while (pieces.size < p.size && guard++ < 500) {
                val d = logic.next(pieces, crossed)
                assertNotNull(d)
                d!!.place?.let { assertTrue(p.isSolutionCell(it)); pieces.add(it) }
                assertTrue(d.cross.none { p.isSolutionCell(it) })
                crossed.addAll(d.cross)
            }
            assertEquals(p.size, pieces.size)
        }
    }

    @Test
    fun wrongCrossIsReportedFirst() {
        val p = Levels.puzzleFor(1)
        val sol = p.index(0, p.solution[0])
        val d = Logic(p).next(emptySet(), setOf(sol))!!
        assertEquals(Technique.WRONG_MARK, d.technique)
        assertEquals(setOf(sol), d.unmark)
    }
}

class LevelsTest {
    @Test
    fun ratedPuzzlesMatchRequestedDifficulty() {
        for (size in 5..9) for (d in Difficulty.entries) {
            val start = System.currentTimeMillis()
            val p = Levels.randomPuzzle(size, d, seed = size * 100L + d.ordinal)
            println("RATED $size ${d.label}: level ${p.difficulty} in ${System.currentTimeMillis() - start} ms")
            assertTrue(p.difficulty in 1..4)
            if (size >= 6) assertTrue("$size $d got ${p.difficulty}", p.difficulty in d.levels)
        }
    }

    @Test
    fun firstSixtyLevelsAreLogicSolvable() {
        for (level in 1..60) {
            val p = Levels.puzzleFor(level)
            assertEquals(Levels.sizeFor(level), p.size)
            assertTrue(Logic(p).rate().level < Rating.UNSOLVABLE)
        }
    }

    @Test
    fun epochDayAndWeekend() {
        assertEquals(0L, Levels.epochDay(1970, 1, 1))
        assertEquals(20816L, Levels.epochDay(2026, 12, 29))
        assertEquals(false, Levels.isWeekend(Levels.epochDay(2026, 12, 29))) // Tuesday
        assertEquals(true, Levels.isWeekend(Levels.epochDay(2027, 1, 2)))    // Saturday
        assertEquals(true, Levels.isWeekend(Levels.epochDay(2027, 1, 3)))    // Sunday
        val a = Levels.daily(20816L); val b = Levels.daily(20816L)
        assertTrue(a.regions.contentEquals(b.regions))
        assertEquals(7, a.size)
    }
}
