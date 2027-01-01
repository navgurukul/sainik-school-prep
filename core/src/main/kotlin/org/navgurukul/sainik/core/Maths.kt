package org.navgurukul.sainik.core

import kotlin.random.Random

/** Maths for the Class 6 entrance exams. Wrong options come first from mistakes children really make. */
object Maths {
    private fun gen(topic: String, en: String, hi: String, make: (Random) -> Draft) = Generator("ma.$topic", Section.MATHS, Words(en, hi), make)
    private val Int.f get() = Frac.of(this)
    private fun Random.of(vararg xs: Int) = xs[nextInt(xs.size)]
    private fun Random.inRange(a: Int, b: Int) = nextInt(a, b + 1)

    /** The right number first, then three different wrong ones: the [slips] that differ, topped up with near misses. */
    internal fun numbers(right: Frac, slips: List<Frac>, r: Random, show: (Frac) -> Words = { Words(it.toString()) }): List<Option> {
        val zero = 0.f
        val picked = linkedSetOf(right)
        for (s in slips) if (picked.size < 4 && s > zero) picked.add(s)
        val step = if (right.d != 1L) Frac.of(1, right.d) else when {
            right.n >= 1000 -> 100.f
            right.n >= 200 -> 10.f
            right.n % 10 == 0L && right.n >= 50 -> 10.f
            else -> 1.f
        }
        val near = listOf(1, -1, 2, -2).shuffled(r) + (3..12)
        for (k in near) if (picked.size < 4) (right + step * k.f).let { if (it > zero) picked.add(it) }
        return picked.map { Option(show(it), value = it) }
    }

    private fun unit(en: String, hi: String): (Frac) -> Words = { Words("$it $en", "$it $hi") }
    private val rupees: (Frac) -> Words = { Words("₹$it") }
    private val degrees: (Frac) -> Words = { Words("$it°") }
    private fun whole(vararg xs: Frac) = xs.filter { it.d == 1L }

