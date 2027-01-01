package org.navgurukul.sainik.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import org.navgurukul.sainik.AppState
import org.navgurukul.sainik.Card
import org.navgurukul.sainik.R
import org.navgurukul.sainik.Screen
import org.navgurukul.sainik.ShareCard
import org.navgurukul.sainik.core.Exam
import org.navgurukul.sainik.core.Mock
import org.navgurukul.sainik.core.Score

@Composable
fun MockIntroScreen(app: AppState, exam: Exam) {
    val lang = app.lang
    Page(top = { Bar(exam.title.of(lang), lang, app::home) }, bottom = { MainButton(tr(lang, "Start the test", "परीक्षा शुरू करें"), { app.startMock(exam) }, Modifier.fillMaxWidth()) }) {
        Heading(tr(lang, "${exam.questions} questions, ${exam.minutes} minutes", "${exam.questions} प्रश्न, ${exam.minutes} मिनट"))
        exam.parts.forEach { p ->
            Row(Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(16.dp)).padding(14.dp)) {
                T(p.name.of(lang), sans(17.sp, weight = FontWeight.SemiBold), Modifier.weight(1f))
                T(tr(lang, "${p.count} questions, ${Score.show(p.count * p.marks)} marks", "${p.count} प्रश्न, ${Score.show(p.count * p.marks)} अंक"), sans(15.sp, Ella.muted))
            }
        }
        listOf(
            tr(lang, "Pick an option, then fill its circle. A filled circle can't be changed, so think first.", "विकल्प चुनिए, फिर उसका गोला भरिए। भरा हुआ गोला बदला नहीं जा सकता, इसलिए पहले सोचिए।"),
            tr(lang, "No marks are cut for a wrong answer, so don't leave any question blank.", "गलत उत्तर पर अंक नहीं कटते, इसलिए कोई प्रश्न खाली न छोड़ें।"),
            tr(lang, "You can do the questions in any order. Open the OMR sheet to jump to any question.", "प्रश्न किसी भी क्रम में कर सकते हैं। किसी भी प्रश्न पर जाने के लिए OMR शीट खोलिए।"),
            tr(lang, "If you leave the app, the clock stops and your answers are kept.", "ऐप बंद करने पर घड़ी रुक जाती है और आपके उत्तर सुरक्षित रहते हैं।"),
            tr(lang, "These are practice questions made by NavGurukul, not questions from past papers.", "ये नवगुरुकुल के बनाए अभ्यास प्रश्न हैं, पुराने पेपर के प्रश्न नहीं।"),
        ).forEach { T("•  $it", sans(17.sp)) }
    }
}

private fun clock(seconds: Int) = "%d:%02d:%02d".format(java.util.Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)

/** The part of the paper a question belongs to. */
private fun Mock.part(question: Int) = exam.parts.let { parts -> var end = 0; parts.first { end += it.count; question < end } }

