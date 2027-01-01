package org.navgurukul.sainik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.navgurukul.sainik.ui.Root

class MainActivity : ComponentActivity() {
    private val app: AppState by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) app.opened() // a real open, not a turn of the phone
        setContent { Root(app) }
    }

    override fun onResume() {
        super.onResume()
        app.resumed()
    }

    override fun onStop() {
        super.onStop()
        app.saveMock()
    }
}
