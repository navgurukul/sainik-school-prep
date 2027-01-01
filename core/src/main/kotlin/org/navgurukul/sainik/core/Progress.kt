package org.navgurukul.sainik.core

import kotlin.random.Random

/** How a child is doing in one topic: how many answered, how many right, and the last five (newest first, 1 = right). */
data class Skill(val seen: Int = 0, val right: Int = 0, val last: String = "") {
    fun add(ok: Boolean) = Skill(seen + 1, right + if (ok) 1 else 0, ((if (ok) "1" else "0") + last).take(5))

    /** From 0 (needs work) to 1 (strong), from the last five answers. Few answers count as not yet known. */
    val strength: Double get() = (last.count { it == '1' } + 0.5) / (last.length + 2.0)
    val strong: Boolean get() = last.length == 5 && last.count { it == '1' } >= 4
}

/**
 * Everything the app remembers, kept on the phone only.
 * @param days days on which the daily ten was finished, as days since 1970, newest last
 * @param today each exam's latest daily ten, with the answers so far
 */
data class Progress(
    val lang: String = "",
    val skills: Map<String, Skill> = emptyMap(),
    val days: List<Long> = emptyList(),
    val today: Map<Exam, Daily> = emptyMap(),
    val best: Map<Exam, Int> = emptyMap(),
    /** Which exam leads the home screen, if the child has chosen one. */
    val exam: Exam? = null,
) {
    data class Daily(val day: Long, val exam: Exam, val lang: String, val ids: List<String>, val answers: List<Int> = emptyList()) {
        val finished get() = answers.size == ids.size
    }

    fun with(d: Daily) = copy(today = today + (d.exam to d))

    fun answered(q: Question, ok: Boolean) = copy(skills = skills + (q.topic to (skills[q.topic] ?: Skill()).add(ok)))

    fun finishedDay(day: Long) = if (days.lastOrNull()?.let { it >= day } == true) this else copy(days = (days + day).takeLast(400))

    /** Days in a row up to [day]. Today not being done yet doesn't break it; missing yesterday does. */
    fun streak(day: Long): Int {
        val done = days.toSet()
        var d = if (day in done) day else day - 1
        var n = 0
        while (d in done) { n++; d-- }
        return n
    }

    fun withMock(s: Score) = copy(best = best + (s.exam to maxOf(best[s.exam] ?: 0, s.marks)))

    /** [topics], the ones needing most work first. A little luck keeps every topic coming round. */
    fun weakest(topics: List<String>, r: Random): List<String> =
        topics.map { it to (skills[it] ?: Skill()).strength + r.nextDouble() * 0.5 }.sortedBy { it.second }.map { it.first }

    fun encode(): String = buildList {
        add("1")
        add("lang\t$lang")
        exam?.let { add("exam\t$it") }
        add("days\t${days.joinToString(",")}")
        today.values.forEach { add("today\t${it.day}\t${it.exam}\t${it.lang}\t${it.ids.joinToString(",")}\t${it.answers.joinToString(",")}") }
        best.forEach { (e, m) -> add("best\t$e\t$m") }
        skills.forEach { (t, s) -> add("skill\t$t\t${s.seen}\t${s.right}\t${s.last}") }
    }.joinToString("\n")

    companion object {
        /** Reads what it can: one damaged line never loses the rest. */
        fun decode(text: String): Progress = text.lines().drop(1).fold(Progress()) { p, line ->
            val f = line.split("\t")
            runCatching {
                when (f[0]) {
                    "lang" -> p.copy(lang = f[1])
                    "exam" -> p.copy(exam = Exam.valueOf(f[1]))
                    "days" -> p.copy(days = f[1].numbers().map { it.toLong() })
                    "today" -> p.with(Daily(f[1].toLong(), Exam.valueOf(f[2]), f[3], f[4].split(","), f[5].numbers().map { it.toInt() }))
                    "best" -> p.copy(best = p.best + (Exam.valueOf(f[1]) to f[2].toInt()))
                    "skill" -> p.copy(skills = p.skills + (f[1] to Skill(f[2].toInt(), f[3].toInt(), f[4])))
                    else -> p
                }
            }.getOrDefault(p)
        }
        private fun String.numbers() = split(",").filter { it.isNotBlank() }
    }
}

/** The next exam dates we know of. */
object Dates {
    /** AISSEE 2027: Sunday 31 January 2027, as days since 1970. */
    val sainik2027: Long = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.ROOT).run {
        clear(); set(2027, 0, 31); timeInMillis / 86_400_000L
    }

    /** Sainik leads until its exam day, then Navodaya, whose next exam is later in 2027. */
    fun leading(day: Long): Exam = if (day <= sainik2027) Exam.SAINIK else Exam.NAVODAYA

    /** Days until the Sainik exam, or null once it's over. */
    fun daysLeft(day: Long): Int? = (sainik2027 - day).takeIf { it >= 0 }?.toInt()
}
