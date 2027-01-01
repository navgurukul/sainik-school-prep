package org.navgurukul.sainik.core

import org.navgurukul.sainik.core.Figure.Companion.dot
import org.navgurukul.sainik.core.Figure.Companion.line
import org.navgurukul.sainik.core.Figure.Companion.path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Figure questions, drawn from scratch by the app. */
object FigureReasoning {
    private fun gen(topic: String, en: String, hi: String, make: (Random) -> Draft) = Generator("fi.$topic", Section.REASONING, Words(en, hi), make)

    /**
     * Pictures that look different after every turn and when mirrored (the tests check this), so a turned picture can
     * never be mistaken for its mirror image.
     */
    internal fun shapes(a: Ink, b: Ink): List<Figure> = listOf(
        // a flag, an L, a square with a corner and a dot, a clock hand, a one-sided arrow, a ramp, a hammer, the letter F
        Figure.of(line(-0.3, -0.85, -0.3, 0.85), path(-0.3, -0.85, 0.65, -0.5, -0.3, -0.1, ink = a)),
        Figure.of(path(-0.5, -0.8, 0.0, -0.8, 0.0, 0.3, 0.6, 0.3, 0.6, 0.8, -0.5, 0.8, ink = a)),
        Figure.of(path(-0.6, -0.6, 0.6, -0.6, 0.6, 0.6, -0.6, 0.6), path(-0.6, -0.6, 0.0, -0.6, -0.6, 0.0, ink = a), dot(0.3, -0.3, 0.14, b)),
        Figure.of(dot(0.0, 0.0, 0.75, Ink.NONE), line(0.0, 0.0, 0.0, -0.75), dot(0.4, 0.0, 0.15, b)),
        Figure.of(path(0.0, -0.8, 0.6, -0.2, 0.0, -0.2, ink = a), line(0.0, -0.8, 0.0, 0.8), dot(-0.3, 0.4, 0.13, b)),
        Figure.of(path(-0.65, 0.65, 0.65, 0.65, -0.65, -0.65), dot(-0.4, 0.2, 0.13, b), path(0.1, 0.65, 0.65, 0.65, 0.1, 0.1, ink = a)),
        Figure.of(line(-0.7, 0.0, 0.7, 0.0), dot(-0.7, 0.0, 0.16, b), path(0.7, 0.0, 0.7, -0.6, 0.2, 0.0, ink = a)),
        Figure.of(line(-0.4, -0.8, -0.4, 0.8), line(-0.4, -0.8, 0.5, -0.8), line(-0.4, -0.05, 0.25, -0.05), dot(0.5, 0.45, 0.15, b)),
    )

    private fun Random.ink() = Ink.entries[nextInt(3)]
    private fun Random.shape(): Figure = shapes(ink(), ink()).random(this)
    private fun Random.quarter() = nextInt(4) * 90

    private fun pictures(right: Figure, wrong: List<Figure>): List<Option> {
        val seen = hashSetOf(right.key)
        return listOf(Option(figure = right)) + wrong.filter { seen.add(it.key) }.take(3).map { Option(figure = it) }
    }

