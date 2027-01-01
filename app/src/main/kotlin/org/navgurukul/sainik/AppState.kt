package org.navgurukul.sainik

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.util.AtomicFile
import androidx.lifecycle.AndroidViewModel
import org.navgurukul.sainik.core.Bank
import org.navgurukul.sainik.core.Dates
import org.navgurukul.sainik.core.Exam
import org.navgurukul.sainik.core.Gate
import org.navgurukul.sainik.core.Generators
import org.navgurukul.sainik.core.Mock
import org.navgurukul.sainik.core.Papers
import org.navgurukul.sainik.core.Part
import org.navgurukul.sainik.core.Progress
import org.navgurukul.sainik.core.Question
import org.navgurukul.sainik.core.RateAsk
import org.navgurukul.sainik.core.Score
import java.io.File
import java.io.IOException
import java.util.TimeZone
import kotlin.random.Random

sealed interface Screen {
    data object Language : Screen
    data object Home : Screen
    data object Daily : Screen
    data object Topics : Screen
    data class Practice(val topic: String) : Screen
    data class MockIntro(val exam: Exam) : Screen
    data object MockRun : Screen
    data object Result : Screen
    data class Review(val mock: Mock) : Screen
    /** Our other apps (see [MoreApps]). */
    data object More : Screen
    /** The grown-ups' gate in front of the links that leave the app. */
    data object Gate : Screen
}

/** The app's state. Everything is saved on the phone after each answer. */
class AppState(app: Application) : AndroidViewModel(app) {
    private fun asset(name: String) = getApplication<Application>().assets.open("content/$name").bufferedReader().use { it.readText() }
    val bank = Bank(asset("gk.csv"), asset("language.csv"))

    /** Anonymous counts (see [Analytics] for what may be sent). */
    private val analytics = Analytics.create(app)

    private val progressFile = AtomicFile(File(app.filesDir, "progress.txt"))
    private val mockFile = AtomicFile(File(app.filesDir, "mock.txt"))

    var progress by mutableStateOf(Progress.decode(read(progressFile)))
        private set
    var mock by mutableStateOf(Mock.decode(read(mockFile), bank))
        private set
    /** When to ask a grown-up for a Play rating (see [RateAsk]). Kept apart from progress so its format never changes. */
    private val ratePrefs = app.getSharedPreferences("rate", android.content.Context.MODE_PRIVATE)
    var rateAsk by mutableStateOf(readRate())
        private set

    var screen: Screen by mutableStateOf(if (progress.lang.isEmpty()) Screen.Language else Screen.Home)
        private set

    /** The practice question on screen, and what was picked (-1 = not yet). */
    var question: Question? by mutableStateOf(null)
        private set
    var picked by mutableStateOf(-1)
        private set
    /** The finished test shown on the result screen. */
    var finished: Pair<Mock, Score>? by mutableStateOf(null)
        private set

    val lang get() = progress.lang.ifEmpty { "hi" }
    val exam get() = progress.exam ?: Dates.leading(today())

    fun today(): Long = System.currentTimeMillis().let { (it + TimeZone.getDefault().getOffset(it)) / 86_400_000L }

    fun go(to: Screen) { screen = to }
    fun home() { question = null; screen = Screen.Home }

    fun language(code: String) {
        update(progress.copy(lang = code))
        if (screen == Screen.Language) screen = Screen.Home
    }
    fun chooseExam(e: Exam) = update(progress.copy(exam = e))

    // ---- The daily ten

    /** Today's set for this exam, or null if it hasn't been started. */
    fun todaysSet(): Progress.Daily? = progress.today[exam]?.takeIf { it.day == today() && it.ids.all { id -> bank.question(id) != null } }

    fun startDaily() {
        val set = todaysSet() ?: Progress.Daily(today(), exam, lang, Papers.daily(exam, bank, lang, today(), progress))
            .also { analytics.event("daily_ten_started", mapOf("navodaya" to it.exam.flag())) }
        update(progress.with(set))
        picked = -1
        question = set.ids.getOrNull(set.answers.size)?.let(bank::question)
        screen = Screen.Daily
    }

    fun nextDaily() {
        val set = progress.today[exam] ?: return home()
        picked = -1
        question = set.ids.getOrNull(set.answers.size)?.let(bank::question)
    }

    // ---- Practice by topic

    fun practise(topic: String) { screen = Screen.Practice(topic); nextPractice(topic) }

    fun nextPractice(topic: String) {
        val before = question?.id
        picked = -1
        question = Generators.topic(topic)?.question(Random.nextInt(1_000_000))
            ?: written(topic).let { all -> all.filter { it.id != before }.ifEmpty { all }.random() }
    }

    fun written(topic: String): List<Question> = (bank.gk + bank.language(lang)).filter { it.topic == topic }

