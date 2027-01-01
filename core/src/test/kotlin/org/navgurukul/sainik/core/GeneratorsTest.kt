package org.navgurukul.sainik.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorsTest {
    private fun hindi(s: String) = s.any { it in 'ऀ'..'ॿ' }
    private fun each(gens: List<Generator> = Generators.all, check: (Question) -> Unit) = gens.forEach { g ->
        for (seed in 0 until 2000) {
            val q = g.question(seed)
            try { check(q) } catch (e: Throwable) { throw AssertionError("${q.id}: ${q.ask.en} ${q.options.map { it.words?.en }} answer ${q.answer}", e) }
        }
    }
    private fun topic(t: String) = listOf(Generators.topic(t)!!)

    @Test fun `every question has four different options and words in both languages`() = each { q ->
        assertEquals(4, q.options.size)
        assertEquals(4, q.options.map { it.identity }.toSet().size)
        assertEquals(4, q.options.map { it.words?.hi ?: it.figure!!.key }.toSet().size)
        assertTrue(hindi(q.ask.hi) && hindi(q.why.hi) && !hindi(q.ask.en) && !hindi(q.why.en))
        (q.options.mapNotNull { it.words } + q.ask + q.why).forEach { w ->
            listOf(w.en, w.hi).forEach { assertTrue(it.isNotBlank() && "null" !in it && '$' !in it && "  " !in it) }
        }
        q.options.mapNotNull { it.value }.forEach { assertTrue(it > Frac.of(0)) }
    }

    @Test fun `the right option is what the sum really gives`() = each { q ->
        q.proof?.let { assertEquals(it, Sum(it).result(), q.options[q.answer].value) }
    }

    @Test fun `maths questions carry their sum`() = each(Maths.all.filter { it.topic != "ma.angletype" }) { assertTrue(it.proof != null) }

    @Test fun `exactly one option is prime`() = each(topic("ma.prime")) { q ->
        assertEquals(1, q.options.count { o -> val n = o.value!!.n; (2 until n).none { n % it == 0L } })
    }

    @Test fun `roman numerals are right`() {
        assertEquals(listOf("XIV", "XXXIX", "XLIV", "XC", "XCIX"), listOf(14, 39, 44, 90, 99).map { Maths.roman(it) })
    }

    @Test fun `only one number is outside the table`() = each(topic("re.oddnumber")) { q ->
        val k = Regex("table of (\\d+)").find(q.ask.en)!!.groupValues[1].toLong()
        assertEquals(listOf(q.answer), q.options.indices.filter { q.options[it].value!!.n % k != 0L })
    }

    @Test fun `no other simple rule fits a number pair`() = each(topic("re.numberpair")) { q ->
        val (a, fa, b) = Regex("\\d+").findAll(q.ask.en).map { it.value.toLong() }.toList()
        val fits = q.options.indices.filter { i -> val x = q.options[i].value!!.n; x - b == fa - a || x * a == b * fa || (fa == a * a && x == b * b) }
        assertEquals(listOf(q.answer), fits)
    }

    @Test fun `a number pair never starts with a number that fits two rules`() = each(topic("re.numberpair")) { q ->
        val (a, fa) = Regex("\\d+").findAll(q.ask.en).map { it.value.toLong() }.toList()
        val square = "itself" in q.why.en
        assertTrue(if (square) a != 10L else fa != a * a)
    }

    @Test fun `a class has a real number of children and most of them came`() = each(topic("ma.fracof")) { q ->
        val children = Regex("\\d+").find(q.ask.en)!!.value.toLong()
        assertTrue(children in 20..50 && q.options[q.answer].value!!.n * 2 > children)
    }

    @Test fun `codes follow the example`() = each(topic("re.code")) { q ->
        val (a, b, c) = Regex("[A-Z]{3,}").findAll(q.ask.en).map { it.value }.toList()
        val k = Math.floorMod(b[0] - a[0], 26)
        val right = c.map { 'A' + (it - 'A' + k) % 26 }.joinToString("")
        assertEquals(listOf(q.answer), q.options.indices.filter { q.options[it].words!!.en == right })
    }

    @Test fun `shapes differ after every turn and when mirrored`() {
        for (a in Ink.entries) for (b in Ink.entries) FigureReasoning.shapes(a, b).forEachIndexed { i, f ->
            val turned = (0 until 8).map { f.turn(it * 45).key }
            assertEquals("shape $i", 8, turned.toSet().size)
            assertTrue("shape $i equals its mirror image", f.mirror().key !in turned)
        }
    }

    @Test fun `only the odd figure can't be turned to match another`() = each(topic("fi.odd")) { q ->
        fun same(x: Figure, y: Figure) = (0..3).any { x.turn(it * 90).key == y.key }
        val lonely = q.options.indices.filter { i -> q.options.indices.none { j -> i != j && same(q.options[i].figure!!, q.options[j].figure!!) } }
        assertEquals(listOf(q.answer), lonely)
    }

    /** Reads the lines back from the drawings, so this checks what the child sees. */
    @Test fun `the hidden figure is in one picture only`() = each(topic("fi.hidden")) { q ->
        fun lines(f: Figure) = f.shapes.map { s ->
            (s as Shape.Path).points.map { Math.round((it.x + 0.9) / 0.6).toInt() to Math.round((it.y + 0.9) / 0.6).toInt() }.toSet()
        }.toSet()
        val small = lines(q.figures[0])
        val has = q.options.indices.filter { i ->
            val big = lines(q.options[i].figure!!)
            (-3..3).any { dx -> (-3..3).any { dy -> big.containsAll(small.map { l -> l.map { (x, y) -> x + dx to y + dy }.toSet() }) } }
        }
        assertEquals(listOf(q.answer), has)
    }

    @Test fun `an id always gives the same question, and topics have plenty of them`() {
        Generators.all.forEach { g ->
            assertEquals(g.question(77), Generators.byId("${g.topic}#77"))
            val different = (0 until 300).map { s -> g.question(s).let { listOf(it.ask, it.figures.map { f -> f.key }, it.options.map { o -> o.identity }.toSet()) } }.toSet().size
            assertTrue("${g.topic} has only $different different questions in 300", different >= 40)
        }
        assertEquals(Generators.all.size, Generators.all.map { it.topic }.toSet().size)
        assertNull(Generators.byId("gk.science.001"))
        assertNull(Generators.byId("ma.gone#1"))
    }

    @Test fun `the right answer moves around`() = Generators.all.forEach { g ->
        (0..3).forEach { i -> assertTrue(g.topic, (0 until 1000).count { g.question(it).answer == i } in 180..330) }
    }

    @Test fun `numbers are written the Indian way`() {
        assertEquals(listOf("999", "1,000", "99,999", "1,00,000", "12,34,567"), listOf(999, 1000, 99999, 100000, 1234567).map { indian(it) })
        assertEquals(Frac.of(1, 2), Frac.of(4, 8))
        assertEquals("12.5", Frac.of(25, 2).decimal())
    }
}

