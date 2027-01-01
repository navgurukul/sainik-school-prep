package org.navgurukul.sainik.core

import kotlin.random.Random

/** The same words in English and Hindi. */
data class Words(val en: String, val hi: String) {
    constructor(both: String) : this(both, both)
    fun of(lang: String) = if (lang == "hi") hi else en
}

enum class Section { MATHS, REASONING, GK, LANGUAGE }

/** One answer a child can pick: words or a drawing. [value] is set for numbers, to prove options differ. */
data class Option(val words: Words? = null, val figure: Figure? = null, val value: Frac? = null) {
    /** Two options with the same identity would be equal or look the same, so a question may never have both. */
    val identity: Any get() = value ?: figure?.key ?: words!!.en
}

/**
 * @param id the topic, plus the seed for generated questions ("ma.lcm#812"): the same id always gives the same question
 * @param proof the sum that gives the right answer, worked out again by the tests
 */
data class Question(
    val id: String,
    val section: Section,
    val topic: String,
    val ask: Words,
    val options: List<Option>,
    val answer: Int,
    val why: Words,
    val figures: List<Figure> = emptyList(),
    val passage: Words? = null,
    val proof: String? = null,
) {
    /** Two questions with the same look are the same to a child, even if their ids differ. */
    val look: Any get() = listOf(ask.en, passage?.en, figures.map { it.key }, options.map { it.identity }.toSet())
}

/** A question before its options are shuffled: the right one comes first. */
class Draft(val ask: Words, val options: List<Option>, val why: Words, val figures: List<Figure> = emptyList(), val proof: String? = null)

/** Makes endless questions of one kind. [make] must depend only on the random numbers it is given. */
class Generator(val topic: String, val section: Section, val name: Words, private val make: (Random) -> Draft) {
    fun question(seed: Int): Question {
        // Mixed with the topic, so question 5 of one topic doesn't use the same numbers as question 5 of another.
        val r = Random(seed.toLong() * 1_000_003L + topic.hashCode())
        val d = make(r)
        val order = d.options.indices.shuffled(r)
        return Question("$topic#$seed", section, topic, d.ask, order.map { d.options[it] }, order.indexOf(0), d.why, d.figures, proof = d.proof)
    }
}

object Generators {
    val all: List<Generator> = Maths.all + Reasoning.all + FigureReasoning.all
    private val byTopic = all.associateBy { it.topic }

    fun topic(topic: String): Generator? = byTopic[topic]

    /** Rebuilds a generated question from its id, or null if it isn't one. */
    fun byId(id: String): Question? {
        val seed = id.substringAfter('#', "").toIntOrNull() ?: return null
        return byTopic[id.substringBefore('#')]?.question(seed)
    }
}
