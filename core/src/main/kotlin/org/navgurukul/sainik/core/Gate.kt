package org.navgurukul.sainik.core

import kotlin.random.Random

/**
 * The grown-ups' gate, in front of anything that leaves the app (a link to Play). Tap three numbers named in words, in
 * order, out of six (1 in 120 by chance). Numbers from 21 to 99 that aren't whole tens, so a young child can't just read
 * the digits off. A wrong tap starts again with new numbers.
 */
class Gate(private val random: Random = Random) {
    enum class Tap { NEXT, PASSED, WRONG }

    var choices: List<Int> = emptyList(); private set
    /** The numbers to tap, in order. */
    var asked: List<Int> = emptyList(); private set
    private var got = 0

    init { deal() }

    private fun deal() {
        choices = (21..99).filter { it % 10 != 0 }.shuffled(random).take(6)
        asked = choices.take(3)
        choices = choices.shuffled(random)
        got = 0
    }

    fun tap(n: Int): Tap = when {
        n != asked[got] -> { deal(); Tap.WRONG }
        ++got == asked.size -> Tap.PASSED
        else -> Tap.NEXT
    }
}

