package org.navgurukul.sainik.core

import kotlin.math.abs

/** An exact fraction in lowest terms, so answers never suffer from rounding. */
class Frac private constructor(val n: Long, val d: Long) : Comparable<Frac> {
    operator fun plus(o: Frac) = of(n * o.d + o.n * d, d * o.d)
    operator fun minus(o: Frac) = of(n * o.d - o.n * d, d * o.d)
    operator fun times(o: Frac) = of(n * o.n, d * o.d)
    operator fun div(o: Frac) = of(n * o.d, d * o.n)
    override fun compareTo(other: Frac) = (n * other.d).compareTo(other.n * d)
    override fun equals(other: Any?) = other is Frac && n == other.n && d == other.d
    override fun hashCode() = 31 * n.hashCode() + d.hashCode()

    /** Whole numbers with Indian commas, otherwise a fraction: 1,25,000 or 3/4. */
    override fun toString() = if (d == 1L) indian(n) else "$n/$d"

    /** As a decimal: 12.5. Only for fractions that end. */
    fun decimal(): String = java.math.BigDecimal(n).divide(java.math.BigDecimal(d)).stripTrailingZeros().toPlainString()

    companion object {
        fun of(n: Long, d: Long = 1): Frac {
            require(d != 0L) { "division by zero" }
            val g = gcd(abs(n), abs(d)).coerceAtLeast(1) * (if (d < 0) -1 else 1)
            return Frac(n / g, d / g)
        }
        fun of(n: Int, d: Int = 1) = of(n.toLong(), d.toLong())
    }
}

tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
fun gcd(a: Int, b: Int): Int = gcd(a.toLong(), b.toLong()).toInt()
fun lcm(a: Int, b: Int): Int = a / gcd(a, b) * b

/** 1234567 as 12,34,567. */
fun indian(n: Long): String {
    val s = abs(n).toString()
    val head = s.dropLast(3)
    val grouped = if (head.isEmpty()) s else head.reversed().chunked(2).joinToString(",").reversed() + "," + s.takeLast(3)
    return if (n < 0) "−$grouped" else grouped
}
fun indian(n: Int) = indian(n.toLong())
