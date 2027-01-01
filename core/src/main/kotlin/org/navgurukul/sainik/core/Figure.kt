package org.navgurukul.sainik.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class P(val x: Double, val y: Double)

enum class Ink { NONE, GREY, SOLID }

/** A shape in a picture. Pictures use a square from -1 to 1, with y going down, as on a screen. */
sealed interface Shape {
    data class Path(val points: List<P>, val closed: Boolean = true, val ink: Ink = Ink.NONE, val dashed: Boolean = false) : Shape
    data class Dot(val at: P, val r: Double, val ink: Ink = Ink.SOLID) : Shape
}

/** A picture made of shapes, which can be turned, mirrored and compared. */
data class Figure(val shapes: List<Shape>) {
    /** The same for any two pictures that look the same, whatever order their lines were drawn in. */
    val key: String by lazy {
        shapes.map { s ->
            when (s) {
                is Shape.Dot -> "dot ${spot(s.at)} ${n(s.r)} ${s.ink}"
                is Shape.Path -> {
                    val lines = s.points.zipWithNext() + if (s.closed) listOf(s.points.last() to s.points.first()) else emptyList()
                    "path ${lines.map { (a, b) -> listOf(spot(a), spot(b)).sorted().joinToString("-") }.sorted()} ${s.ink} ${s.dashed}"
                }
            }
        }.sorted().joinToString("|")
    }

    private fun map(size: Double = 1.0, f: (P) -> P) = Figure(shapes.map { s ->
        when (s) {
            is Shape.Dot -> s.copy(at = f(s.at), r = s.r * size)
            is Shape.Path -> s.copy(points = s.points.map(f))
        }
    })

    /** Turned clockwise, as seen on the screen. */
    fun turn(degrees: Int): Figure {
        val a = degrees * PI / 180; val c = cos(a); val s = sin(a)
        return map { P(it.x * c - it.y * s, it.x * s + it.y * c) }
    }
    /** Left and right change places. */
    fun mirror() = map { P(-it.x, it.y) }
    /** Top and bottom change places. */
    fun flip() = map { P(it.x, -it.y) }
    /** Made smaller or bigger, then moved. */
    fun at(x: Double, y: Double, size: Double = 1.0) = map(size) { P(it.x * size + x, it.y * size + y) }
    operator fun plus(o: Figure) = Figure(shapes + o.shapes)

    companion object {
        // Rounded, because turning a picture leaves tiny differences that nobody can see.
        private fun n(v: Double) = (v * 100).roundToInt()
        private fun spot(p: P) = "${n(p.x) + 1000},${n(p.y) + 1000}"

        fun of(vararg s: Shape) = Figure(s.toList())
        fun path(vararg xy: Double, closed: Boolean = true, ink: Ink = Ink.NONE, dashed: Boolean = false) =
            Shape.Path(xy.toList().chunked(2) { P(it[0], it[1]) }, closed, ink, dashed)
        fun line(x1: Double, y1: Double, x2: Double, y2: Double, dashed: Boolean = false) = path(x1, y1, x2, y2, closed = false, dashed = dashed)
        fun dot(x: Double, y: Double, r: Double, ink: Ink = Ink.SOLID) = Shape.Dot(P(x, y), r, ink)
        fun polygon(sides: Int, r: Double) = Shape.Path(List(sides) { i -> val a = -PI / 2 + 2 * PI * i / sides; P(r * cos(a), r * sin(a)) })
    }
}