/** Works out a sum such as "3+4*(5-2)" or "lcm(4,6)" by itself, apart from the code that made the question. */
private class Sum(private val s: String) {
    private var i = 0
    fun result(): Frac = add().also { require(i == s.length) { "stopped at $i in $s" } }
    private fun add(): Frac { var v = mul(); while (i < s.length && s[i] in "+-") v = if (s[i++] == '+') v + mul() else v - mul(); return v }
    private fun mul(): Frac { var v = one(); while (i < s.length && s[i] in "*/") v = if (s[i++] == '*') v * one() else v / one(); return v }
    private fun one(): Frac {
        if (s[i] == '(') { i++; return add().also { i++ } }
        if (s[i].isLetter()) {
            val name = s.substring(i).takeWhile { it.isLetter() }
            i += name.length + 1
            val a = add(); i++
            val b = add(); i++
            return when (name) {
                "max" -> if (a > b) a else b
                "lcm" -> Frac.of((1..a.n * b.n).first { it % a.n == 0L && it % b.n == 0L })
                "hcf" -> Frac.of((1..a.n).last { a.n % it == 0L && b.n % it == 0L })
                else -> error(name)
            }
        }
        val from = i
        while (i < s.length && s[i].isDigit()) i++
        return Frac.of(s.substring(from, i).toLong())
    }
}
