package org.navgurukul.sainik.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.sainik.core.Figure
import org.navgurukul.sainik.core.Ink
import org.navgurukul.sainik.core.Option
import org.navgurukul.sainik.core.Question
import org.navgurukul.sainik.core.Shape

val letters = listOf("A", "B", "C", "D")

/** Draws a figure: a square from -1 to 1 with a little room around it. */
@Composable
fun Drawing(figure: Figure, modifier: Modifier = Modifier) = Canvas(modifier.aspectRatio(1f)) {
    val unit = size.minDimension / 2.3f
    fun at(x: Double, y: Double) = Offset(center.x + x.toFloat() * unit, center.y + y.toFloat() * unit)
    val width = maxOf(2.dp.toPx(), unit * 0.04f)
    fun fill(ink: Ink) = when (ink) { Ink.SOLID -> Ella.ink; Ink.GREY -> Color(0xFFB5B8AE); Ink.NONE -> null }
    for (s in figure.shapes) when (s) {
        is Shape.Dot -> {
            fill(s.ink)?.let { drawCircle(it, s.r.toFloat() * unit, at(s.at.x, s.at.y)) }
            drawCircle(Ella.ink, s.r.toFloat() * unit, at(s.at.x, s.at.y), style = Stroke(width))
        }
        is Shape.Path -> {
            val p = Path()
            s.points.forEachIndexed { i, pt -> at(pt.x, pt.y).let { if (i == 0) p.moveTo(it.x, it.y) else p.lineTo(it.x, it.y) } }
            if (s.closed) p.close()
            fill(s.ink)?.let { drawPath(p, it) }
            val dash = if (s.dashed) PathEffect.dashPathEffect(floatArrayOf(width * 3, width * 3)) else null
            drawPath(p, Ella.ink, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
        }
    }
}

/** The question itself: the passage if there is one, the words, and the drawings. */
@Composable
fun Asked(q: Question, lang: String) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    q.passage?.let {
        Box(Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(20.dp)).border(1.dp, Ella.hairline, RoundedCornerShape(20.dp)).padding(16.dp)) {
            T(it.of(lang), sans(17.sp))
        }
    }
    T(q.ask.of(lang), sans(20.sp, weight = FontWeight.SemiBold))
    if (q.figures.isNotEmpty()) {
        // A row of figures ends in "?" when the next one is asked for.
        val series = q.topic in setOf("fi.series", "fi.count", "fi.analogy")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            q.figures.forEach { f -> Tile(Modifier.weight(1f, fill = false).widthIn(max = if (q.figures.size == 1) 170.dp else 120.dp)) { Drawing(f) } }
            if (series) Tile(Modifier.weight(1f, fill = false).widthIn(max = 120.dp)) {
                Box(Modifier.aspectRatio(1f), contentAlignment = Alignment.Center) { T("?", display(30.sp, Ella.purple)) }
            }
        }
    }
}

@Composable
private fun Tile(modifier: Modifier, content: @Composable () -> Unit) =
    Box(modifier.background(Ella.white, RoundedCornerShape(14.dp)).border(1.dp, Ella.edge, RoundedCornerShape(14.dp)).padding(4.dp)) { content() }

enum class Mark { NONE, CHOSEN, FILLED, RIGHT, WRONG }

/** The four options: a list for words, two by two for drawings. */
@Composable
fun Options(q: Question, lang: String, enabled: Boolean, mark: (Int) -> Mark, onPick: (Int) -> Unit) {
    if (q.options[0].figure == null) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        q.options.forEachIndexed { i, o -> Choice(i, o, lang, enabled, mark(i), Modifier.fillMaxWidth(), onPick) }
    } else Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in 0..1) Row(Modifier.widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in row * 2..row * 2 + 1) Choice(i, q.options[i], lang, enabled, mark(i), Modifier.weight(1f), onPick)
        }
    }
}

@Composable
private fun Choice(i: Int, o: Option, lang: String, enabled: Boolean, mark: Mark, modifier: Modifier, onPick: (Int) -> Unit) {
    val (wash, edge) = when (mark) {
        Mark.NONE -> Ella.white to Ella.edge
        Mark.CHOSEN -> Ella.lilac to Ella.purple
        Mark.FILLED -> Ella.white to Ella.ink
        Mark.RIGHT -> Ella.doneWash to Ella.green
        Mark.WRONG -> Ella.missWash to Ella.pink
    }
    val says = when (mark) { Mark.RIGHT -> tr(lang, ", right answer", ", सही उत्तर"); Mark.WRONG -> tr(lang, ", wrong", ", गलत"); else -> "" }
    Press({ onPick(i) }, modifier.semantics { contentDescription = "${letters[i]}. ${o.words?.of(lang) ?: tr(lang, "figure", "आकृति")}$says" },
        color = wash, shape = RoundedCornerShape(18.dp), border = edge, borderWidth = if (mark == Mark.NONE) 1.dp else 2.dp, enabled = enabled) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).background(if (mark == Mark.NONE) Ella.bg else edge, CircleShape), contentAlignment = Alignment.Center) {
                // The tick and cross carry the result too, so it never depends on colour alone.
                val sign = when (mark) { Mark.RIGHT -> "✓"; Mark.WRONG -> "✕"; else -> letters[i] }
                T(sign, sans(15.sp, if (mark == Mark.NONE) Ella.ink else Ella.white, FontWeight.Bold, TextAlign.Center))
            }
            o.words?.let { T(it.of(lang), sans(18.sp, weight = FontWeight.SemiBold), Modifier.weight(1f)) }
            o.figure?.let { Drawing(it, Modifier.weight(1f)) }
        }
    }
}
