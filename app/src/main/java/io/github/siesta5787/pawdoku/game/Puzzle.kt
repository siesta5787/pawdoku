package io.github.siesta5787.pawdoku.game

import kotlin.math.abs

/**
 * A square region puzzle.
 *
 * @property size number of rows, columns and regions.
 * @property regions region id (0 until size) for every cell, row-major.
 * @property solution solution[row] = column of the piece in that row.
 */
class Puzzle(
    val size: Int,
    val regions: IntArray,
    val solution: IntArray,
    /** Hardest logic technique needed (see [Logic.rate]); 0 if not rated. */
    val difficulty: Int = 0,
) {
    init {
        require(regions.size == size * size)
        require(solution.size == size)
    }

    fun withDifficulty(level: Int) = Puzzle(size, regions, solution, level)

    fun index(row: Int, col: Int) = row * size + col
    fun row(index: Int) = index / size
    fun col(index: Int) = index % size
    fun region(index: Int) = regions[index]

    fun isSolutionCell(index: Int) = solution[row(index)] == col(index)

    /** True if a piece on [a] rules out a piece on [b]: same row, column or region, or touching. */
    fun conflicts(a: Int, b: Int): Boolean {
        if (a == b) return false
        val ra = row(a); val ca = col(a); val rb = row(b); val cb = col(b)
        return ra == rb || ca == cb || regions[a] == regions[b] ||
            (abs(ra - rb) <= 1 && abs(ca - cb) <= 1)
    }
}
