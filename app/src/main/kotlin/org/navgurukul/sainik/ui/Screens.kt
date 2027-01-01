package org.navgurukul.sainik.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.sainik.AppState
import org.navgurukul.sainik.Card
import org.navgurukul.sainik.Leave
import org.navgurukul.sainik.R
import org.navgurukul.sainik.Screen
import org.navgurukul.sainik.ShareCard
import org.navgurukul.sainik.core.Dates
import org.navgurukul.sainik.core.Exam
import org.navgurukul.sainik.core.Generators
import org.navgurukul.sainik.core.Question
import org.navgurukul.sainik.core.Score
import org.navgurukul.sainik.core.NumberWords

private const val PRIVACY_POLICY = "https://navgurukul.notion.site/Sainik-School-Navodaya-Prep-Privacy-Policy-437a93c7c3918158bedbc37a55ac2274"

@Composable
fun Root(app: AppState) {
    val s = app.screen
    BackHandler(s != Screen.Home && s != Screen.Language) {
        when (s) {
            is Screen.Practice -> app.go(Screen.Topics)
            is Screen.Review -> app.go(Screen.Result)
            Screen.Gate -> app.closeGate()
            else -> { app.saveMock(); app.home() }
        }
    }
    // A fresh scroll position for each screen, except the long topic list, which keeps its place.
    val topicsScroll = rememberScrollState()
    key(s) {
        when (s) {
            Screen.Language -> LanguageScreen(app)
            Screen.Home -> HomeScreen(app)
            Screen.Daily -> DailyScreen(app)
            Screen.Topics -> TopicsScreen(app, topicsScroll)
            is Screen.Practice -> PracticeScreen(app, s.topic)
            is Screen.MockIntro -> MockIntroScreen(app, s.exam)
            Screen.MockRun -> MockScreen(app)
            Screen.Result -> ResultScreen(app)
            is Screen.Review -> ReviewScreen(app, s.mock)
            Screen.More -> MoreAppsScreen(app)
            Screen.Gate -> GateScreen(app)
        }
    }
}

/** A scrolling page with an optional bar on top and main action fixed at the bottom. [tabs] is the tab bar, which reaches the screen's edge. */
@Composable
fun Page(top: (@Composable () -> Unit)? = null, bottom: (@Composable () -> Unit)? = null, tabs: (@Composable () -> Unit)? = null, scroll: ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().background(Ella.bg), horizontalAlignment = Alignment.CenterHorizontally) {
        val edges = if (tabs == null) Modifier.safeDrawingPadding() else Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        Column(Modifier.weight(1f).fillMaxWidth().then(edges).widthIn(max = 640.dp)) {
            top?.let { Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) { it() } }
            Column(Modifier.weight(1f).verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
            bottom?.let { Box(Modifier.fillMaxWidth().padding(16.dp, 8.dp), contentAlignment = Alignment.Center) { it() } }
        }
        tabs?.invoke()
    }

@Composable
fun Bar(title: String, lang: String, onBack: () -> Unit, end: (@Composable () -> Unit)? = null) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        QuietButton(tr(lang, "Back", "वापस"), onBack)
        T(title, sans(18.sp, weight = FontWeight.Bold), Modifier.weight(1f))
        end?.invoke()
    }

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(24.dp)).border(1.dp, Ella.hairline, RoundedCornerShape(24.dp)).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
)

@Composable
fun Heading(text: String) = T(text, display(24.sp).copy(textAlign = TextAlign.Start))

@Composable
fun Note(text: String) = T(text, sans(15.sp, Ella.muted))

@Composable
private fun LanguageScreen(app: AppState) = Page {
    Box(Modifier.height(60.dp))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        T(stringResource(R.string.app_name), display(32.sp, Ella.purpleDark))
        T("आप किस भाषा में परीक्षा देंगे?\nWhich language will you take the exam in?", sans(19.sp, align = TextAlign.Center))
        MainButton("हिंदी", { app.language("hi") }, Modifier.fillMaxWidth())
        MainButton("English", { app.language("en") }, Modifier.fillMaxWidth())
        Note("आप इसे बाद में बदल सकते हैं। You can change it later.")
    }
}

