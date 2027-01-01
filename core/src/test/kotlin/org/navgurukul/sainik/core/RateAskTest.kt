package org.navgurukul.sainik.core

import org.junit.Assert.*
import org.junit.Test

class RateAskTest {
    private fun opened(n: Int, s: RateAsk = RateAsk()) = (1..n).fold(s) { a, _ -> a.opened() }

    @Test fun notBeforeEnoughOpensAndUse() {
        assertFalse(opened(2).didSomething().didSomething().shouldAsk)   // only 2 opens
        assertFalse(opened(5).didSomething().shouldAsk)                  // only 1 paper finished
        assertTrue(opened(3).didSomething().didSomething().shouldAsk)
    }

    @Test fun rateStopsAsking() {
        assertFalse(opened(10).didSomething().didSomething().rate().shouldAsk)
    }

    @Test fun notNowWaitsThenStopsAfterTwo() {
        val first = opened(3).didSomething().didSomething().later()
        assertFalse(opened(4, first).shouldAsk)
        val again = opened(5, first)
        assertTrue(again.shouldAsk)
        assertFalse(opened(20, again.later()).shouldAsk)
    }
}