    /** A short line between neighbouring points of a 4 by 4 grid. */
    private data class Piece(val x1: Int, val y1: Int, val x2: Int, val y2: Int) {
        fun moved(dx: Int, dy: Int) = Piece(x1 + dx, y1 + dy, x2 + dx, y2 + dy)
    }
    private val grid: List<Piece> = buildList {
        for (x in 0..3) for (y in 0..3) {
            if (x < 3) add(Piece(x, y, x + 1, y))
            if (y < 3) add(Piece(x, y, x, y + 1))
            if (x < 3 && y < 3) { add(Piece(x, y, x + 1, y + 1)); add(Piece(x, y + 1, x + 1, y)) }
        }
    }
    private val hidden: List<Set<Piece>> = listOf(
        setOf(Piece(0, 0, 1, 0), Piece(1, 0, 1, 1), Piece(0, 0, 1, 1), Piece(1, 1, 2, 1)),
        setOf(Piece(0, 1, 1, 0), Piece(1, 0, 2, 1), Piece(0, 1, 1, 1), Piece(1, 1, 2, 1)),
        setOf(Piece(0, 1, 1, 0), Piece(1, 0, 2, 0), Piece(0, 1, 1, 1), Piece(1, 1, 2, 0)),
        setOf(Piece(0, 0, 1, 0), Piece(1, 0, 1, 1), Piece(0, 1, 1, 1), Piece(0, 0, 0, 1), Piece(0, 2, 1, 1)),
        setOf(Piece(0, 1, 1, 0), Piece(1, 0, 2, 1), Piece(1, 2, 2, 1), Piece(0, 1, 1, 2)),
        setOf(Piece(0, 0, 0, 1), Piece(0, 1, 0, 2), Piece(0, 2, 1, 2), Piece(0, 0, 1, 1), Piece(1, 1, 1, 2)),
    )
    private fun contains(big: Set<Piece>, small: Set<Piece>) = (-3..3).any { dx -> (-3..3).any { dy -> big.containsAll(small.map { it.moved(dx, dy) }) } }
    private fun draw(pieces: Set<Piece>) = Figure(pieces.map { line(it.x1 * 0.6 - 0.9, it.y1 * 0.6 - 0.9, it.x2 * 0.6 - 0.9, it.y2 * 0.6 - 0.9) })

