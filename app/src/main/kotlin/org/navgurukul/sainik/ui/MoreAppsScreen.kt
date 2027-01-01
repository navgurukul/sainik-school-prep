package org.navgurukul.sainik.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.sainik.AppState
import org.navgurukul.sainik.Leave
import org.navgurukul.sainik.MoreApps
import org.navgurukul.sainik.OtherApp
import org.navgurukul.sainik.R
import org.navgurukul.sainik.Screen

/** The bar at the bottom of the two tab screens, as in NeuGo: each tab has its icon and its name. */
@Composable
fun TabBar(app: AppState) {
    val lang = app.lang
    Column(Modifier.fillMaxWidth().background(Ella.white), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ella.edge))
        Row(Modifier.widthIn(max = 640.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))) {
            Tab(R.drawable.ic_tab_home, tr(lang, "Practice", "अभ्यास"), app.screen == Screen.Home, Modifier.weight(1f), app::home)
            Tab(R.drawable.ic_tab_apps, tr(lang, "More apps", "और ऐप"), app.screen == Screen.More, Modifier.weight(1f)) { app.go(Screen.More) }
        }
    }
}

@Composable
private fun Tab(icon: Int, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint = if (selected) Ella.purpleDark else Ella.muted
    Column(
        modifier.heightIn(min = 64.dp).selectable(selected, role = Role.Tab, onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.clip(CircleShape).background(if (selected) Ella.lilac else Color.Transparent).padding(horizontal = 18.dp, vertical = 4.dp)) {
            Image(painterResource(icon), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(tint))
        }
        T(name, sans(14.sp, tint, FontWeight.SemiBold, TextAlign.Center))
    }
}

/** Our other apps. One on the phone opens at once; Play and the website are behind the grown-ups' gate. */
@Composable
fun MoreAppsScreen(app: AppState) {
    val lang = app.lang
    Page(tabs = { TabBar(app) }) {
        Heading(tr(lang, "More apps from NavGurukul", "नवगुरुकुल के और ऐप"))
        Note(tr(lang, "These are separate apps. All are free, with no ads. A grown-up can add them from Google Play.", "ये अलग ऐप हैं। सभी मुफ़्त हैं और इनमें विज्ञापन नहीं हैं। इन्हें बड़े लोग Google Play से जोड़ सकते हैं।"))
        MoreApps.sameAge.forEach { AppRow(app, it) }
        Heading(tr(lang, "For younger children", "छोटे बच्चों के लिए"))
        MoreApps.younger.forEach { AppRow(app, it) }
        Heading(tr(lang, "About this app", "इस ऐप के बारे में"))
        QuietButton(tr(lang, "Open our website", "हमारी वेबसाइट खोलें"), { app.openGate(Leave.Website) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun AppRow(app: AppState, other: OtherApp) {
    val lang = app.lang; val ctx = LocalContext.current
    // Looked up again on each return to the app, so a new install shows at once.
    val installed = remember(other, app.resumes) { MoreApps.installed(ctx, other) }
    Press({ if (installed) MoreApps.open(ctx, other) else app.openGate(Leave.Install(other)) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), border = Ella.edge) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(other.icon), null, Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f)) {
                T(other.name, sans(17.sp, weight = FontWeight.Bold))
                T(other.about.of(lang), sans(14.sp, Ella.muted))
            }
            T(if (installed) tr(lang, "Open", "खोलें") else tr(lang, "Get", "पाएँ"), sans(15.sp, if (installed) Ella.white else Ella.purpleDark, FontWeight.Bold),
                Modifier.background(if (installed) Ella.purple else Ella.lilac, CircleShape).padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}
