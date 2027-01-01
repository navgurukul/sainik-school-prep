package org.navgurukul.sainik

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.navgurukul.sainik.core.Words

/**
 * Our other apps, shown in their own tab.
 *
 * Only apps whose Play target age includes children belong here (Play Families policy). Ella, Grammar Power and
 * Word Power are for 13 and over, and Aptitude Power for 16 and over, so they stay out.
 * A new app also needs its id under <queries> in AndroidManifest.xml, or the phone won't say that it is installed.
 */
data class OtherApp(val id: String, val name: String, val about: Words, val icon: Int) {
    val pkg get() = "org.navgurukul.$id"

    /** The tags every shared Play link has (navgurukul/apps-release-pipeline, installs/README.md), so installs from here can be counted. */
    val playQuery get() = "id=$pkg&referrer=utm_source%3Dsainik_prep%26utm_medium%3Dreferral%26utm_campaign%3D${id}_more_apps"
}

object MoreApps {
    /** For a learner in Class 5 or 6. */
    val sameAge = listOf(
        OtherApp("vedicmaths", "Vedic Maths Lab", Words("Quick ways to calculate, step by step", "जल्दी हिसाब करने के तरीके, एक-एक कदम"), R.drawable.more_vedicmaths),
        OtherApp("geometry", "Geometry Power", Words("Lines, angles and shapes", "रेखाएँ, कोण और आकृतियाँ"), R.drawable.more_geometry),
        OtherApp("algebra", "Algebra Power", Words("Algebra from the very start", "बीजगणित, बिल्कुल शुरू से"), R.drawable.more_algebra),
        OtherApp("kahaniyan", "Moral Stories", Words("Stories to read and listen to", "पढ़ने और सुनने की कहानियाँ"), R.drawable.more_kahaniyan),
    )

    val younger = listOf(
        OtherApp("noodle", "Noodle", Words("Logic games, ages 6 to 8", "दिमाग़ी खेल, 6 से 8 साल"), R.drawable.more_noodle),
        OtherApp("alpha", "Numeracy", Words("Maths games, ages 5 to 9", "गणित के खेल, 5 से 9 साल"), R.drawable.more_alpha),
        OtherApp("akshar", "Akshar abc", Words("English letters and sounds", "अंग्रेज़ी के अक्षर और ध्वनियाँ"), R.drawable.more_akshar),
    )

    val all get() = sameAge + younger

    fun installed(ctx: Context, app: OtherApp) = ctx.packageManager.getLaunchIntentForPackage(app.pkg) != null

    fun open(ctx: Context, app: OtherApp) {
        ctx.packageManager.getLaunchIntentForPackage(app.pkg)?.let { runCatching { ctx.startActivity(it) } }
    }
}

/** Where a grown-up goes after the gate (see core Gate): everything here leaves the app. */
sealed interface Leave {
    data object Rate : Leave
    data object Website : Leave
    data class Install(val app: OtherApp) : Leave

    fun go(ctx: Context) = when (this) {
        Rate -> ShareCard.openPlay(ctx)
        Website -> { ShareCard.open(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(WEBSITE))); Unit }
        is Install -> ShareCard.openPlay(ctx, app.playQuery)
    }

    companion object {
        const val WEBSITE = "https://www.navgurukul.org/sainik-prep"
    }
}