    val all = listOf(
        gen("place", "Place value", "स्थानीय मान") { r ->
            val digits = (1..9).shuffled(r).take(r.inRange(5, 7))
            val number = digits.fold(0L) { n, d -> n * 10 + d }
            val at = r.nextInt(digits.size - 2)
            val power = (1..digits.size - 1 - at).fold(1L) { p, _ -> p * 10 }
            val d = digits[at]
            val right = Frac.of(d * power)
            Draft(
                Words("What is the place value of $d in ${indian(number)}?", "${indian(number)} में $d का स्थानीय मान क्या है?"),
                numbers(right, listOf(Frac.of(d * power / 10), Frac.of(d * power * 10), d.f), r),
                Words("$d stands in the ${indian(power)}s place, so its place value is $d × ${indian(power)} = $right.",
                    "$d का स्थान ${indian(power)} का है, इसलिए स्थानीय मान $d × ${indian(power)} = $right है।"),
                proof = "$d*$power",
            )
        },
        gen("rounding", "Rounding", "सन्निकटन") { r ->
            val to = r.of(10, 100, 1000); var n = r.inRange(to / 10 * 12, 9999)
            if (n % to == 0 || n % to == to / 2) n += 1
            val down = n / to * to; val right = if (n % to * 2 >= to) down + to else down
            Draft(
                Words("Round ${indian(n)} to the nearest ${indian(to)}.", "${indian(n)} को निकटतम ${indian(to)} तक सन्निकटित कीजिए।"),
                numbers(right.f, listOf((if (right == down) down + to else down).f, (right + to).f, (right + 2 * to).f, (right + 3 * to).f), r),
                Words("${indian(n)} lies between ${indian(down)} and ${indian(down + to)}. It is nearer to ${indian(right)}.",
                    "${indian(n)}, ${indian(down)} और ${indian(down + to)} के बीच है। यह ${indian(right)} के ज़्यादा पास है।"),
                proof = if (right == down) "$n-${n % to}" else "$n+${to - n % to}",
            )
        },
        gen("digits", "Making numbers", "संख्याएँ बनाना") { r ->
            val set = (1..9).shuffled(r).take(3); val (a, b, c) = set.sorted()
            val small = a * 100 + b * 10 + c; val big = c * 100 + b * 10 + a
            Draft(
                Words("Using the digits ${set[0]}, ${set[1]} and ${set[2]} once each, make the greatest and the smallest 3-digit numbers. What is their difference?",
                    "अंक ${set[0]}, ${set[1]} और ${set[2]} को एक-एक बार लेकर तीन अंकों की सबसे बड़ी और सबसे छोटी संख्या बनाइए। दोनों का अंतर क्या है?"),
                numbers((big - small).f, listOf((big - small + 100).f, (big + small).f, (big - small - 9).f), r),
                Words("The greatest is $big and the smallest is $small. $big − $small = ${big - small}.",
                    "सबसे बड़ी संख्या $big और सबसे छोटी $small है। $big − $small = ${big - small}।"),
                proof = "$big-$small",
            )
        },
        gen("simplify", "Simplification", "सरलीकरण") { r ->
            val e = r.inRange(2, 9); val q = r.inRange(2, 9); val b = r.inRange(3, 12); val c = r.inRange(3, 9); val a = r.inRange(q + 5, 60)
            val right = a + b * c - q
            Draft(
                Words("Find the value: $a + $b × $c − ${e * q} ÷ $e", "मान ज्ञात कीजिए: $a + $b × $c − ${e * q} ÷ $e"),
                numbers(right.f, listOf(((a + b) * c - q).f, (a + b * c + q).f, (right + c).f), r),
                Words("Divide and multiply first: ${e * q} ÷ $e = $q and $b × $c = ${b * c}. Then $a + ${b * c} − $q = $right.",
                    "पहले भाग और गुणा करें: ${e * q} ÷ $e = $q और $b × $c = ${b * c}। फिर $a + ${b * c} − $q = $right।"),
                proof = "$a+$b*$c-${e * q}/$e",
            )
        },
        gen("lcm", "LCM", "लघुत्तम समापवर्त्य") { r ->
            val g = r.inRange(2, 8); val (x, y) = coprime(r); val a = g * x; val b = g * y; val l = lcm(a, b)
            Draft(
                Words("What is the LCM of $a and $b?", "$a और $b का लघुत्तम समापवर्त्य (LCM) क्या है?"),
                numbers(l.f, listOf(g.f, (a * b).f, (l * 2).f), r),
                Words("$l is the smallest number in both tables: $a × $y = $l and $b × $x = $l.",
                    "$l दोनों पहाड़ों में आने वाली सबसे छोटी संख्या है: $a × $y = $l और $b × $x = $l।"),
                proof = "lcm($a,$b)",
            )
        },
        gen("hcf", "HCF", "महत्तम समापवर्तक") { r ->
            val g = r.inRange(3, 15); val (x, y) = coprime(r); val a = g * x; val b = g * y
            Draft(
                Words("What is the HCF of $a and $b?", "$a और $b का महत्तम समापवर्तक (HCF) क्या है?"),
                numbers(g.f, listOf((g * 2).f, lcm(a, b).f, x.f), r),
                Words("$a = $g × $x and $b = $g × $y. $x and $y have no common factor except 1, so the HCF is $g.",
                    "$a = $g × $x और $b = $g × $y। $x और $y में 1 के सिवा कोई समान गुणनखंड नहीं है, इसलिए HCF $g है।"),
                proof = "hcf($a,$b)",
            )
        },
        gen("bells", "LCM in daily life", "LCM के सवाल") { r ->
            val g = r.inRange(2, 6); val (x, y) = coprime(r); val a = g * x; val b = g * y; val l = lcm(a, b)
            Draft(
                Words("Two bells ring together now. One rings every $a minutes and the other every $b minutes. After how many minutes will they next ring together?",
                    "दो घंटियाँ अभी एक साथ बजीं। एक घंटी हर $a मिनट में और दूसरी हर $b मिनट में बजती है। कितने मिनट बाद वे फिर एक साथ बजेंगी?"),
                numbers(l.f, listOf((a + b).f, (a * b).f, g.f), r, unit("minutes", "मिनट")),
                Words("They ring together at the LCM of $a and $b, which is $l minutes.", "वे $a और $b के LCM पर एक साथ बजेंगी, यानी $l मिनट बाद।"),
                proof = "lcm($a,$b)",
            )
        },
        gen("fracsum", "Adding fractions", "भिन्नों का जोड़") { r ->
            val b = r.inRange(2, 9); var d = r.inRange(2, 9); if (d == b) d = if (b == 9) 8 else b + 1
            val a = r.inRange(1, b - 1); val c = r.inRange(1, d - 1)
            val right = Frac.of(a, b) + Frac.of(c, d); val l = lcm(b, d); val top = a * l / b + c * l / d
            val simpler = if (right.toString() == "$top/$l") "" else " = $right"
            Draft(
                Words("What is $a/$b + $c/$d?", "$a/$b + $c/$d का मान क्या है?"),
                numbers(right, listOf(Frac.of(a + c, b + d), Frac.of(a + c, l), Frac.of(a * c, b * d)), r),
                Words("Make the bottom numbers equal: ${a * l / b}/$l + ${c * l / d}/$l = $top/$l$simpler.", "हर बराबर करें: ${a * l / b}/$l + ${c * l / d}/$l = $top/$l$simpler।"),
                proof = "$a/$b+$c/$d",
            )
        },
        gen("fracof", "Fraction of a number", "संख्या का भाग") { r ->
            // A real class: 20 to 50 children, and more than half of them came.
            val b = r.inRange(3, 9); val a = (b / 2 + 1 until b).filter { gcd(it, b) == 1 }.random(r); val k = (20..50).filter { it % b == 0 }.random(r) / b; val n = b * k
            Draft(
                Words("A class has $n children. $a/$b of them came today. How many children came?", "एक कक्षा में $n बच्चे हैं। आज उनमें से $a/$b बच्चे आए। कितने बच्चे आए?"),
                numbers((a * k).f, listOf((n - a * k).f, k.f, (n - a).f), r),
                Words("$n ÷ $b = $k, and $k × $a = ${a * k}.", "$n ÷ $b = $k, और $k × $a = ${a * k}।"),
                proof = "$n*$a/$b",
            )
        },
        gen("fracbig", "Comparing fractions", "भिन्नों की तुलना") { r ->
            val set = linkedSetOf<Frac>()
            while (set.size < 4) { val d = r.inRange(3, 12); set.add(Frac.of(r.inRange(1, d - 1), d)) }
            val s = set.sortedDescending(); val l = s.fold(1) { m, f -> lcm(m, f.d.toInt()) }
            val same = s.joinToString(", ") { if (it.d.toInt() == l) "$it" else "$it = ${it.n * l / it.d}/$l" }
            Draft(
                Words("Which of these fractions is the greatest?", "इनमें से सबसे बड़ी भिन्न कौन-सी है?"), s.map { Option(Words("$it"), value = it) },
                Words("With the same bottom number: $same. So ${s[0]} is the greatest.", "समान हर लेने पर: $same। इसलिए ${s[0]} सबसे बड़ी है।"),
                proof = s.drop(1).fold("${s[0]}") { m, f -> "max($m,$f)" },
            )
        },
        gen("decimal", "Decimals", "दशमलव") { r ->
            val a = Frac.of(r.inRange(11, 99), 10); val b = Frac.of(r.inRange(101, 999), 100); val right = a + b
            Draft(
                Words("What is ${a.decimal()} + ${b.decimal()}?", "${a.decimal()} + ${b.decimal()} का मान क्या है?"),
                numbers(right, listOf(a / 10.f + b, right + Frac.of(1, 10), right * 10.f), r) { Words(it.decimal()) },
                Words("Write the decimal points one below the other, then add: ${right.decimal()}.", "दशमलव बिंदु एक के नीचे एक लिखकर जोड़ें: ${right.decimal()}।"),
                proof = "${a.n}/${a.d}+${b.n}/${b.d}",
            )
        },
        gen("unitary", "Unitary method", "ऐकिक नियम") { r ->
            val a = r.inRange(3, 12); var b = r.inRange(3, 15); if (b == a) b++; val p = r.inRange(8, 45)
            Draft(
                Words("$a notebooks cost ₹${a * p}. How much do $b notebooks cost?", "$a कॉपियों का मूल्य ₹${a * p} है। $b कॉपियों का मूल्य कितना होगा?"),
                numbers((b * p).f, listOf((a * p + b).f, ((b + 1) * p).f, ((b - 1) * p).f), r, rupees),
                Words("One notebook costs ₹${a * p} ÷ $a = ₹$p. So $b cost ₹$p × $b = ₹${indian(b * p)}.", "एक कॉपी का मूल्य ₹${a * p} ÷ $a = ₹$p है। इसलिए $b कॉपियों का मूल्य ₹$p × $b = ₹${indian(b * p)} होगा।"),
                proof = "${a * p}/$a*$b",
            )
        },
        gen("ratio", "Ratio", "अनुपात") { r ->
            val (p, q) = coprime(r); val x = minOf(p, q); val y = maxOf(p, q); val k = r.inRange(5, 40); val n = (x + y) * k
            Draft(
                Words("₹${indian(n)} is shared between two sisters in the ratio $x : $y. How much is the bigger share?", "₹${indian(n)} को दो बहनों में $x : $y के अनुपात में बाँटा गया। बड़ा हिस्सा कितना है?"),
                numbers((y * k).f, whole((x * k).f, k.f, Frac.of(n, 2)), r, rupees),
                Words("There are $x + $y = ${x + y} parts. One part is ₹$k, so the bigger share is $y × ₹$k = ₹${indian(y * k)}.", "कुल भाग $x + $y = ${x + y} हैं। एक भाग ₹$k का है, इसलिए बड़ा हिस्सा $y × ₹$k = ₹${indian(y * k)} है।"),
                proof = "$n/($x+$y)*$y",
            )
        },
        gen("percent", "Percentage", "प्रतिशत") { r ->
            val p = r.of(5, 10, 15, 20, 25, 30, 40, 60, 75); val n = r.inRange(2, 30) * 20; val right = Frac.of(n * p, 100)
            Draft(
                Words("What is $p% of $n?", "$n का $p% कितना होता है?"),
                numbers(right, whole(n.f - right, right / 10.f, right * 10.f), r),
                Words("$p% means $p out of 100. $n × $p ÷ 100 = $right.", "$p% का अर्थ है 100 में से $p। $n × $p ÷ 100 = $right।"),
                proof = "$n*$p/100",
            )
        },
        gen("profit", "Profit and loss", "लाभ और हानि") { r ->
            val cp = r.inRange(2, 20) * 100; val p = r.of(5, 10, 15, 20, 25, 30); val gain = r.nextBoolean(); val change = cp * p / 100; val sp = if (gain) cp + change else cp - change
            val c = indian(cp); val s = indian(sp)
            Draft(
                Words("A shopkeeper buys a bag for ₹$c and sells it for ₹$s. What is the ${if (gain) "profit" else "loss"} per cent?",
                    "एक दुकानदार ने एक बैग ₹$c में खरीदा और ₹$s में बेचा। ${if (gain) "लाभ कितने प्रतिशत हुआ" else "हानि कितने प्रतिशत हुई"}?"),
                numbers(p.f, listOf((p + 5).f, (p * 2).f, (100 - p).f), r) { Words("$it%") },
                if (gain) Words("Profit = ₹$s − ₹$c = ₹$change. $change ÷ $c × 100 = $p%.", "लाभ = ₹$s − ₹$c = ₹$change। $change ÷ $c × 100 = $p%।")
                else Words("Loss = ₹$c − ₹$s = ₹$change. $change ÷ $c × 100 = $p%.", "हानि = ₹$c − ₹$s = ₹$change। $change ÷ $c × 100 = $p%।"),
                proof = if (gain) "($sp-$cp)/$cp*100" else "($cp-$sp)/$cp*100",
            )
        },
        gen("average", "Average", "औसत") { r ->
            val avg = r.inRange(12, 60); val a = r.inRange(1, 9); val b = r.inRange(1, 9)
            val xs = listOf(avg - a, avg + b, avg + a, avg - b).shuffled(r); val sum = xs.sum()
            Draft(
                Words("What is the average of ${xs.joinToString(", ")}?", "${xs.joinToString(", ")} का औसत क्या है?"),
                numbers(avg.f, listOf((sum / 2).f, sum.f, (avg + 2).f), r),
                Words("The total is $sum. There are 4 numbers, so $sum ÷ 4 = $avg.", "कुल योग $sum है। संख्याएँ 4 हैं, इसलिए $sum ÷ 4 = $avg।"),
                proof = "(${xs.joinToString("+")})/4",
            )
        },
        gen("interest", "Simple interest", "साधारण ब्याज") { r ->
            val p = r.inRange(2, 30) * 100; val rate = r.inRange(4, 12); val t = r.inRange(2, 5); val si = p * rate * t / 100
            Draft(
                Words("What is the simple interest on ₹${indian(p)} at $rate% a year for $t years?", "₹${indian(p)} पर $rate% वार्षिक दर से $t वर्ष का साधारण ब्याज कितना होगा?"),
                numbers(si.f, listOf((p + si).f, (p * rate / 100).f, (si * 2).f), r, rupees),
                Words("${indian(p)} × $rate × $t ÷ 100 = ₹${indian(si)}.", "${indian(p)} × $rate × $t ÷ 100 = ₹${indian(si)}।"),
                proof = "$p*$rate*$t/100",
            )
        },
        gen("area", "Area", "क्षेत्रफल") { r ->
            val w = r.inRange(4, 20); val l = w + r.inRange(2, 15)
            Draft(
                Words("A rectangular garden is $l m long and $w m wide. What is its area?", "एक आयताकार बगीचा $l मीटर लंबा और $w मीटर चौड़ा है। उसका क्षेत्रफल कितना है?"),
                numbers((l * w).f, listOf((2 * (l + w)).f, (l + w).f, (l * w + l).f), r, unit("sq m", "वर्ग मीटर")),
                Words("Area = length × width = $l × $w = ${l * w} sq m.", "क्षेत्रफल = लंबाई × चौड़ाई = $l × $w = ${l * w} वर्ग मीटर।"),
                proof = "$l*$w",
            )
        },
        gen("perimeter", "Perimeter", "परिमाप") { r ->
            val w = r.inRange(4, 30); val l = w + r.inRange(1, 20)
            Draft(
                Words("A rectangle is $l cm long and $w cm wide. What is its perimeter?", "एक आयत $l सेमी लंबा और $w सेमी चौड़ा है। उसका परिमाप कितना है?"),
                numbers((2 * (l + w)).f, listOf((l + w).f, (l * w).f, (2 * l + w).f), r, unit("cm", "सेमी")),
                Words("Go all the way round: $l + $w + $l + $w = ${2 * (l + w)} cm.", "चारों भुजाएँ जोड़ें: $l + $w + $l + $w = ${2 * (l + w)} सेमी।"),
                proof = "2*($l+$w)",
            )
        },
        gen("volume", "Volume", "आयतन") { r ->
            val (b, a) = listOf(r.inRange(3, 12), r.inRange(3, 10)).sorted(); val c = r.inRange(2, 8)
            Draft(
                Words("A box is $a cm long, $b cm wide and $c cm high. What is its volume?", "एक डिब्बा $a सेमी लंबा, $b सेमी चौड़ा और $c सेमी ऊँचा है। उसका आयतन कितना है?"),
                numbers((a * b * c).f, listOf((a * b).f, (a + b + c).f, (2 * (a * b + b * c + c * a)).f), r, unit("cubic cm", "घन सेमी")),
                Words("Volume = length × width × height = $a × $b × $c = ${a * b * c} cubic cm.", "आयतन = लंबाई × चौड़ाई × ऊँचाई = $a × $b × $c = ${a * b * c} घन सेमी।"),
                proof = "$a*$b*$c",
            )
        },
        gen("circle", "Circle", "वृत्त") { r ->
            val rad = r.inRange(3, 60); val half = r.nextBoolean(); val d = 2 * rad
            Draft(
                if (half) Words("The diameter of a circle is $d cm. What is its radius?", "एक वृत्त का व्यास $d सेमी है। उसकी त्रिज्या कितनी है?")
                else Words("The radius of a circle is $rad cm. What is its diameter?", "एक वृत्त की त्रिज्या $rad सेमी है। उसका व्यास कितना है?"),
                if (half) numbers(rad.f, listOf(d.f, (2 * d).f, (rad + 2).f), r, unit("cm", "सेमी")) else numbers(d.f, listOf(rad.f, (3 * rad).f, (d + 2).f), r, unit("cm", "सेमी")),
                Words("The diameter goes right across the circle, so it is twice the radius: $rad × 2 = $d cm.", "व्यास वृत्त के आर-पार जाता है, इसलिए वह त्रिज्या का दोगुना होता है: $rad × 2 = $d सेमी।"),
                proof = if (half) "$d/2" else "$rad*2",
            )
        },
        gen("angletype", "Types of angles", "कोणों के प्रकार") { r ->
            val kinds = listOf(Words("Acute angle", "न्यून कोण") to 11..88, Words("Obtuse angle", "अधिक कोण") to 92..178, Words("Reflex angle", "प्रतिवर्ती कोण") to 182..355, Words("Right angle", "समकोण") to 90..90)
            val (kind, range) = kinds[listOf(0, 1, 2).random(r)]; val a = range.random(r)
            Draft(
                Words("What type of angle is $a°?", "$a° किस प्रकार का कोण है?"), (listOf(kind) + kinds.map { it.first }.filter { it != kind }).map { Option(it) },
                Words("Less than 90° is \"acute\", exactly 90° is \"right\", between 90° and 180° is \"obtuse\", and more than 180° is \"reflex\".",
                    "90° से कम \"न्यून कोण\", ठीक 90° \"समकोण\", 90° और 180° के बीच \"अधिक कोण\", और 180° से ज़्यादा \"प्रतिवर्ती कोण\" होता है।"),
            )
        },
        gen("angles", "Angle pairs", "कोणों के जोड़े") { r ->
            val sum = r.of(90, 180); val a = r.inRange(11, sum - 11)
            val en = if (sum == 90) "complementary" else "supplementary"; val hi = if (sum == 90) "पूरक" else "संपूरक"
            Draft(
                Words("Two angles are $en. One of them is $a°. What is the other?", "दो कोण $hi हैं। उनमें से एक $a° का है। दूसरा कोण कितने अंश का है?"),
                numbers((sum - a).f, listOf((270 - sum - a).f, (360 - a).f, (sum - a + 10).f), r, degrees),
                Words("\"Complementary\" angles add up to 90° and \"supplementary\" angles to 180°. $sum° − $a° = ${sum - a}°.", "\"पूरक\" कोणों का योग 90° और \"संपूरक\" कोणों का योग 180° होता है। $sum° − $a° = ${sum - a}°।"),
                proof = "$sum-$a",
            )
        },
        gen("triangle", "Angles of a triangle", "त्रिभुज के कोण") { r ->
            val a = r.inRange(25, 85); val b = r.inRange(25, 80)
            Draft(
                Words("Two angles of a triangle are $a° and $b°. What is the third angle?", "एक त्रिभुज के दो कोण $a° और $b° हैं। तीसरा कोण कितने अंश का है?"),
                numbers((180 - a - b).f, listOf((a + b).f, (180 - a).f, (360 - a - b).f), r, degrees),
                Words("The angles of a triangle add up to 180°. 180° − $a° − $b° = ${180 - a - b}°.", "त्रिभुज के तीनों कोणों का योग 180° होता है। 180° − $a° − $b° = ${180 - a - b}°।"),
                proof = "180-$a-$b",
            )
        },
        gen("speed", "Speed and time", "चाल और समय") { r ->
            val v = r.inRange(6, 16) * 5; val t = r.inRange(2, 8)
            Draft(
                Words("A bus travels ${v * t} km in $t hours at a steady speed. What is its speed?", "एक बस एकसमान चाल से $t घंटे में ${v * t} किमी चलती है। उसकी चाल कितनी है?"),
                numbers(v.f, listOf((v + 5).f, (v - 5).f, (v + 10).f), r, unit("km per hour", "किमी प्रति घंटा")),
                Words("Speed = distance ÷ time = ${v * t} ÷ $t = $v km per hour.", "चाल = दूरी ÷ समय = ${v * t} ÷ $t = $v किमी प्रति घंटा।"),
                proof = "${v * t}/$t",
            )
        },
        gen("units", "Changing units", "इकाई बदलना") { r ->
            data class U(val en: String, val hi: String, val toEn: String, val toHi: String, val k: Int)
            val u = listOf(U("km", "किमी", "metres", "मीटर", 1000), U("kg", "किग्रा", "grams", "ग्राम", 1000), U("litres", "लीटर", "millilitres", "मिलीलीटर", 1000), U("metres", "मीटर", "centimetres", "सेंटीमीटर", 100)).random(r)
            val q = Frac.of(r.inRange(1, 9) * 10 + r.inRange(1, 9), 10); val right = q * u.k.f
            Draft(
                Words("How many ${u.toEn} are there in ${q.decimal()} ${u.en}?", "${q.decimal()} ${u.hi} में कितने ${u.toHi} होते हैं?"),
                numbers(right, whole(right / 10.f, right * 10.f, right / 100.f), r),
                Words("1 ${u.en.removeSuffix("s")} = ${indian(u.k)} ${u.toEn}. ${q.decimal()} × ${indian(u.k)} = $right.", "1 ${u.hi} = ${indian(u.k)} ${u.toHi}। ${q.decimal()} × ${indian(u.k)} = $right।"),
                proof = "${q.n}/${q.d}*${u.k}",
            )
        },
        gen("roman", "Roman numerals", "रोमन संख्याएँ") { r ->
            val n = r.inRange(14, 99)
            Draft(
                Words("Which number is ${roman(n)}?", "${roman(n)} कौन-सी संख्या है?"),
                numbers(n.f, listOf(if (n % 5 == 4) (n + 2).f else (n + 1).f, (n + 10).f, (n - 10).f), r),
                Words("${romanParts(n)} = $n.", "${romanParts(n)} = $n।"), proof = "$n",
            )
        },
        gen("prime", "Prime numbers", "अभाज्य संख्याएँ") { r ->
            val p = (11..97).filter(::isPrime).random(r)
            val wrong = (21..99).filter { it % 2 == 1 && it % 5 != 0 && !isPrime(it) }.shuffled(r).take(3)
            val a = wrong[0]; val f = (2..a).first { a % it == 0 }
            Draft(
                Words("Which of these is a prime number?", "इनमें से अभाज्य संख्या कौन-सी है?"), (listOf(p) + wrong).map { Option(Words("$it"), value = it.f) },
                Words("$p can be divided only by 1 and $p. The others have more factors, for example $a = $f × ${a / f}.", "$p में केवल 1 और $p का पूरा भाग जाता है। बाकी के और भी गुणनखंड हैं, जैसे $a = $f × ${a / f}।"),
                proof = "$p",
            )
        },
        gen("temperature", "Temperature", "तापमान") { r ->
            val back = r.nextBoolean(); val c = r.inRange(1, 20) * 5; val f = c * 9 / 5 + 32
            if (back) Draft(
                Words("What is $f°F in Celsius?", "$f°F सेल्सियस में कितना होगा?"),
                numbers(c.f, listOf((f - 32).f, (c + 5).f, (c + 10).f), r) { Words("$it°C") },
                Words("Take away 32, multiply by 5, then divide by 9: ($f − 32) × 5 ÷ 9 = $c°C.", "32 घटाएँ, 5 से गुणा करें, फिर 9 से भाग दें: ($f − 32) × 5 ÷ 9 = $c°C।"),
                proof = "($f-32)*5/9",
            ) else Draft(
                Words("What is $c°C in Fahrenheit?", "$c°C फ़ारेनहाइट में कितना होगा?"),
                numbers(f.f, listOf((c * 9 / 5).f, (c + 32).f, (f + 9).f), r) { Words("$it°F") },
                Words("Multiply by 9, divide by 5, then add 32: $c × 9 ÷ 5 + 32 = $f°F.", "9 से गुणा करें, 5 से भाग दें, फिर 32 जोड़ें: $c × 9 ÷ 5 + 32 = $f°F।"),
                proof = "$c*9/5+32",
            )
        },
    )

    private fun coprime(r: Random): Pair<Int, Int> {
        while (true) { val x = r.inRange(2, 9); val y = r.inRange(2, 9); if (x != y && gcd(x, y) == 1) return x to y }
    }

    internal fun isPrime(n: Int) = n > 1 && (2 until n).none { n % it == 0 }

    private val symbols = listOf(90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    private fun romanPieces(n: Int): List<Pair<Int, String>> {
        var left = n
        val out = mutableListOf<Pair<Int, String>>()
        for ((v, s) in symbols) while (left >= v) { out.add(v to s); left -= v }
        return out
    }
    internal fun roman(n: Int) = romanPieces(n).joinToString("") { it.second }
    private fun romanParts(n: Int) = romanPieces(n).joinToString(" + ") { "${it.second} (${it.first})" }
}