    /** The topics to practise for this exam, by part of the paper. */
    fun topics(): List<Pair<Part, List<String>>> = exam.parts.map { p ->
        p to p.topics.ifEmpty { exam.written(p, bank, lang).map { it.topic }.distinct() }
    }

    fun pick(option: Int) {
        val q = question ?: return
        if (picked >= 0) return // a double tap must not count twice
        picked = option
        var p = progress.answered(q, option == q.answer)
        if (screen == Screen.Daily) p.today[exam]?.let { set ->
            val now = set.copy(answers = set.answers + option)
            p = p.with(now)
            if (now.finished) {
                p = p.finishedDay(now.day)
                val right = now.ids.zip(now.answers).count { (id, a) -> bank.question(id)?.answer == a }
                analytics.event("daily_ten_finished", mapOf("navodaya" to now.exam.flag(), "right" to right))
                writeRate(rateAsk.didSomething())
            }
        }
        update(p)
    }

    // ---- Full test

    fun startMock(e: Exam) {
        mock = Mock(e, lang, Papers.paper(e, bank, lang, Random.nextInt()))
        saveMock()
        analytics.event("mock_started", mapOf("navodaya" to e.flag()))
        screen = Screen.MockRun
    }
    fun resumeMock() { if (mock != null) screen = Screen.MockRun }

    fun fill(option: Int) { mock = mock?.let { it.fill(it.at, option) }; saveMock() }
    fun moveTo(question: Int) { mock = mock?.let { if (question in it.ids.indices) it.copy(at = question) else it } }

    /** Called about once a second while the test is on screen, so the clock stops when the app is left. */
    fun tick(seconds: Int) {
        val m = mock ?: return
        val left = (m.secondsLeft - seconds).coerceAtLeast(0)
        mock = m.copy(secondsLeft = left)
        if (left == 0) finishMock() else if (left / 15 != m.secondsLeft / 15) saveMock()
    }

    fun finishMock() {
        val m = mock ?: return
        val s = Score.of(m, bank)
        var p = progress.withMock(s)
        m.ids.forEachIndexed { i, id -> if (m.filled[i] >= 0) bank.question(id)!!.let { p = p.answered(it, m.filled[i] == it.answer) } }
        update(p)
        finished = m to s
        analytics.event("mock_finished", mapOf("navodaya" to m.exam.flag(), "answered" to m.filled.count { it >= 0 }))
        writeRate(rateAsk.didSomething())
        mock = null
        mockFile.delete()
        screen = Screen.Result
    }

    fun saveMock() { mock?.let { write(mockFile, it.encode()) } }

    // ---- Asking for a rating

    fun opened() = writeRate(rateAsk.opened())

    // ---- Leaving the app: Play and the website are for a grown-up, who passes the gate first

    private var leaving: Leave = Leave.Rate
    /** The screen the gate was opened from, shown again after it. */
    private var beforeGate: Screen = Screen.Home
    var gate by mutableStateOf(Gate()); private set
    /** Goes up on each tap, so the gate's new numbers are drawn. */
    var gateTaps by mutableStateOf(0); private set
    fun openGate(to: Leave) { leaving = to; beforeGate = screen; gate = Gate(); screen = Screen.Gate }
    fun closeGate() { screen = beforeGate }

    /** Where to go once the gate is passed (the caller opens it), or null while it isn't. */
    fun tapGate(n: Int): Leave? {
        gateTaps++
        if (gate.tap(n) != Gate.Tap.PASSED) return null
        if (leaving == Leave.Rate) writeRate(rateAsk.rate())
        closeGate()
        return leaving
    }

    /** Goes up on each return to the app, when another app may have been installed. */
    var resumes by mutableStateOf(0); private set
    fun resumed() { resumes++ }
    fun rateLater() = writeRate(rateAsk.later())

    private fun readRate() = RateAsk(
        ratePrefs.getInt("sessions", 0), ratePrefs.getInt("done", 0), ratePrefs.getBoolean("rated", false),
        ratePrefs.getInt("notNow", 0), ratePrefs.getInt("nextAt", 0),
    )

    private fun writeRate(r: RateAsk) {
        rateAsk = r
        ratePrefs.edit().putInt("sessions", r.sessions).putInt("done", r.done).putBoolean("rated", r.rated)
            .putInt("notNow", r.notNow).putInt("nextAt", r.nextAt).apply()
    }

    private fun Exam.flag() = if (this == Exam.NAVODAYA) 1 else 0

    // ---- Saving

    private fun update(p: Progress) { progress = p; write(progressFile, p.encode()) }

    private fun read(f: AtomicFile) = try { f.readFully().toString(Charsets.UTF_8) } catch (e: IOException) { "" }

    private fun write(f: AtomicFile, text: String) {
        val out = try { f.startWrite() } catch (e: IOException) { return } // the phone is full: keep going, keep the old copy
        try { out.write(text.toByteArray()); f.finishWrite(out) } catch (e: IOException) { f.failWrite(out) }
    }
}