@Composable
private fun HomeScreen(app: AppState) {
    val lang = app.lang; val day = app.today(); val exam = app.exam
    Page(top = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T(stringResource(R.string.app_name), display(22.sp, Ella.purpleDark).copy(textAlign = TextAlign.Start), Modifier.weight(1f))
            QuietButton(if (lang == "hi") "English" else "हिंदी", { app.language(if (lang == "hi") "en" else "hi") })
        }
    }, tabs = { TabBar(app) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Exam.entries.forEach { e -> QuietButton(e.title.of(lang), { app.chooseExam(e) }, Modifier.weight(1f), selected = e == exam) }
        }
        if (exam == Exam.SAINIK) Dates.daysLeft(day)?.let { left ->
            Column(Modifier.fillMaxWidth().background(Ella.purple, RoundedCornerShape(24.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T(if (left == 0) tr(lang, "The exam is today. All the best!", "परीक्षा आज है। शुभकामनाएँ!") else if (left == 1) tr(lang, "1 day to go", "1 दिन बाकी") else tr(lang, "$left days to go", "$left दिन बाकी"), display(32.sp, Ella.white))
                T(tr(lang, "Class 6 exam: Sunday, 31 January 2027, 2:00 pm", "कक्षा 6 की परीक्षा: रविवार, 31 जनवरी 2027, दोपहर 2:00 बजे"), sans(15.sp, Ella.white, align = TextAlign.Center))
            }
        }
        Panel {
            val set = app.todaysSet(); val streak = app.progress.streak(day)
            Heading(tr(lang, "Today's 10 questions", "आज के 10 प्रश्न"))
            if (streak > 0) T(if (streak == 1) tr(lang, "1 day done", "1 दिन पूरा") else tr(lang, "$streak days in a row", "लगातार $streak दिन"), sans(17.sp, Ella.doneText, FontWeight.Bold))
            if (set?.finished == true) {
                Note(tr(lang, "Done for today: ${right(app, set)} of 10 right. Come back tomorrow for the next ten.", "आज का काम पूरा: 10 में से ${right(app, set)} सही। अगले दस कल मिलेंगे।"))
                QuietButton(tr(lang, "See today's score", "आज का स्कोर देखें"), { app.startDaily() })
            } else {
                Note(tr(lang, "A little every day, picked from what you need most.", "रोज़ थोड़ा-थोड़ा, वही जो आपके लिए सबसे ज़रूरी है।"))
                MainButton(if (set != null && set.answers.isNotEmpty()) tr(lang, "Continue", "जारी रखें") else tr(lang, "Start", "शुरू करें"), { app.startDaily() }, Modifier.fillMaxWidth())
            }
        }
        Panel {
            Heading(tr(lang, "Full test with OMR sheet", "OMR शीट के साथ पूरी परीक्षा"))
            val m = app.mock
            if (m != null) {
                Note(tr(lang, "${m.exam.title.en}: ${m.filled.count { it >= 0 }} of ${m.ids.size} answered, ${m.secondsLeft / 60} minutes left.", "${m.exam.title.hi}: ${m.ids.size} में से ${m.filled.count { it >= 0 }} के उत्तर दिए, ${m.secondsLeft / 60} मिनट बाकी।"))
                QuietButton(tr(lang, "Continue the test", "परीक्षा जारी रखें"), { app.resumeMock() }, Modifier.fillMaxWidth())
            } else {
                Note(tr(lang, "${exam.questions} questions in ${exam.minutes} minutes, like the real paper.", "असली पेपर की तरह ${exam.minutes} मिनट में ${exam.questions} प्रश्न।"))
                app.progress.best[exam]?.let { best ->
                    val marks = "${Score.show(best)} / ${Score.show(exam.marks)}"
                    T(tr(lang, "Your best: $marks", "अब तक का सबसे अच्छा: $marks"), sans(17.sp, Ella.doneText, FontWeight.Bold))
                }
                QuietButton(tr(lang, "Take a full test", "पूरी परीक्षा दें"), { app.go(Screen.MockIntro(exam)) }, Modifier.fillMaxWidth())
            }
        }
        Panel {
            Heading(tr(lang, "Practise by topic", "विषय चुनकर अभ्यास"))
            QuietButton(tr(lang, "Choose a topic", "विषय चुनें"), { app.go(Screen.Topics) }, Modifier.fillMaxWidth())
        }
        if (app.rateAsk.shouldAsk) RateCard(lang, app)
        Note(tr(lang,
            "Made by NavGurukul, a non-profit. This is not an official app of NTA, Sainik Schools Society or Navodaya Vidyalaya Samiti. Exam details come from the official 2027 documents on their websites: exams.nta.nic.in and navodaya.gov.in. Please check there for changes.",
            "यह ऐप गैर-लाभकारी संस्था नवगुरुकुल ने बनाया है। यह NTA, सैनिक स्कूल सोसाइटी या नवोदय विद्यालय समिति का आधिकारिक ऐप नहीं है। परीक्षा की जानकारी 2027 के आधिकारिक दस्तावेज़ों से ली गई है। बदलाव के लिए exams.nta.nic.in और navodaya.gov.in देखें।"))
        val links = LocalUriHandler.current
        // Opens the phone's browser; a phone without one does nothing.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(tr(lang, "Our website", "हमारी वेबसाइट"), { app.openGate(Leave.Website) }, Modifier.weight(1f))
            QuietButton(tr(lang, "Privacy policy", "गोपनीयता नीति"), { runCatching { links.openUri(PRIVACY_POLICY) } }, Modifier.weight(1f))
        }
    }
}

