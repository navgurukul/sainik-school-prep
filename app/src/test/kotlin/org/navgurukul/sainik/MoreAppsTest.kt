package org.navgurukul.sainik

import android.content.Intent
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MoreAppsTest {
    private fun launched(test: (MainActivity, AppState) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { s -> s.onActivity { test(it, ViewModelProvider(it)[AppState::class.java]) } }
    }

    /** Taps the numbers the gate asks for, and gives back where it leads. */
    private fun AppState.pass(): Leave? {
        val asked = gate.asked
        assertNull(tapGate(asked[0])); assertNull(tapGate(asked[1]))
        return tapGate(asked[2])
    }

    /** Without its <queries> line, an app on the phone would still show "Get". */
    @Test fun everyAppIsInTheManifest() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val listed = Regex("<package android:name=\"([^\"]+)\"").findAll(manifest).map { it.groupValues[1] }.toSet()
        assertEquals(MoreApps.all.map { it.pkg }.toSet(), listed)
    }

    /** Their Play target age is 13 or 16 and over; this app is for children. */
    @Test fun noAppsForOlderLearners() =
        assertTrue(MoreApps.all.none { it.id in setOf("ellatutor", "grammarpower", "wordpower", "aptitude") })

    @Test fun installPassesTheGateThenOpensPlayAndReturnsToTheTab() = launched { activity, app ->
        app.language("en"); app.go(Screen.More)
        shadowOf(Looper.getMainLooper()).idle()
        val noodle = MoreApps.younger.first()
        val rating = app.rateAsk // may carry over from another test, so compare
        app.openGate(Leave.Install(noodle))
        assertEquals(Screen.Gate, app.screen)
        app.pass()!!.go(activity)
        assertEquals(Screen.More, app.screen)
        val sent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, sent.action)
        assertEquals("org.navgurukul.noodle", sent.data!!.getQueryParameter("id"))
        assertEquals("utm_source=sainik_prep&utm_medium=referral&utm_campaign=noodle_more_apps", sent.data!!.getQueryParameter("referrer"))
        assertEquals(rating, app.rateAsk)
    }

    @Test fun websitePassesTheGate() = launched { activity, app ->
        app.language("hi")
        val rating = app.rateAsk
        app.openGate(Leave.Website)
        app.pass()!!.go(activity)
        assertEquals("https://www.navgurukul.org/sainik-prep", shadowOf(activity).nextStartedActivity.dataString)
        assertEquals(rating, app.rateAsk)
    }

    @Test fun ratingStillCounts() = launched { activity, app ->
        app.language("en")
        assertEquals(false, app.rateAsk.rated)
        app.openGate(Leave.Rate)
        app.pass()!!.go(activity)
        assertEquals(activity.packageName, shadowOf(activity).nextStartedActivity.data!!.getQueryParameter("id"))
        assertEquals(true, app.rateAsk.rated)
        assertEquals(Screen.Home, app.screen)
    }
}
