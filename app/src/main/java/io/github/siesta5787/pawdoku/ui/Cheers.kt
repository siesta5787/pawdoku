package io.github.siesta5787.pawdoku.ui

import kotlin.random.Random

/** Picks varied end-of-game messages, optionally using the player's name. */
object Cheers {
    private val general = listOf(
        "Nailed it!",
        "Brilliant!",
        "Sharp thinking!",
        "Nicely done!",
        "Way to go!",
        "You did it!",
        "Superb logic!",
        "Puzzle master!",
    )
    private val named = listOf(
        "Great job, {name}!",
        "Nice one, {name}!",
        "{name} saves the day!",
        "Way to go, {name}!",
        "{name}, you're a star!",
        "Look at you go, {name}!",
    )
    private val flawless = listOf(
        "Flawless!",
        "Not a single slip!",
        "Perfect game!",
    )
    private val namedLose = listOf(
        "Shake it off, {name}! Try again?",
        "So close, {name}! Another go?",
    )

    fun win(theme: AnimalTheme, name: String?, flawless: Boolean, avoid: String?, random: Random = Random): String {
        val pool = buildList {
            addAll(theme.winTitles)
            addAll(general)
            if (!name.isNullOrBlank()) addAll(named.map { it.replace("{name}", name) })
            // Flawless games lean towards flawless messages.
            if (flawless) repeat(3) { addAll(Cheers.flawless) }
        }
        return pickAvoiding(pool, avoid, random)
    }

    fun lose(theme: AnimalTheme, name: String?, avoid: String?, random: Random = Random): String {
        val pool = theme.loseTexts + if (!name.isNullOrBlank()) namedLose.map { it.replace("{name}", name) } else emptyList()
        return pickAvoiding(pool, avoid, random)
    }

    private fun pickAvoiding(pool: List<String>, avoid: String?, random: Random): String {
        val choices = pool.filter { it != avoid }.ifEmpty { pool }
        return choices[random.nextInt(choices.size)]
    }
}