@Composable
fun MockScreen(app: AppState) {
    val m = app.mock ?: return
    val lang = app.lang
    var sheet by rememberSaveable { mutableStateOf(false) }
    var ending by rememberSaveable { mutableStateOf(false) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        // Runs only while the test is on screen; counts real time, so a slow phone doesn't give extra minutes.
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = SystemClock.elapsedRealtime()
            while (true) {
                delay(500)
                val s = ((SystemClock.elapsedRealtime() - last) / 1000).toInt()
                if (s > 0) { last += s * 1000L; app.tick(s) }
            }
        }
    }
    BackHandler(sheet || ending) { if (ending) ending = false else sheet = false }

    if (ending) {
        val blank = m.filled.count { it < 0 }
        Page(bottom = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MainButton(tr(lang, "Go back to the test", "परीक्षा पर वापस जाएँ"), { ending = false }, Modifier.fillMaxWidth())
                QuietButton(tr(lang, "Finish and see my marks", "समाप्त करें और अंक देखें"), { app.finishMock() }, Modifier.fillMaxWidth())
            }
        }) {
            Heading(tr(lang, "Finish the test?", "परीक्षा समाप्त करें?"))
            T(if (blank == 0) tr(lang, "You have answered every question.", "आपने सभी प्रश्नों के उत्तर दे दिए हैं।")
              else tr(lang, "$blank still blank. A wrong answer costs nothing, so it's worth a guess.", "$blank प्रश्न अभी खाली हैं। गलत उत्तर पर अंक नहीं कटते, इसलिए अनुमान लगाना अच्छा है।"), sans(18.sp))
            T(tr(lang, "Time left: ${clock(m.secondsLeft)}", "समय बाकी: ${clock(m.secondsLeft)}"), sans(18.sp))
        }
        return
    }
    if (sheet) { OmrSheet(app, m, onBack = { sheet = false }, onEnd = { ending = true }); return }

    val q = app.bank.question(m.ids[m.at]) ?: return
    val ink = m.filled[m.at]
    key(m.at) {
        var chosen by rememberSaveable { mutableIntStateOf(-1) }
        Page(top = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    T(clock(m.secondsLeft), display(24.sp, if (m.secondsLeft < 600) Ella.missText else Ella.ink).copy(textAlign = TextAlign.Start), Modifier.weight(1f))
                    QuietButton(tr(lang, "OMR sheet", "OMR शीट"), { sheet = true })
                }
                T("${m.part(m.at).name.of(lang)}  ·  ${m.at + 1} / ${m.ids.size}", sans(15.sp, Ella.muted, FontWeight.SemiBold))
            }
        }, bottom = {
            val last = m.at == m.ids.lastIndex
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                QuietButton("←", { app.moveTo(m.at - 1) }, Modifier.semantics { contentDescription = tr(lang, "Previous question", "पिछला प्रश्न") })
                Box(Modifier.weight(1f)) {
                    if (ink < 0 && chosen >= 0) MainButton(tr(lang, "Fill circle ${letters[chosen]}", "गोला ${letters[chosen]} भरें"), { app.fill(chosen) }, Modifier.fillMaxWidth())
                    else if (last) QuietButton(tr(lang, "Finish", "समाप्त"), { ending = true }, Modifier.fillMaxWidth())
                    else QuietButton(if (ink < 0) tr(lang, "Skip for now", "अभी छोड़ें") else tr(lang, "Next", "आगे"), { app.moveTo(m.at + 1) }, Modifier.fillMaxWidth())
                }
                if (!last) QuietButton("→", { app.moveTo(m.at + 1) }, Modifier.semantics { contentDescription = tr(lang, "Next question", "अगला प्रश्न") })
            }
        }) {
            Asked(q, if (q.section == org.navgurukul.sainik.core.Section.LANGUAGE) m.lang else lang)
            Options(q, lang, ink < 0, { i -> if (i == ink) Mark.FILLED else if (ink < 0 && i == chosen) Mark.CHOSEN else Mark.NONE }) { chosen = it }
            if (ink >= 0) Note(tr(lang, "Circle ${letters[ink]} is filled on your OMR sheet.", "आपकी OMR शीट पर गोला ${letters[ink]} भर दिया गया है।"))
        }
    }
}