/** A quiet ask for a Play rating, written for the grown-up, shown only after the app has helped a few times (see core RateAsk). */
@Composable
private fun RateCard(lang: String, app: AppState) {
    Panel {
        Heading(tr(lang, "For parents and teachers", "माता-पिता और शिक्षकों के लिए"))
        Note(tr(lang, "If this app helps your child, a rating on Google Play helps other families find it.", "अगर यह ऐप आपके बच्चे के काम आ रहा है, तो Google Play पर रेटिंग दें। इससे दूसरे परिवार भी इसे ढूँढ पाएँगे।"))
        MainButton(tr(lang, "Rate on Play", "Play पर रेटिंग दें"), { app.openGate(Leave.Rate) }, Modifier.fillMaxWidth())
        QuietButton(tr(lang, "Not now", "अभी नहीं"), app::rateLater, Modifier.fillMaxWidth())
    }
}

/** The grown-ups' gate (core Gate): three numbers named in words, tapped in order. Passing it opens Play or the website (see Leave). */
@Composable
private fun GateScreen(app: AppState) {
    val lang = app.lang; val ctx = LocalContext.current
    app.gateTaps
    val g = app.gate
    Page(top = { Bar(tr(lang, "For grown-ups", "बड़ों के लिए"), lang, app::closeGate) }) {
        val (a, b, c) = g.asked
        T(tr(lang, "Tap ${NumberWords.en(a)}, ${NumberWords.en(b)}, then ${NumberWords.en(c)}", "पहले ${NumberWords.hi(a)}, फिर ${NumberWords.hi(b)}, फिर ${NumberWords.hi(c)} दबाइए"),
            sans(20.sp, align = TextAlign.Center), Modifier.fillMaxWidth())
        for (row in g.choices.chunked(3)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            for (n in row) QuietButton("$n", { app.tapGate(n)?.go(ctx) }, Modifier.weight(1f))
        }
    }
}

private fun right(app: AppState, set: org.navgurukul.sainik.core.Progress.Daily) = set.ids.indices.count { i -> set.answers.getOrNull(i) == app.bank.question(set.ids[i])?.answer }

