package org.navgurukul.sainik.core

import kotlin.random.Random

/** Reasoning in words, letters and numbers. */
object Reasoning {
    private fun gen(topic: String, en: String, hi: String, make: (Random) -> Draft) = Generator("re.$topic", Section.REASONING, Words(en, hi), make)
    private fun Random.inRange(a: Int, b: Int) = nextInt(a, b + 1)
    private fun letter(i: Int) = ('A' + Math.floorMod(i, 26)).toString()

    /** Moves each letter of a word forward by [k], going round from Z to A. */
    private fun shift(word: String, k: Int) = word.map { letter(it - 'A' + k) }.joinToString("")

    private val directions = listOf(Words("North", "उत्तर"), Words("East", "पूर्व"), Words("South", "दक्षिण"), Words("West", "पश्चिम"))
    private val codeWords = listOf("CAT", "DOG", "SUN", "PEN", "BOOK", "TREE", "FISH", "LAMP", "MILK", "BIRD", "ROAD", "HAND", "GOLD", "DESK", "FARM")

    /** Family steps from a child: who a relation's relation is. Hindi names differ by side, so each chain is written out. */
    private class Kin(val en: String, val hi: String, val right: Words)
    private val kin = listOf(
        Kin("mother's mother", "माँ की माँ", Words("Grandmother (nani)", "नानी")), Kin("mother's father", "माँ के पिता", Words("Grandfather (nana)", "नाना")),
        Kin("father's mother", "पिता की माँ", Words("Grandmother (dadi)", "दादी")), Kin("father's father", "पिता के पिता", Words("Grandfather (dada)", "दादा")),
        Kin("mother's brother", "माँ के भाई", Words("Uncle (mama)", "मामा")), Kin("mother's sister", "माँ की बहन", Words("Aunt (mausi)", "मौसी")),
        Kin("father's sister", "पिता की बहन", Words("Aunt (bua)", "बुआ")), Kin("father's younger brother", "पिता के छोटे भाई", Words("Uncle (chacha)", "चाचा")),
        Kin("mother's brother's wife", "माँ के भाई की पत्नी", Words("Aunt (mami)", "मामी")), Kin("father's sister's husband", "पिता की बहन के पति", Words("Uncle (phupha)", "फूफा")),
    )
    private val girls = listOf(Words("Meena", "मीना"), Words("Asha", "आशा"), Words("Sunita", "सुनीता"), Words("Radha", "राधा"), Words("Fatima", "फ़ातिमा"), Words("Kiran", "किरण"), Words("Pooja", "पूजा"), Words("Anita", "अनीता"), Words("Geeta", "गीता"))