/** The answer sheet: a row of four circles for each question. Tap a row to go to that question. */
@Composable
private fun OmrSheet(app: AppState, m: Mock, onBack: () -> Unit, onEnd: () -> Unit) {
    val lang = app.lang
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (m.at - 3).coerceAtLeast(0))
    Box(Modifier.fillMaxSize().background(Ella.bg), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().widthIn(max = 640.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Bar(tr(lang, "OMR sheet", "OMR शीट"), lang, onBack) { T(clock(m.secondsLeft), display(20.sp)) }
            Note(tr(lang, "${m.filled.count { it >= 0 }} of ${m.ids.size} filled. Tap a row to go to that question.", "${m.ids.size} में से ${m.filled.count { it >= 0 }} भरे। किसी प्रश्न पर जाने के लिए उसकी पंक्ति दबाएँ।"))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().background(Ella.white, RoundedCornerShape(20.dp)), state = list) {
                items(m.ids.size) { i ->
                    if (i == 0 || m.part(i) != m.part(i - 1)) T(m.part(i).name.of(lang), sans(16.sp, Ella.purpleDark, FontWeight.Bold), Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp))
                    val says = if (m.filled[i] < 0) tr(lang, "blank", "खाली") else letters[m.filled[i]]
                    Press({ app.moveTo(i); onBack() }, Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = "${i + 1}, $says" },
                        color = if (i == m.at) Ella.lilac else Ella.white, shape = RoundedCornerShape(0.dp), border = null) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            T("${i + 1}", sans(17.sp, weight = FontWeight.Bold), Modifier.width(44.dp))
                            letters.forEachIndexed { k, l ->
                                val on = m.filled[i] == k
                                Box(Modifier.size(32.dp).background(if (on) Ella.ink else Ella.white, CircleShape).border(1.5.dp, Ella.ink, CircleShape), contentAlignment = Alignment.Center) {
                                    T(l, sans(14.sp, if (on) Ella.white else Ella.ink, FontWeight.SemiBold, TextAlign.Center))
                                }
                            }
                        }
                    }
                }
            }
            QuietButton(tr(lang, "Finish the test", "परीक्षा समाप्त करें"), onEnd, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ResultScreen(app: AppState) {
    val (m, s) = app.finished ?: return
    val lang = app.lang; val ctx = LocalContext.current; val name = stringResource(R.string.app_name)
    val total = "${Score.show(s.marks)} / ${Score.show(s.exam.marks)}"
    Page(top = { Bar(tr(lang, "Your marks", "आपके अंक"), lang, app::home) }, bottom = { MainButton(tr(lang, "See the answers", "उत्तर देखें"), { app.go(Screen.Review(m)) }, Modifier.fillMaxWidth()) }) {
        T(total, display(46.sp, Ella.purple), Modifier.fillMaxWidth())
        s.parts.forEach { p ->
            Column(Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(16.dp)).padding(14.dp)) {
                Row {
                    T(p.part.name.of(lang), sans(17.sp, weight = FontWeight.SemiBold), Modifier.weight(1f))
                    T("${Score.show(p.marks)} / ${Score.show(p.outOf)}", sans(17.sp, weight = FontWeight.Bold))
                }
                T(tr(lang, "${p.right} right, ${p.wrong} wrong, ${p.blank} blank", "${p.right} सही, ${p.wrong} गलत, ${p.blank} खाली"), sans(15.sp, Ella.muted))
            }
        }
        val rule = if (s.exam == Exam.SAINIK) tr(lang, "25% in each section and 40% overall", "हर खंड में 25% और कुल 40%")
            else tr(lang, "14 marks in mental ability and environmental studies together, 7 in arithmetic and 7 in language", "मानसिक योग्यता और पर्यावरण अध्ययन में मिलाकर 14, अंकगणित में 7 और भाषा में 7 अंक")
        T(if (s.reachesMinimum) tr(lang, "You reached the minimum marks in the 2027 rules ($rule). Seats go to the highest marks, so keep improving.", "आपने 2027 के नियमों के न्यूनतम अंक पा लिए ($rule)। सीट सबसे ज़्यादा अंकों पर मिलती है, इसलिए अभ्यास जारी रखें।")
          else tr(lang, "The 2027 rules ask for at least $rule. Today's ten questions will now lean on what was hard here.", "2027 के नियमों में कम से कम इतने अंक चाहिए: $rule। अब रोज़ के दस प्रश्नों में वही ज़्यादा होगा जो यहाँ कठिन लगा।"), sans(17.sp))
        if (s.exam == Exam.SAINIK) Note(tr(lang, "For SC and ST children, Sainik Schools don't apply this minimum; new Sainik Schools do.", "SC और ST बच्चों के लिए सैनिक स्कूलों में यह न्यूनतम लागू नहीं है; नए सैनिक स्कूलों में लागू है।"))
        QuietButton(tr(lang, "Share my marks", "अपने अंक शेयर करें"), {
            ShareCard.share(ctx, Card(tr(lang, "${s.exam.title.en} practice test", "${s.exam.title.hi} अभ्यास परीक्षा"),
                listOf(total) + s.parts.map { "${it.part.name.of(lang)}: ${Score.show(it.marks)} / ${Score.show(it.outOf)}" }, name),
                tr(lang, "I took a full practice test. Try it too!", "मैंने पूरी अभ्यास परीक्षा दी। आप भी दीजिए!"), lang)
        }, Modifier.fillMaxWidth())
    }
}

@Composable
fun ReviewScreen(app: AppState, m: Mock) {
    val lang = app.lang
    val missed = remember(m) { m.ids.indices.filter { m.filled[it] != app.bank.question(m.ids[it])?.answer } }
    var at by rememberSaveable { mutableIntStateOf(0) }
    val back = { app.go(Screen.Result) }
    if (missed.isEmpty()) return Page(top = { Bar(tr(lang, "Answers", "उत्तर"), lang, back) }) { Heading(tr(lang, "Every answer was right!", "सभी उत्तर सही थे!")) }
    val i = missed[at]; val q = app.bank.question(m.ids[i]) ?: return
    key(i) {
        Page(top = { Bar(tr(lang, "To learn from: ${at + 1} of ${missed.size}", "इनसे सीखें: ${at + 1} / ${missed.size}"), lang, back) }, bottom = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (at > 0) QuietButton(tr(lang, "Previous", "पिछला"), { at-- }, Modifier.weight(1f))
                if (at < missed.lastIndex) MainButton(tr(lang, "Next", "आगे"), { at++ }, Modifier.weight(1f)) else MainButton(tr(lang, "Done", "हो गया"), back, Modifier.weight(1f))
            }
        }) {
            Asked(q, lang)
            if (m.filled[i] < 0) Note(tr(lang, "You left this one blank.", "आपने इसे खाली छोड़ा था।"))
            Options(q, lang, false, { k -> if (k == q.answer) Mark.RIGHT else if (k == m.filled[i]) Mark.WRONG else Mark.NONE }) {}
            T(q.why.of(lang), sans(17.sp), Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(20.dp)).padding(16.dp))
        }
    }
}
