package io.github.siesta5787.pawdoku.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class GeneratorTest {

    private fun assertValid(p: Puzzle) {
        val n = p.size
        // Regions: exactly n ids, each connected.
        assertEquals((0 until n).toSet(), p.regions.toSet())
        for (reg in 0 until n) {
            val cells = p.regions.indices.filter { p.regions[it] == reg }
            val seen = mutableSetOf(cells.first())
            val stack = ArrayDeque(listOf(cells.first()))
            while (stack.isNotEmpty()) {
                val cur = stack.removeLast()
                for (nb in Generator.neighbors(n, cur)) if (p.regions[nb] == reg && seen.add(nb)) stack.addLast(nb)
            }
            assertEquals("region $reg connected", cells.size, seen.size)
        }
        // Solution obeys the rules.
        assertEquals(n, p.solution.toSet().size)
        assertEquals(n, p.solution.indices.map { p.regions[p.index(it, p.solution[it])] }.toSet().size)
        for (r in 1 until n) assertTrue(abs(p.solution[r] - p.solution[r - 1]) > 1)
        // Unique.
        val sols = Solver.solve(n, p.regions, 5)
        assertEquals(1, sols.size)
        assertArrayEquals(p.solution, sols[0])
    }

    @Test
    fun generatesUniquePuzzlesForAllSizes() {
        for (size in 5..9) {
            val start = System.currentTimeMillis()
            repeat(15) { seed -> assertValid(Generator(Random(seed * 31L + size)).generate(size)) }
            println("size $size: ${(System.currentTimeMillis() - start) / 15} ms avg")
        }
    }

    @Test
    fun levelsAreDeterministic() {
        for (level in listOf(1, 10, 25, 40, 60)) {
            val a = Levels.puzzleFor(level)
            val b = Levels.puzzleFor(level)
            assertArrayEquals(a.regions, b.regions)
            assertArrayEquals(a.solution, b.solution)
            assertValid(a)
        }
    }

    @Test
    fun conflictsMatchRules() {
        val p = Levels.puzzleFor(1)
        val a = p.index(2, 2)
        assertTrue(p.conflicts(a, p.index(2, 4)))   // row
        assertTrue(p.conflicts(a, p.index(4, 2)))   // column
        assertTrue(p.conflicts(a, p.index(3, 3)))   // diagonal touch
    }
}
