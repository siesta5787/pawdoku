package com.tidepool.puzzle.game

import kotlin.random.Random

/** Fixed, deterministic level progression: level N always produces the same puzzle. */
object Levels {
    val FREE_PLAY_SIZES = 5..9

    fun sizeFor(level: Int): Int = when {
        level <= 5 -> 5
        level <= 15 -> 6
        level <= 30 -> 7
        level <= 50 -> 8
        else -> 9
    }

    fun puzzleFor(level: Int): Puzzle =
        Generator(Random(level * 1_000_003L + 17)).generate(sizeFor(level))

    fun randomPuzzle(size: Int, seed: Long = System.nanoTime()): Puzzle =
        Generator(Random(seed)).generate(size)
}
