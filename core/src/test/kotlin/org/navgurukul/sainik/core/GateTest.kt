package org.navgurukul.sainik.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GateTest {
    @Test fun threeRightTapsInOrderPass() {
        val g = Gate(Random(3))
        assertEquals(6, g.choices.toSet().size)
        assertEquals(3, g.asked.toSet().size)
        assertTrue(g.choices.containsAll(g.asked))
        assertTrue(g.choices.all { it in 21..99 && it % 10 != 0 })
        assertEquals(Gate.Tap.NEXT, g.tap(g.asked[0]))
        assertEquals(Gate.Tap.NEXT, g.tap(g.asked[1]))
        assertEquals(Gate.Tap.PASSED, g.tap(g.asked[2]))
    }

    @Test fun aWrongTapStartsAgain() {
        val g = Gate(Random(5))
        assertEquals(Gate.Tap.WRONG, g.tap(g.asked[1])) // right number, wrong order
        val now = g.asked
        assertEquals(Gate.Tap.NEXT, g.tap(now[0]))
        assertEquals(Gate.Tap.NEXT, g.tap(now[1]))
        assertEquals(Gate.Tap.WRONG, g.tap(g.choices.first { it != now[2] }))
        assertEquals(Gate.Tap.NEXT, g.tap(g.asked[0])) // a fresh start, not half way
    }
}
