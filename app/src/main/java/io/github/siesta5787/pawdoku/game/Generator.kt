package io.github.siesta5787.pawdoku.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * Generates puzzles with exactly one solution.
 *
 * 1. Pick a random valid placement (the solution).
 * 2. Grow one region around each solution cell until the grid is filled.
 * 3. Local search: while other solutions exist, move border cells between regions
 *    (never moving solution cells, keeping every region connected) to rule them out.
 */
class Generator(private val random: Random) {

    fun generate(size: Int): Puzzle {
        require(size in 4..MAX_SIZE) { "size must be 4..$MAX_SIZE" }
        repeat(500) {
            val solution = randomSolution(size)
            val regions = growRegions(size, solution)
            if (refine(size, regions, solution)) return relabel(size, regions, solution)
        }
        error("Could not generate a $size×$size puzzle")
    }

    private fun randomSolution(n: Int): IntArray {
        val cols = IntArray(n)
        fun rec(row: Int, used: Int): Boolean {
            if (row == n) return true
            for (c in (0 until n).shuffled(random)) {
                if (used and (1 shl c) != 0) continue
                if (row > 0 && abs(c - cols[row - 1]) <= 1) continue
                cols[row] = c
                if (rec(row + 1, used or (1 shl c))) return true
            }
            return false
        }
        check(rec(0, 0))
        return cols
    }

    /** Region id r is seeded at the solution cell of row r. */
    private fun growRegions(n: Int, solution: IntArray): IntArray {
        val regions = IntArray(n * n) { -1 }
        val members = Array(n) { ArrayList<Int>() }
        val assigned = ArrayList<Int>()
        for (r in 0 until n) {
            val cell = r * n + solution[r]
            regions[cell] = r
            members[r].add(cell)
            assigned.add(cell)
        }
        var remaining = n * n - n
        while (remaining > 0) {
            // Mix uniform picks with size-weighted picks to get varied region sizes.
            val reg = if (random.nextBoolean()) random.nextInt(n) else regions[assigned[random.nextInt(assigned.size)]]
            val frontier = members[reg].flatMap { neighbors(n, it) }.filter { regions[it] == -1 }.distinct()
            if (frontier.isEmpty()) continue
            val cell = frontier[random.nextInt(frontier.size)]
            regions[cell] = reg
            members[reg].add(cell)
            assigned.add(cell)
            remaining--
        }
        return regions
    }

    private fun refine(n: Int, regions: IntArray, solution: IntArray): Boolean {
        var sols = Solver.solve(n, regions, SOLUTION_CAP)
        val maxIterations = 80 * n
        for (i in 0 until maxIterations) {
            if (sols.size == 1) return true
            val alt = sols.first { !it.contentEquals(solution) }
            val move = (if (random.nextInt(10) < 7) targetedMove(n, regions, solution, alt) else null)
                ?: randomMove(n, regions, solution)
                ?: return false
            val (cell, newRegion) = move
            val oldRegion = regions[cell]
            regions[cell] = newRegion
            val newSols = Solver.solve(n, regions, SOLUTION_CAP)
            if (newSols.size <= sols.size || random.nextInt(8) == 0) {
                sols = newSols
            } else {
                regions[cell] = oldRegion
            }
        }
        return sols.size == 1
    }

    /** Move a cell used by an alternative solution into a neighbouring region, breaking that solution. */
    private fun targetedMove(n: Int, regions: IntArray, solution: IntArray, alt: IntArray): Pair<Int, Int>? {
        val candidates = (0 until n).filter { alt[it] != solution[it] }.map { it * n + alt[it] }.shuffled(random)
        for (cell in candidates) {
            moveFor(n, regions, solution, cell)?.let { return it }
        }
        return null
    }

    private fun randomMove(n: Int, regions: IntArray, solution: IntArray): Pair<Int, Int>? {
        for (cell in (0 until n * n).shuffled(random)) {
            moveFor(n, regions, solution, cell)?.let { return it }
        }
        return null
    }

    private fun moveFor(n: Int, regions: IntArray, solution: IntArray, cell: Int): Pair<Int, Int>? {
        if (solution[cell / n] == cell % n) return null
        val targets = neighbors(n, cell).map { regions[it] }.filter { it != regions[cell] }.distinct()
        if (targets.isEmpty()) return null
        if (!staysConnected(n, regions, solution, cell)) return null
        return cell to targets[random.nextInt(targets.size)]
    }

    /** Would the region of [removed] stay connected without it? */
    private fun staysConnected(n: Int, regions: IntArray, solution: IntArray, removed: Int): Boolean {
        val reg = regions[removed]
        val start = reg * n + solution[reg]
        val total = regions.count { it == reg } - 1
        val seen = BooleanArray(n * n)
        seen[removed] = true
        seen[start] = true
        val stack = ArrayDeque(listOf(start))
        var count = 0
        while (stack.isNotEmpty()) {
            val cur = stack.removeLast()
            count++
            for (nb in neighbors(n, cur)) {
                if (!seen[nb] && regions[nb] == reg) {
                    seen[nb] = true
                    stack.addLast(nb)
                }
            }
        }
        return count == total
    }

    /** Shuffle region ids so colours don't correlate with rows. */
    private fun relabel(n: Int, regions: IntArray, solution: IntArray): Puzzle {
        val perm = (0 until n).shuffled(random)
        return Puzzle(n, IntArray(n * n) { perm[regions[it]] }, solution)
    }

    companion object {
        const val MAX_SIZE = 10
        private const val SOLUTION_CAP = 24

        fun neighbors(n: Int, cell: Int): List<Int> {
            val r = cell / n
            val c = cell % n
            val out = ArrayList<Int>(4)
            if (r > 0) out.add(cell - n)
            if (r < n - 1) out.add(cell + n)
            if (c > 0) out.add(cell - 1)
            if (c < n - 1) out.add(cell + 1)
            return out
        }
    }
}
