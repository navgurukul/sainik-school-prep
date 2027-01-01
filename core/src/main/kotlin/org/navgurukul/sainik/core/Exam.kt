package org.navgurukul.sainik.core

import kotlin.random.Random

/** The written questions (general knowledge and language), read from the CSV files in the app. */
class Bank(gk: String, language: String) {
    val gk: List<Question>
    /** Topics of the general knowledge questions that also fit Navodaya's environmental studies part. */
    private val evs: Set<String>
    private val language: Map<String, List<Question>>
    private val byId: Map<String, Question>

    init {
        val g = Csv.records(gk)
        this.gk = g.map { r ->
            Question(r.need("id"), Section.GK, "gk.${r.need("topic")}", Words(r.need("q_en"), r.need("q_hi")),
                "abcd".map { Option(Words(r.need("${it}_en"), r.need("${it}_hi"))) }, letter(r), Words(r.need("why_en"), r.need("why_hi")))
        }
        evs = g.filter { it["exams"] == "both" }.map { it.need("id") }.toSet()
        this.language = Csv.records(language).groupBy { it.need("lang") }.mapValues { (_, rows) ->
            rows.map { r ->
                Question(r.need("id"), Section.LANGUAGE, "lang.${r.need("topic")}", Words(r.need("q")), "abcd".map { Option(Words(r.need("$it"))) },
                    letter(r), Words(r.need("why")), passage = r["passage"]?.takeIf { it.isNotBlank() }?.let { Words(it) })
            }
        }
        byId = (this.gk + this.language.values.flatten()).associateBy { it.id }
    }

    fun language(lang: String): List<Question> = language[lang].orEmpty()
    fun evs(): List<Question> = gk.filter { it.id in evs }

    /** Any question, generated or written, from its id. */
    fun question(id: String): Question? = byId[id] ?: Generators.byId(id)

    private fun letter(r: Map<String, String>) = "abcd".indexOf(r.need("answer")).also { require(it >= 0) { "bad answer in ${r["id"]}" } }
    private fun Map<String, String>.need(k: String) = this[k]?.takeIf { it.isNotBlank() } ?: error("$k is blank in ${this["id"]}")
}

/**
 * One part of an exam paper.
 * @param marks for each right answer, in hundredths (1.25 marks is 125)
 * @param topics the generated topics it draws on; empty for the written parts
 */
data class Part(val name: Words, val section: Section, val count: Int, val marks: Int, val topics: List<String> = emptyList())

/** The papers, as printed in the official 2027 documents (docs/exam-pattern.md). */
enum class Exam(val title: Words, val minutes: Int, val parts: List<Part>) {
    SAINIK(
        Words("Sainik School", "सैनिक स्कूल"), 150,
        listOf(
            Part(Words("Language", "भाषा"), Section.LANGUAGE, 25, 200),
            Part(Words("Mathematics", "गणित"), Section.MATHS, 50, 300, Maths.all.map { it.topic }),
            Part(Words("Intelligence", "बुद्धि"), Section.REASONING, 25, 200, (Reasoning.all + FigureReasoning.all).map { it.topic }),
            Part(Words("General Knowledge", "सामान्य ज्ञान"), Section.GK, 25, 200),
        ),
    ),
    NAVODAYA(
        Words("Navodaya", "नवोदय"), 120,
        listOf(
            Part(Words("Mental Ability", "मानसिक योग्यता"), Section.REASONING, 20, 125, listOf("fi.pattern", "fi.series", "fi.mirror", "fi.water", "fi.hidden")),
            Part(Words("Environmental Studies", "पर्यावरण अध्ययन"), Section.GK, 20, 125),
            Part(Words("Arithmetic", "अंकगणित"), Section.MATHS, 20, 125, listOf("ma.place", "ma.rounding", "ma.digits", "ma.simplify", "ma.lcm", "ma.hcf", "ma.bells",
                "ma.fracof", "ma.units", "ma.unitary", "ma.area", "ma.perimeter", "ma.angletype")),
            Part(Words("Language", "भाषा"), Section.LANGUAGE, 20, 125),
        ),
    );

    val questions: Int get() = parts.sumOf { it.count }
    val marks: Int get() = parts.sumOf { it.count * it.marks }

    /** The written questions [part] can use. */
    fun written(part: Part, bank: Bank, lang: String): List<Question> = when {
        part.section == Section.LANGUAGE -> bank.language(lang)
        part.section != Section.GK -> emptyList()
        this == NAVODAYA -> bank.evs()
        else -> bank.gk
    }
}

object Papers {
    /** A full paper: the same seed always gives the same one. Passages stay together with all their questions. */
    fun paper(exam: Exam, bank: Bank, lang: String, seed: Int): List<String> {
        val r = Random(seed)
        val seen = hashSetOf<Any>()
        return exam.parts.flatMap { part ->
            if (part.topics.isNotEmpty()) spread(part.topics, part.count, r).map { topic ->
                // Small topics can make the same question from different seeds, so draw again until it's new.
                generateSequence { Generators.topic(topic)!!.question(r.nextInt(1_000_000)) }.first { seen.add(it.look) }.id
            }
            else written(exam.written(part, bank, lang), part.count, r)
        }
    }

