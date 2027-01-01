package org.navgurukul.sainik.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.sainik.R

/**
 * Ella's design tokens (as in Word Power): one light look, purple and lilac on a pale green ground, ink for text.
 * Baloo 2 for letters, numbers and headings; Synonym for interface words. Devanagari falls back to the phone's own
 * Hindi font. No Material dialogs, toasts or ripples: controls sink a little when pressed.
 */
object Ella {
    val purple = Color(0xFF9347DD)
    val purpleDark = Color(0xFF7E3CBE)
    val lilac = Color(0xFFEDE2FA)
    val pink = Color(0xFFFF3181)
    val green = Color(0xFF68B506)
    val orange = Color(0xFFFF7A00)
    val ink = Color(0xFF262626)
    val bg = Color(0xFFF3F9EB)
    val white = Color(0xFFFFFFFF)
    val doneText = Color(0xFF3F7A00)
    val doneWash = Color(0xFFE7F4D6)
    val missText = Color(0xFFC4005A)
    val missWash = Color(0xFFFFE3EE)
    val lockedWash = Color(0xFFE6E8E0)
    val sun = Color(0xFFFFB81C)
    val sunWash = Color(0xFFFFF1C9)
    val blue = Color(0xFF5B7DEF)
    val blueWash = Color(0xFFE4ECFB)
    val orangeWash = Color(0xFFFFE9D4)
    val muted = ink.copy(alpha = 0.62f)
    val hairline = ink.copy(alpha = 0.08f)
    val edge = ink.copy(alpha = 0.12f)

    /** Each subject's colour and wash. */
    fun subject(code: String): Pair<Color, Color> = when (code) {
        "en" -> purple to lilac
        "hi" -> orange to orangeWash
        "ma" -> blue to blueWash
        else -> green to doneWash
    }
}

val Display = FontFamily(Font(R.font.baloo2_bold, FontWeight.Bold), Font(R.font.baloo2_extrabold, FontWeight.ExtraBold))
val Body = FontFamily(Font(R.font.synonym_medium, FontWeight.Medium), Font(R.font.synonym_semibold, FontWeight.SemiBold), Font(R.font.synonym_bold, FontWeight.Bold))

fun display(size: TextUnit, color: Color = Ella.ink, weight: FontWeight = FontWeight.ExtraBold) =
    TextStyle(fontFamily = Display, fontSize = size, fontWeight = weight, color = color, textAlign = TextAlign.Center)

fun sans(size: TextUnit = 16.sp, color: Color = Ella.ink, weight: FontWeight = FontWeight.Medium, align: TextAlign = TextAlign.Start) =
    TextStyle(fontFamily = Body, fontSize = size, fontWeight = weight, color = color, textAlign = align, lineHeight = size * 1.3f)

@Composable
fun T(text: String, style: TextStyle, modifier: Modifier = Modifier) = BasicText(text, modifier, style)

/** A control that sinks 2dp and dims a little while pressed, with no ripple. */
@Composable
fun Press(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Ella.white,
    shape: Shape = RoundedCornerShape(24.dp),
    border: Color? = Ella.hairline,
    borderWidth: Dp = 1.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, label = "press")
    Box(
        modifier
            .graphicsLayer { translationY = sink * 2.dp.toPx(); scaleX = 1f - sink * 0.02f; scaleY = 1f - sink * 0.02f }
            .clip(shape)
            .background(color, shape)
            .let { if (border != null) it.border(borderWidth, border, shape) else it }
            .clickable(source, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The one main action on a screen: a big purple pill. */
@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Ella.purple) {
    Press(onClick, modifier, color = color, shape = RoundedCornerShape(40.dp), border = null) {
        T(text, display(26.sp, Ella.white), Modifier.padding(horizontal = 32.dp, vertical = 14.dp))
    }
}

/** A quiet secondary button. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false) {
    Press(onClick, modifier, color = if (selected) Ella.lilac else Ella.white, shape = RoundedCornerShape(20.dp),
        border = if (selected) Ella.purple else Ella.edge, borderWidth = if (selected) 2.dp else 1.dp) {
        T(text, sans(17.sp, if (selected) Ella.purpleDark else Ella.ink, FontWeight.SemiBold, TextAlign.Center),
            Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
    }
}

/** English or Hindi, by the instruction language the parent picked. */
fun tr(lang: String, en: String, hi: String) = if (lang == "hi") hi else en