/** A practice question: pick, see at once whether it's right and why, then go on. */
@Composable
private fun Answering(app: AppState, q: Question, title: String, next: String, onBack: () -> Unit, onNext: () -> Unit) {
    val lang = app.lang; val done = app.picked >= 0
    key(q.id) {
        val scroll = rememberScrollState()
        // The explanation sits under the options, so nothing moves under the finger; a long page scrolls down to it.
        LaunchedEffect(done, scroll.maxValue) { if (done) scroll.animateScrollTo(scroll.maxValue) }
        Page(top = { Bar(title, lang, onBack) }, bottom = { if (done) MainButton(next, onNext, Modifier.fillMaxWidth()) }, scroll = scroll) {
            Asked(q, lang)
            Options(q, lang, !done, { i -> if (!done) Mark.NONE else if (i == q.answer) Mark.RIGHT else if (i == app.picked) Mark.WRONG else Mark.NONE }, app::pick)
            if (done) Column(
                Modifier.fillMaxWidth().background(if (app.picked == q.answer) Ella.doneWash else Ella.missWash, RoundedCornerShape(20.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (app.picked == q.answer) T(tr(lang, "Right!", "सही!"), sans(19.sp, Ella.doneText, FontWeight.Bold))
                else T(tr(lang, "Not this time. The answer is ${letters[q.answer]}.", "इस बार नहीं। सही उत्तर ${letters[q.answer]} है।"), sans(19.sp, Ella.missText, FontWeight.Bold))
                T(q.why.of(lang), sans(17.sp))
            }
        }
    }
}

@Composable
private fun DailyScreen(app: AppState) {
    val lang = app.lang; val set = app.progress.today[app.exam] ?: return; val q = app.question; val ctx = LocalContext.current
    if (q != null) {
        val number = set.answers.size + if (app.picked >= 0) 0 else 1
        Answering(app, q, tr(lang, "Question $number of ${set.ids.size}", "प्रश्न $number / ${set.ids.size}"),
            if (set.finished) tr(lang, "See my score", "मेरा स्कोर देखें") else tr(lang, "Next", "आगे"), app::home, app::nextDaily)
        return
    }
    val score = right(app, set); val streak = app.progress.streak(app.today()); val name = stringResource(R.string.app_name)
    val days = if (streak == 1) tr(lang, "1 day done", "1 दिन पूरा") else tr(lang, "$streak days in a row", "लगातार $streak दिन")
    Page(top = { Bar(tr(lang, "Today's 10 questions", "आज के 10 प्रश्न"), lang, app::home) }, bottom = { MainButton(tr(lang, "Done", "हो गया"), app::home, Modifier.fillMaxWidth()) }) {
        Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("$score / ${set.ids.size}", display(64.sp, Ella.purple))
            T(days, display(26.sp, Ella.doneText))
            T(tr(lang, "Tomorrow's ten will lean on what was hard today.", "कल के दस प्रश्नों में वही ज़्यादा होगा जो आज कठिन लगा।"), sans(17.sp, Ella.muted, align = TextAlign.Center))
            QuietButton(tr(lang, "Share my score", "अपना स्कोर शेयर करें"), {
                ShareCard.share(ctx, Card(tr(lang, "Today's 10 questions", "आज के 10 प्रश्न"), listOf("$score / ${set.ids.size}", days), name),
                    tr(lang, "I practise for the ${set.exam.title.en} exam every day. Join me!", "मैं रोज़ ${set.exam.title.hi} परीक्षा का अभ्यास करता/करती हूँ। आप भी कीजिए!"), lang)
            })
        }
    }
}

private fun topicName(id: String, lang: String): String = Generators.topic(id)?.name?.of(lang) ?: (writtenTopics[id]?.of(lang) ?: id.substringAfter('.').replace('-', ' ').replaceFirstChar { it.uppercase() })

@Composable
private fun TopicsScreen(app: AppState, scroll: ScrollState) {
    val lang = app.lang
    Page(top = { Bar(tr(lang, "Choose a topic", "विषय चुनें"), lang, app::home) }, scroll = scroll) {
        app.topics().forEach { (part, topics) ->
            Heading(part.name.of(lang))
            topics.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { t ->
                        val skill = app.progress.skills[t]
                        Press({ app.practise(t) }, Modifier.weight(1f), color = if (skill?.strong == true) Ella.doneWash else Ella.white, shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                T(topicName(t, lang), sans(17.sp, weight = FontWeight.SemiBold))
                                T(when {
                                    skill == null -> tr(lang, "New", "नया")
                                    skill.strong -> tr(lang, "✓ Strong", "✓ मज़बूत")
                                    else -> tr(lang, "${skill.right} of ${skill.seen} right", "${skill.seen} में से ${skill.right} सही")
                                }, sans(14.sp, if (skill?.strong == true) Ella.doneText else Ella.muted))
                            }
                        }
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PracticeScreen(app: AppState, topic: String) {
    val q = app.question ?: return
    Answering(app, q, topicName(topic, app.lang), tr(app.lang, "Next question", "अगला प्रश्न"), { app.go(Screen.Topics) }, { app.nextPractice(topic) })
}
