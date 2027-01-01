package org.navgurukul.sainik.core

/** Numbers as words, the way a child says them aloud: Hindi (Devanagari) and Indian English. 0 to 1000. */
object NumberWords {
    /** 0 to 100. Hindi number names below 100 don't follow a rule, so each one is written out. */
    private val HI = listOf(
        "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ", "दस",
        "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस", "बीस",
        "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस", "तीस",
        "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अड़तीस", "उनतालीस", "चालीस",
        "इकतालीस", "बयालीस", "तैंतालीस", "चवालीस", "पैंतालीस", "छियालीस", "सैंतालीस", "अड़तालीस", "उनचास", "पचास",
        "इक्यावन", "बावन", "तिरपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ", "साठ",
        "इकसठ", "बासठ", "तिरसठ", "चौंसठ", "पैंसठ", "छियासठ", "सड़सठ", "अड़सठ", "उनहत्तर", "सत्तर",
        "इकहत्तर", "बहत्तर", "तिहत्तर", "चौहत्तर", "पचहत्तर", "छिहत्तर", "सतहत्तर", "अठहत्तर", "उन्यासी", "अस्सी",
        "इक्यासी", "बयासी", "तिरासी", "चौरासी", "पचासी", "छियासी", "सत्तासी", "अट्ठासी", "नवासी", "नब्बे",
        "इक्यानवे", "बानवे", "तिरानवे", "चौरानवे", "पचानवे", "छियानवे", "सत्तानवे", "अट्ठानवे", "निन्यानवे", "सौ",
    )

    private val EN_ONES = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    private val EN_TENS = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    fun hi(n: Int): String {
        require(n in 0..1000) { "$n is out of range" }
        if (n <= 100) return HI[n]
        if (n == 1000) return "एक हज़ार"
        val rest = n % 100
        val hundreds = "${HI[n / 100]} सौ"
        return if (rest == 0) hundreds else "$hundreds ${HI[rest]}"
    }

    fun en(n: Int): String {
        require(n in 0..1000) { "$n is out of range" }
        if (n == 1000) return "one thousand"
        if (n >= 100) {
            val rest = n % 100
            val hundreds = "${EN_ONES[n / 100]} hundred"
            return if (rest == 0) hundreds else "$hundreds and ${en(rest)}"
        }
        if (n < 20) return EN_ONES[n]
        val ones = n % 10
        return if (ones == 0) EN_TENS[n / 10] else "${EN_TENS[n / 10]}-${EN_ONES[ones]}"
    }

    fun of(lang: String, n: Int) = if (lang == "hi") hi(n) else en(n)
}
