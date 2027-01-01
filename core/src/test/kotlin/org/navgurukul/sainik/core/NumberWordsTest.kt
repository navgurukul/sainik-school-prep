package org.navgurukul.sainik.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberWordsTest {
    @Test fun englishNames() {
        assertEquals("twenty-one", NumberWords.en(21))
        assertEquals("forty-seven", NumberWords.en(47))
        assertEquals("ninety-nine", NumberWords.en(99))
        assertEquals("one hundred and five", NumberWords.en(105))
    }

    @Test fun hindiNames() {
        assertEquals("इक्कीस", NumberWords.hi(21))
        assertEquals("सैंतालीस", NumberWords.hi(47))
        assertEquals("निन्यानवे", NumberWords.hi(99))
    }

    @Test fun everyGateNumberHasItsOwnName() {
        val gate = (21..99).filter { it % 10 != 0 }
        assertEquals(gate.size, gate.map(NumberWords::en).toSet().size)
        assertEquals(gate.size, gate.map(NumberWords::hi).toSet().size)
        assertTrue(gate.none { NumberWords.en(it).any(Char::isDigit) || NumberWords.hi(it).any(Char::isDigit) })
    }
}
