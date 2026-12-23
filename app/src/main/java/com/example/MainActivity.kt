package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.firebase.configureAppCheck
import com.example.ui.navigation.GarbieApp
import com.example.ui.theme.GarbieTheme
import com.example.util.ProximityAlertNotifier

class MainActivity : ComponentActivity() {
    private var openDropsTick by mutableIntStateOf(0)
    private var focusPinKey by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)
        handleNotificationIntent(intent)

        enableEdgeToEdge()
        setContent {
            GarbieTheme {
                GarbieApp(
                    openDropsTick = openDropsTick,
                    focusPinKey = focusPinKey,
                    onConsumeFocusPin = { focusPinKey = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getStringExtra(ProximityAlertNotifier.EXTRA_OPEN_TAB) == ProximityAlertNotifier.TAB_DROPS) {
            focusPinKey = intent.getStringExtra(ProximityAlertNotifier.EXTRA_PIN_KEY)
            openDropsTick += 1
            intent.removeExtra(ProximityAlertNotifier.EXTRA_OPEN_TAB)
            intent.removeExtra(ProximityAlertNotifier.EXTRA_PIN_KEY)
        }
    }
}