    val all = listOf(
        gen("mirror", "Mirror image", "दर्पण प्रतिबिंब") { r ->
            val f = r.shape().turn(r.quarter())
            Draft(
                Words("A mirror stands to the right of this figure. Which is its mirror image?", "इस आकृति के दाईं ओर दर्पण रखा है। इसका दर्पण प्रतिबिंब कौन-सा है?"),
                pictures(f.mirror(), listOf(f, f.flip(), f.turn(90))),
                Words("In a mirror, left and right change places. Top and bottom stay the same.", "दर्पण में बायाँ और दायाँ आपस में बदल जाते हैं। ऊपर और नीचे वैसे ही रहते हैं।"), listOf(f),
            )
        },
        gen("water", "Water image", "जल प्रतिबिंब") { r ->
            val f = r.shape().turn(r.quarter())
            Draft(
                Words("This figure stands just above still water. Which is its image in the water?", "यह आकृति शांत पानी के ठीक ऊपर है। पानी में इसका प्रतिबिंब कौन-सा है?"),
                pictures(f.flip(), listOf(f.mirror(), f.turn(180), f)),
                Words("In water, top and bottom change places. Left and right stay the same.", "पानी में ऊपर और नीचे आपस में बदल जाते हैं। बायाँ और दायाँ वैसे ही रहते हैं।"), listOf(f),
            )
        },
        gen("series", "Figure series", "आकृति शृंखला") { r ->
            val f = r.shape().turn(r.nextInt(8) * 45); val step = listOf(45, 90, -45, -90).random(r); val right = f.turn(4 * step)
            Draft(
                Words("Which figure comes next?", "आगे कौन-सी आकृति आएगी?"),
                pictures(right, listOf(right.turn(step), right.mirror(), right.turn(-step))),
                if (step > 0) Words("The figure turns $step° clockwise each time.", "आकृति हर बार घड़ी की सुई की दिशा में $step° घूमती है।")
                else Words("The figure turns ${-step}° anticlockwise each time.", "आकृति हर बार घड़ी की सुई की उलटी दिशा में ${-step}° घूमती है।"),
                List(4) { f.turn(it * step) },
            )
        },
        gen("count", "Growing figures", "बढ़ती आकृतियाँ") { r ->
            val sides = r.nextInt(3, 6); val dots = r.nextInt(1, 4); val ink = r.ink(); val up = r.nextBoolean(); val size = listOf(0.75, 0.9).random(r)
            fun f(s: Int, d: Int) = Figure(listOf(Figure.polygon(s, size)) + ring(d, ink))
            // Dots either grow with the sides or shrink as the sides grow.
            fun dotsAt(i: Int) = if (up) dots + i else dots + 3 - i
            Draft(
                Words("Which figure comes next?", "आगे कौन-सी आकृति आएगी?"),
                pictures(f(sides + 3, dotsAt(3)), listOf(f(sides + 3, dotsAt(2)), f(sides + 2, dotsAt(3)), f(sides + 4, dotsAt(3)))),
                if (up) Words("Each time there is one more side and one more dot. Next: ${sides + 3} sides and ${dotsAt(3)} dots.", "हर बार एक भुजा और एक बिंदु बढ़ता है। आगे: ${sides + 3} भुजाएँ और ${dotsAt(3)} बिंदु।")
                else Words("Each time there is one more side and one dot fewer. Next: ${sides + 3} sides. Dots: ${dotsAt(3)}.", "हर बार एक भुजा बढ़ती है और एक बिंदु घटता है। आगे: ${sides + 3} भुजाएँ, बिंदु: ${dotsAt(3)}।"),
                List(3) { f(sides + it, dotsAt(it)) },
            )
        },
        gen("odd", "Odd figure out", "बेमेल आकृति") { r ->
            val f = r.shape(); val turns = (0..3).shuffled(r).map { it * 90 }
            Draft(
                Words("Three of these figures are the same figure, only turned. Which one is different?", "इनमें से तीन एक ही आकृति हैं, बस घुमाई हुई। कौन-सी अलग है?"),
                listOf(Option(figure = f.mirror().turn(turns[3]))) + (0..2).map { Option(figure = f.turn(turns[it])) },
                Words("The other three match when you turn them. This one is a mirror image, so turning never makes it match.",
                    "बाकी तीनों घुमाने पर एक जैसी हो जाती हैं। यह दर्पण प्रतिबिंब है, इसलिए घुमाने पर भी मेल नहीं खाती।"),
            )
        },
        gen("match", "Find the same figure", "समान आकृति") { r ->
            val a = r.ink(); val b = r.ink(); val i = r.nextInt(8); val t = r.quarter(); val f = shapes(a, b)[i].turn(t)
            val recoloured = shapes(Ink.entries[(a.ordinal + 1) % 3], Ink.entries[(b.ordinal + 1) % 3])[i].turn(t)
            Draft(
                Words("Which figure is exactly the same as this one?", "कौन-सी आकृति बिल्कुल इसके जैसी है?"),
                pictures(f, listOf(f.mirror(), recoloured, f.turn(180))),
                Words("Check the direction and the shading of each part. Only one figure matches in both.", "हर भाग की दिशा और रंग देखिए। केवल एक आकृति दोनों में मेल खाती है।"), listOf(f),
            )
        },
        gen("analogy", "Figure pairs", "आकृति संबंध") { r ->
            class Change(val words: Words, val apply: (Figure) -> Figure)
            val changes = listOf(
                Change(Words("turns a quarter turn clockwise", "घड़ी की दिशा में चौथाई चक्कर घूमती है")) { it.turn(90) },
                Change(Words("makes a half turn", "आधा चक्कर घूमती है")) { it.turn(180) },
                Change(Words("becomes its mirror image, left to right", "बाएँ से दाएँ पलट जाती है")) { it.mirror() },
                Change(Words("flips from top to bottom", "ऊपर से नीचे पलट जाती है")) { it.flip() },
            )
            val (one, two) = shapes(r.ink(), r.ink()).shuffled(r); val c = changes.random(r)
            Draft(
                Words("The first figure changes into the second. Change the third figure in the same way. What do you get?", "पहली आकृति बदलकर दूसरी बनती है। तीसरी आकृति को उसी तरह बदलिए। क्या मिलेगा?"),
                pictures(c.apply(two), changes.filter { it !== c }.map { it.apply(two) }),
                Words("The figure ${c.words.en}.", "आकृति ${c.words.hi}।"), listOf(one, c.apply(one), two),
            )
        },
        gen("pattern", "Complete the pattern", "पैटर्न पूरा करना") { r ->
            val tile = r.shape().turn(r.quarter())
            val frame = Figure.of(path(-1.0, -1.0, 1.0, -1.0, 1.0, 1.0, -1.0, 1.0), line(-1.0, 0.0, 1.0, 0.0), line(0.0, -1.0, 0.0, 1.0))
            val stem = frame + tile.at(-0.5, -0.5, 0.45) + tile.mirror().at(0.5, -0.5, 0.45) + tile.flip().at(-0.5, 0.5, 0.45)
            Draft(
                Words("One part of the pattern is missing (bottom right). Which part fits?", "पैटर्न का एक भाग (नीचे दाईं ओर) खाली है। कौन-सा भाग वहाँ ठीक बैठेगा?"),
                pictures(tile.turn(180), listOf(tile, tile.mirror(), tile.flip())),
                Words("The right side is the mirror image of the left side, so the missing part is the mirror image of the part on its left.",
                    "दायाँ हिस्सा बाएँ हिस्से का दर्पण प्रतिबिंब है, इसलिए खाली भाग अपने बाईं ओर वाले भाग का दर्पण प्रतिबिंब है।"), listOf(stem),
            )
        },
        gen("fold", "Folded paper", "मुड़ा हुआ कागज़") { r ->
            // Holes sit away from the middle row, so each wrong picture really looks different.
            val spots = (listOf(-0.75, -0.5, -0.25).flatMap { x -> listOf(-0.7, -0.35, 0.25, 0.55).map { y -> x to y } }).shuffled(r)
            val holes = Figure((if (r.nextBoolean()) spots.take(1) else listOf(spots[0], spots.first { it.second * spots[0].second > 0 && it != spots[0] })).map { (x, y) -> dot(x, y, 0.1, Ink.NONE) })
            val sheet = Figure.of(path(-0.95, -0.95, 0.95, -0.95, 0.95, 0.95, -0.95, 0.95))
            val half = Figure.of(path(-0.95, -0.95, 0.0, -0.95, 0.0, 0.95, -0.95, 0.95))
            Draft(
                Words("The right half of a paper is folded over the left half along the dotted line. Holes are cut through both layers. How does the paper look when it is opened?",
                    "कागज़ के दाएँ आधे भाग को बिंदीदार रेखा पर मोड़कर बाएँ भाग पर रखा गया। दोनों परतों में छेद किए गए। खोलने पर कागज़ कैसा दिखेगा?"),
                pictures(sheet + holes + holes.mirror(), listOf(sheet + holes, sheet + holes + holes.turn(180), sheet + holes + holes.flip())),
                Words("Each hole appears on both sides, at the same height and the same distance from the fold.", "हर छेद दोनों ओर दिखता है, उसी ऊँचाई पर और मोड़ से बराबर दूरी पर।"),
                listOf(sheet + Figure.of(line(0.0, -0.95, 0.0, 0.95, dashed = true)), half + holes),
            )
        },
        gen("hidden", "Hidden figure", "छिपी हुई आकृति") { r ->
            val small = hidden.random(r)
            fun fill(start: Set<Piece>): Set<Piece> = start + grid.filter { it !in start }.shuffled(r).take(14 - start.size)
            val spots = (0..3).flatMap { dx -> (0..3).map { dy -> small.map { it.moved(dx, dy) }.toSet() } }.filter { grid.containsAll(it) }
            val right = fill(spots.random(r)); val wrong = linkedSetOf<Set<Piece>>()
            while (wrong.size < 3) fill(emptySet()).let { if (!contains(it, small)) wrong.add(it) }
            Draft(
                Words("In which picture is this figure hidden? It is not turned.", "यह आकृति किस चित्र में छिपी है? इसे घुमाया नहीं गया है।"),
                pictures(draw(right), wrong.map(::draw)),
                Words("Pick one line of the figure, find it in each picture, then check whether all the other lines are there too.", "आकृति की एक रेखा चुनिए, उसे हर चित्र में ढूँढिए, फिर देखिए कि बाकी रेखाएँ भी वहाँ हैं या नहीं।"), listOf(draw(small)),
            )
        },
    )

    private fun ring(dots: Int, ink: Ink): List<Shape> =
        if (dots == 1) listOf(dot(0.0, 0.0, 0.09, ink)) else List(dots) { i -> val a = -PI / 2 + 2 * PI * i / dots; dot(0.32 * cos(a), 0.32 * sin(a), 0.09, ink) }
}
