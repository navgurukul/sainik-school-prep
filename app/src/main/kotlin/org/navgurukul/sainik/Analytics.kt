package org.navgurukul.sainik

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Anonymous counts such as "full test finished", sent with Google Analytics for Firebase.
 *
 * Rules for this children's app (Play Families policy):
 *  - Only event names and whole numbers. Never names, answers, typed text or anything that identifies a child.
 *  - Advertising ID, Android ID, ad storage and ad personalisation are off in AndroidManifest.xml, and the
 *    advertising ID permission and library are removed. Google signals stays off in the Analytics property.
 *  - Every event here must be listed in the app's Data safety answers on Play and in the privacy policy.
 *
 * Without app/google-services.json (a local build) Firebase isn't set up, and [create] returns [None].
 */
interface Analytics {
    fun event(name: String, values: Map<String, Int> = emptyMap())

    object None : Analytics {
        override fun event(name: String, values: Map<String, Int>) = Unit
    }

    private class Firebase(private val fa: FirebaseAnalytics) : Analytics {
        override fun event(name: String, values: Map<String, Int>) {
            val b = Bundle()
            values.forEach { (k, v) -> b.putLong(k, v.toLong()) }
            runCatching { fa.logEvent(name, b) }
        }
    }

    companion object {
        fun create(ctx: Context): Analytics = runCatching {
            if (FirebaseApp.getApps(ctx).isEmpty()) None else Firebase(FirebaseAnalytics.getInstance(ctx))
        }.getOrDefault(None)
    }
}