    val all = listOf(
        gen("series", "Number series", "संख्या शृंखला") { r ->
            val a = r.inRange(2, 20)
            when (r.nextInt(3)) {
                0 -> {
                    val d = r.inRange(3, 12); val s = List(5) { a + it * d }
                    next(s, "Each number is $d more than the one before.", "हर संख्या पिछली संख्या से $d अधिक है।", "${s[3]}+$d", listOf(s[4] + 1, s[4] - 2, s[4] + d), r)
                }
                1 -> {
                    val d = r.inRange(1, 5); val s = mutableListOf(a); repeat(4) { s.add(s.last() + d + it) }
                    next(s, "The gap grows by 1 each time. The next gap is ${d + 3}.", "अंतर हर बार 1 बढ़ता है। अगला अंतर ${d + 3} है।", "${s[3]}+${d + 3}", listOf(s[4] - 1, s[4] + 1, s[4] + 2), r)
                }
                else -> {
                    val b = r.inRange(2, 12); val k = r.inRange(2, 3); val s = mutableListOf(b); repeat(4) { s.add(s.last() * k) }
                    next(s, "Each number is $k times the one before.", "हर संख्या पिछली संख्या की $k गुनी है।", "${s[3]}*$k", listOf(s[4] - s[0], s[3] + s[2], s[3] * (k + 1)), r)
                }
            }
        },
        gen("letters", "Letter series", "अक्षर शृंखला") { r ->
            val d = r.inRange(2, 4); val a = r.nextInt(26 - 4 * d); val right = a + 4 * d
            val shown = (0..3).joinToString(", ") { letter(a + it * d) }
            Draft(
                Words("Which letter comes next? $shown, ?", "आगे कौन-सा अक्षर आएगा? $shown, ?"),
                (listOf(right) + listOf(right + 1, right - 1, right + 2, right - 2, right - 3).filter { it < 26 }.take(3)).map { Option(Words(letter(it))) },
                Words("Each letter is $d places after the one before. $d places after ${letter(right - d)} is ${letter(right)}.", "हर अक्षर पिछले अक्षर से $d स्थान आगे है। ${letter(right - d)} से $d स्थान आगे ${letter(right)} है।"),
            )
        },
        gen("code", "Coding", "कूट भाषा") { r ->
            val (w, x) = codeWords.shuffled(r); val k = r.inRange(1, 3)
            Draft(
                Words("In a code, $w is written as ${shift(w, k)}. How is $x written in the same code?", "किसी कूट भाषा में $w को ${shift(w, k)} लिखा जाता है। उसी भाषा में $x को कैसे लिखेंगे?"),
                listOf(shift(x, k), shift(x, k + 1), shift(x, -k), shift(x, k).dropLast(1) + letter(x.last() - 'A' + k + 1)).map { Option(Words(it)) },
                Words("Every letter moves $k ${if (k == 1) "place" else "places"} forward: ${x[0]} becomes ${shift(x.take(1), k)}, and so on. So $x becomes ${shift(x, k)}.",
                    "हर अक्षर $k स्थान आगे बढ़ता है: ${x[0]} से ${shift(x.take(1), k)}, और इसी तरह आगे। इसलिए $x से ${shift(x, k)} बनता है।"),
            )
        },
        gen("turns", "Directions", "दिशा ज्ञान") { r ->
            val start = r.nextInt(4); val turns = List(r.inRange(2, 4)) { if (r.nextBoolean()) 1 else -1 }
            val path = turns.runningFold(start) { d, t -> Math.floorMod(d + t, 4) }; val end = path.last()
            fun say(right: String, left: String, then: String, again: (String) -> String) = turns.mapIndexed { i, t -> (if (t == 1) right else left).let { if (i > 0 && turns[i - 1] == t) again(it) else it } }.joinToString(then)
            Draft(
                Words("You are facing ${directions[start].en}. You turn ${say("right", "left", ", then ") { "$it again" }}. Which direction do you face now?",
                    "आपका मुँह ${directions[start].hi} की ओर है। आप ${say("दाएँ", "बाएँ", ", फिर ") { "दोबारा $it" }} मुड़ते हैं। अब आपका मुँह किस दिशा में है?"),
                (listOf(end) + (0..3).filter { it != end }).map { Option(directions[it]) },
                Words("Follow each turn: ${path.joinToString(" → ") { directions[it].en }}.", "हर मोड़ को देखें: ${path.joinToString(" → ") { directions[it].hi }}।"),
            )
        },
        gen("rank", "Position in a row", "पंक्ति में स्थान") { r ->
            val left = r.inRange(5, 20); val right = r.inRange(5, 20); val n = left + right - 1
            fun hi(i: Int) = if (i == 6) "छठे" else "${i}वें" // 5 to 20 only; English is "th" for all of these
            Draft(
                Words("In a row, Ravi is ${left}th from the left and ${right}th from the right. How many children are in the row?", "एक पंक्ति में रवि बाएँ से ${hi(left)} और दाएँ से ${hi(right)} स्थान पर है। पंक्ति में कुल कितने बच्चे हैं?"),
                Maths.numbers(Frac.of(n), listOf(Frac.of(n + 1), Frac.of(n - 1), Frac.of(n + 2)), r),
                Words("$left + $right counts Ravi twice, so take away 1: $n.", "$left + $right में रवि दो बार गिना गया है, इसलिए 1 घटाएँ: $n।"),
                proof = "$left+$right-1",
            )
        },
        gen("oddnumber", "Odd number out", "बेमेल संख्या") { r ->
            val k = listOf(3, 4, 6, 7, 8, 9).random(r)
            val m = (3..12).shuffled(r).take(3).map { it * k }
            val odd = ((3 * k)..(12 * k)).filter { it % k != 0 && it % 2 == m[0] % 2 }.random(r)
            Draft(
                Words("Three of these numbers are in the table of $k. Which one is not?", "इनमें से तीन संख्याएँ $k के पहाड़े में हैं। कौन-सी नहीं है?"),
                (listOf(odd) + m).map { Option(Words("$it"), value = Frac.of(it)) },
                Words("$odd ÷ $k leaves ${odd % k} over. The others divide by $k exactly.", "$odd ÷ $k में ${odd % k} शेष बचता है। बाकी में $k का पूरा भाग जाता है।"),
            )
        },
        gen("numberpair", "Number pairs", "संख्या संबंध") { r ->
            val times = r.nextBoolean(); val k = r.inRange(3, 12)
            // 8 to 64 looks like a square, and 10 to 100 looks like "times 10", so the example never starts like that.
            val (a, b) = (3..15).filter { it != if (times) k else 10 }.shuffled(r)
            fun f(n: Int) = if (times) n * k else n * n
            Draft(
                Words("$a is to ${f(a)} as $b is to ?", "$a का जो संबंध ${f(a)} से है, वही संबंध $b का किससे है?"),
                // With one example, other rules fit too (add the same amount, multiply, square): never offer their answers.
                Maths.numbers(Frac.of(f(b)), listOf(f(b) + b, f(b) - b, f(b) + 1, f(b) - 1, f(b) + 2, f(b) + 3).filter { it != b + f(a) - a && it * a != b * f(a) && !(it == b * b && f(a) == a * a) }.map { Frac.of(it) }.take(3), r),
                if (times) Words("Multiply by $k: $a × $k = ${f(a)}, so $b × $k = ${f(b)}.", "$k से गुणा करें: $a × $k = ${f(a)}, इसलिए $b × $k = ${f(b)}।")
                else Words("Multiply the number by itself: $a × $a = ${f(a)}, so $b × $b = ${f(b)}.", "संख्या को उसी से गुणा करें: $a × $a = ${f(a)}, इसलिए $b × $b = ${f(b)}।"),
                proof = if (times) "$b*$k" else "$b*$b",
            )
        },
        gen("family", "Family relations", "पारिवारिक संबंध") { r ->
            val k = kin.random(r); val g = girls.random(r); val wrong = kin.filter { it !== k }.shuffled(r).take(3)
            Draft(
                Words("What does ${g.en} call her ${k.en}?", "${g.hi} ${if (k.hi.startsWith("पिता")) "के" else "की"} ${k.hi} को ${g.hi} क्या कहेगी?"),
                listOf(Option(k.right)) + wrong.map { Option(it.right) },
                Words("Go one step at a time, starting from ${g.en}. Your ${k.en} is your ${k.right.en.lowercase()}.", "${g.hi} से शुरू करके एक-एक कदम चलिए। ${k.hi} को \"${k.right.hi}\" कहते हैं।"),
            )
        },
    )

    private fun next(s: List<Int>, en: String, hi: String, proof: String, slips: List<Int>, r: Random) = Draft(
        Words("Which number comes next? ${s.take(4).joinToString(", ")}, ?", "आगे कौन-सी संख्या आएगी? ${s.take(4).joinToString(", ")}, ?"),
        Maths.numbers(Frac.of(s[4]), slips.map { Frac.of(it) }, r), Words("$en So it is ${s[4]}.", "$hi इसलिए उत्तर ${s[4]} है।"), proof = proof,
    )
}
