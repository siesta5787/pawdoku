package io.github.siesta5787.pawdoku.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CheersTest {
    @Test
    fun neverRepeatsBackToBack() {
        val r = Random(1)
        var last: String? = null
        repeat(200) {
            val msg = Cheers.win(AnimalTheme.DOGS, "Lily", flawless = it % 2 == 0, avoid = last, random = r)
            assertNotEquals(last, msg)
            last = msg
        }
    }

    @Test
    fun usesNameOnlyWhenSet() {
        val r = Random(2)
        val withName = (1..300).map { Cheers.win(AnimalTheme.CATS, "Lily", false, null, r) }.toSet()
        assertTrue(withName.any { "Lily" in it })
        assertTrue(withName.size > 10)
        val noName = (1..300).map { Cheers.win(AnimalTheme.CATS, null, false, null, r) } + (1..50).map { Cheers.lose(AnimalTheme.CATS, "", null, r) }
        assertFalse(noName.any { "{name}" in it })
    }
}
