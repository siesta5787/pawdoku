package io.github.siesta5787.pawdoku.game

import kotlin.math.abs

/** Exhaustive backtracking solver, used to guarantee generated puzzles have a unique solution. */
object Solver {
    /**
     * Returns up to [limit] solutions for the region layout. Each solution maps row -> column.
     * One piece per row, column and region; no two pieces may touch (including diagonally).
     */
    fun solve(size: Int, regions: IntArray, limit: Int): List<IntArray> {
        val out = ArrayList<IntArray>()
        val cur = IntArray(size)

        fun rec(row: Int, usedCols: Int, usedRegions: Int) {
            if (row == size) {
                out.add(cur.copyOf())
                return
            }
            val prev = if (row == 0) -10 else cur[row - 1]
            for (c in 0 until size) {
                if (usedCols and (1 shl c) != 0) continue
                if (abs(c - prev) <= 1) continue
                val reg = regions[row * size + c]
                if (usedRegions and (1 shl reg) != 0) continue
                if (!remainingRegionsReachable(size, regions, row + 1, usedCols or (1 shl c), usedRegions or (1 shl reg))) continue
                cur[row] = c
                rec(row + 1, usedCols or (1 shl c), usedRegions or (1 shl reg))
                if (out.size >= limit) return
            }
        }

        rec(0, 0, 0)
        return out
    }

    fun countSolutions(size: Int, regions: IntArray, limit: Int = 2) = solve(size, regions, limit).size

    /** Prune: every unused region must still have a free cell in the remaining rows/columns. */
    private fun remainingRegionsReachable(size: Int, regions: IntArray, fromRow: Int, usedCols: Int, usedRegions: Int): Boolean {
        val all = (1 shl size) - 1
        if (usedRegions == all) return true
        var reachable = 0
        for (r in fromRow until size) {
            val base = r * size
            for (c in 0 until size) {
                if (usedCols and (1 shl c) == 0) reachable = reachable or (1 shl regions[base + c])
            }
        }
        val needed = all and usedRegions.inv()
        return needed and reachable == needed
    }
}
