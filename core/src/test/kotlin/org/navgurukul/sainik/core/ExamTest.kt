package org.navgurukul.sainik.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ExamTest {
    private val content = File(System.getProperty("assets"), "content")
    private val bank = Bank(File(content, "gk.csv").readText(), File(content, "language.csv").readText())

    @Test fun `papers match the official pattern`() {
        assertEquals(listOf(125, 30000, 150), Exam.SAINIK.run { listOf(questions, marks, minutes) })
        assertEquals(listOf(80, 10000, 120), Exam.NAVODAYA.run { listOf(questions, marks, minutes) })
        Exam.entries.flatMap { it.parts }.flatMap { it.topics }.forEach { assertNotNull(it, Generators.topic(it)) }
    }

    @Test fun `every paper is full, has no repeats and keeps to its parts`() {
        for (exam in Exam.entries) for (lang in listOf("en", "hi")) for (seed in 0 until 200) {
            val ids = Papers.paper(exam, bank, lang, seed)
            assertEquals("$exam $lang $seed", exam.questions, ids.size)
            assertEquals(ids.size, ids.toSet().size)
            assertEquals("$exam $lang $seed repeats a question", ids.size, ids.map { bank.question(it)!!.look }.toSet().size)
            val sections = ids.map { bank.question(it)!!.section }
            assertEquals(exam.parts.flatMap { p -> List(p.count) { p.section } }, sections)
            assertEquals(ids, Papers.paper(exam, bank, lang, seed))
        }
    }

    @Test fun `passages come whole and their questions stay together`() {
        for (lang in listOf("en", "hi")) for (seed in 0 until 100) {
            val qs = Papers.paper(Exam.SAINIK, bank, lang, seed).map { bank.question(it)!! }.filter { it.section == Section.LANGUAGE }
            assertTrue(qs.any { it.passage != null })
            qs.filter { it.passage != null }.groupBy { it.passage }.forEach { (p, group) ->
                assertEquals(bank.language(lang).count { it.passage == p }, group.size)
                val places = group.map { qs.indexOf(it) }
                assertEquals(group.size - 1, places.max() - places.min())
            }
        }
    }

    @Test fun `the language part is in the child's language`() {
        assertTrue(bank.language("hi").all { q -> q.ask.hi.any { it in 'ऀ'..'ॿ' } })
        assertTrue(bank.language("en").all { q -> q.ask.en.none { it in 'ऀ'..'ॿ' } })
    }

    @Test fun `the daily ten is stable, full and leans towards weak topics`() {
        val weak = "ma.percent"
        var p = Progress()
        Exam.SAINIK.parts[1].topics.forEach { t -> repeat(5) { p = p.copy(skills = p.skills + (t to (p.skills[t] ?: Skill()).add(t != weak))) } }
        var hits = 0
        for (day in 20000L until 20100L) for (exam in Exam.entries) {
            val ids = Papers.daily(exam, bank, "hi", day, p)
            assertEquals(10, ids.toSet().size)
            assertEquals(ids, Papers.daily(exam, bank, "hi", day, p))
            if (exam == Exam.SAINIK && ids.any { it.startsWith(weak) }) hits++
        }
        assertTrue("weak topic came up on $hits of 100 days", hits > 80)
    }

    private fun mock(exam: Exam) = Mock(exam, "hi", Papers.paper(exam, bank, "hi", 5))

    @Test fun `a filled circle can't be changed`() {
        val m = mock(Exam.SAINIK).fill(3, 2)
        assertEquals(2, m.fill(3, 1).filled[3])
        assertEquals(-1, m.filled[4])
    }

    @Test fun `a saved test comes back the same, and a damaged one is dropped`() {
        val m = mock(Exam.NAVODAYA).fill(0, 1).copy(secondsLeft = 77, at = 9)
        assertEquals(m, Mock.decode(m.encode(), bank))
        listOf("", "1", "2\nSAINIK", m.encode().replaceFirst("2\n", "1\n"), m.encode().replace("NAVODAYA", "SAINIK"), m.encode().replaceFirst("fi.", "gone."), m.encode().dropLast(400)).forEach {
            assertNull(Mock.decode(it, bank))
        }
    }

    private fun answer(m: Mock, right: (Int) -> Boolean?): Mock = m.ids.indices.fold(m) { acc, i ->
        val a = bank.question(m.ids[i])!!.answer
        when (right(i)) { true -> acc.fill(i, a); false -> acc.fill(i, (a + 1) % 4); null -> acc }
    }

    @Test fun `marks and minimum for Sainik`() {
        val all = Score.of(answer(mock(Exam.SAINIK)) { true }, bank)
        assertEquals(30000, all.marks); assertTrue(all.reachesMinimum)
        val none = Score.of(answer(mock(Exam.SAINIK)) { false }, bank)
        assertEquals(0, none.marks); assertFalse(none.reachesMinimum); assertEquals(125, none.parts.sumOf { it.wrong })
        assertEquals(125, Score.of(mock(Exam.SAINIK), bank).parts.sumOf { it.blank })
        // Full marks everywhere except 6 of 25 in general knowledge: under 25% in one section fails.
        assertFalse(Score.of(answer(mock(Exam.SAINIK)) { it < 106 }, bank).reachesMinimum)
        assertTrue(Score.of(answer(mock(Exam.SAINIK)) { it < 107 }, bank).reachesMinimum)
        // 10 right in each section is over 25% but 120 marks needs 40% overall: 7+13+7+7 right is not enough.
        val part = listOf(0 until 7, 25 until 38, 75 until 82, 100 until 107)
        assertFalse(Score.of(answer(mock(Exam.SAINIK)) { i -> part.any { i in it } }, bank).reachesMinimum)
    }

    @Test fun `marks and minimum for Navodaya`() {
        // 12 of the first 40, then 6 and 6: exactly 15, 7.5 and 7.5 marks.
        fun s(a: Int, b: Int, c: Int) = Score.of(answer(mock(Exam.NAVODAYA)) { i -> i < a || i in 40 until 40 + b || i in 60 until 60 + c }, bank)
        assertTrue(s(12, 6, 6).reachesMinimum); assertEquals("30", Score.show(s(12, 6, 6).marks))
        assertFalse(s(11, 6, 6).reachesMinimum); assertFalse(s(12, 5, 6).reachesMinimum); assertFalse(s(12, 6, 5).reachesMinimum)
        assertEquals("1.25", Score.show(125))
    }

    @Test fun `streak counts days in a row`() {
        val p = listOf(10L, 11L, 12L, 14L, 15L).fold(Progress()) { p, d -> p.finishedDay(d) }
        assertEquals(2, p.streak(15)); assertEquals(2, p.streak(16)); assertEquals(0, p.streak(17))
        assertEquals(p, p.finishedDay(15))
        assertEquals("a clock set back adds nothing", p, p.finishedDay(13))
    }

    @Test fun `progress comes back the same, and one bad line loses only itself`() {
        val q = Maths.all[0].question(1)
        val p = Progress("hi", exam = Exam.NAVODAYA).answered(q, true).answered(q, false).finishedDay(5).finishedDay(6)
            .copy(best = mapOf(Exam.SAINIK to 12000))
            .with(Progress.Daily(7, Exam.SAINIK, "hi", listOf("a#1", "b#2"), listOf(3))).with(Progress.Daily(7, Exam.NAVODAYA, "hi", listOf("c#1")))
        assertEquals(p, Progress.decode(p.encode()))
        val fresh = Progress("en").with(Progress.Daily(7, Exam.SAINIK, "en", listOf("a#1")))
        assertEquals(fresh, Progress.decode(fresh.encode()))
        assertEquals(p.copy(days = emptyList()), Progress.decode(p.encode().replace("days\t5,6", "days\tx")))
        assertEquals(Progress(), Progress.decode(""))
    }

    @Test fun `weakest first, with every topic coming round`() {
        val topics = listOf("a", "b", "c")
        val p = Progress(skills = mapOf("a" to Skill(5, 5, "11111"), "b" to Skill(5, 0, "00000")))
        val first = (0 until 200).map { p.weakest(topics, Random(it))[0] }
        assertTrue(first.count { it == "b" } > 120)
        assertEquals(topics.toSet(), p.weakest(topics, Random(1)).toSet())
    }

    @Test fun `Sainik leads until its exam day`() {
        assertEquals(20849, Dates.sainik2027.toInt())
        assertEquals(Exam.SAINIK, Dates.leading(20849)); assertEquals(Exam.NAVODAYA, Dates.leading(20850))
        assertEquals(0, Dates.daysLeft(20849)); assertNull(Dates.daysLeft(20850)); assertEquals(46, Dates.daysLeft(20803))
    }
}