    /** [count] topics, each used about equally often, grouped so the paper reads topic by topic. */
    private fun spread(topics: List<String>, count: Int, r: Random): List<String> {
        val order = topics.shuffled(r)
        return List(count) { order[it % order.size] }.sortedBy { order.indexOf(it) }
    }

    private fun written(all: List<Question>, count: Int, r: Random): List<String> {
        // Whole groups: a passage with its questions, or a single question.
        val groups = all.groupBy { it.passage?.en ?: it.id }.values.shuffled(r)
        val picked = mutableListOf<Question>()
        for (g in groups.filter { it.size > 1 }.take(2)) if (picked.size + g.size <= count) picked += g
        for (g in groups.filter { it.size == 1 }) if (picked.size < count) picked += g
        return picked.map { it.id }
    }

    /** Today's ten: mostly maths and reasoning, from the topics this child most needs. */
    fun daily(exam: Exam, bank: Bank, lang: String, day: Long, progress: Progress): List<String> {
        val r = Random(day * 31 + exam.ordinal)
        fun part(s: Section) = exam.parts.first { it.section == s }
        fun made(s: Section, n: Int) = progress.weakest(part(s).topics, r).take(n).map { "$it#${r.nextInt(1_000_000)}" }
        fun read(s: Section, n: Int): List<String> {
            return exam.written(part(s), bank, lang).filter { it.passage == null }.shuffled(r).take(n).map { it.id }
        }
        return made(Section.MATHS, 4) + made(Section.REASONING, 3) + read(Section.GK, 2) + read(Section.LANGUAGE, 1)
    }
}

/** A full test in progress. Saved after every answer, so a phone call or a flat battery loses nothing. */
data class Mock(
    val exam: Exam,
    val lang: String,
    val ids: List<String>,
    /** The filled circle for each question, or -1. Like ink on the real sheet, it can't be changed. */
    val filled: List<Int> = List(ids.size) { -1 },
    val secondsLeft: Int = exam.minutes * 60,
    val at: Int = 0,
) {
    fun fill(question: Int, option: Int): Mock =
        if (filled[question] >= 0 || option !in 0..3) this else copy(filled = filled.toMutableList().also { it[question] = option })

    fun encode() = listOf(FORMAT, exam.name, lang, secondsLeft, at, filled.joinToString(","), ids.joinToString(",")).joinToString("\n")

    companion object {
        /** Raise this when a generator changes: an old id then gives a new question, so a half-done test would be marked wrongly. */
        const val FORMAT = "2"

        /** Null for a damaged file, or one from a version of the app with other questions. */
        fun decode(text: String, bank: Bank): Mock? = runCatching {
            val l = text.split("\n")
            require(l[0] == FORMAT)
            val m = Mock(Exam.valueOf(l[1]), l[2], l[6].split(","), l[5].split(",").map { it.toInt() }, l[3].toInt(), l[4].toInt())
            require(m.ids.size == m.filled.size && m.ids.size == m.exam.questions && m.at in m.ids.indices && m.filled.all { it in -1..3 })
            require(m.ids.all { bank.question(it) != null })
            m
        }.getOrNull()
    }
}

data class PartScore(val part: Part, val right: Int, val wrong: Int) {
    val blank get() = part.count - right - wrong
    val marks get() = right * part.marks
    val outOf get() = part.count * part.marks
}

data class Score(val exam: Exam, val parts: List<PartScore>) {
    val marks get() = parts.sumOf { it.marks }

    /** Whether the marks reach the minimum in the official rules. Reaching it doesn't promise a seat. */
    val reachesMinimum: Boolean get() = when (exam) {
        // At least 25% in every section and 40% overall.
        Exam.SAINIK -> parts.all { it.marks * 4 >= it.outOf } && marks * 10 >= exam.marks * 4
        // 14 marks in mental ability and environmental studies together, 7 in arithmetic, 7 in language.
        Exam.NAVODAYA -> parts[0].marks + parts[1].marks >= 1400 && parts[2].marks >= 700 && parts[3].marks >= 700
    }

    companion object {
        fun of(m: Mock, bank: Bank): Score {
            var from = 0
            return Score(m.exam, m.exam.parts.map { p ->
                val range = from until from + p.count
                from += p.count
                PartScore(p, range.count { m.filled[it] == bank.question(m.ids[it])!!.answer }, range.count { m.filled[it] >= 0 && m.filled[it] != bank.question(m.ids[it])!!.answer })
            })
        }
        /** Hundredths as marks: 125 is 1.25, 30000 is 300. */
        fun show(hundredths: Int): String = Frac.of(hundredths, 100).decimal()
    }
}
