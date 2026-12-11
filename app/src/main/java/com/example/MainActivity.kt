package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.util.AppLanguage
import com.example.data.util.AppThemeMode
import com.example.data.util.LocalNotificationHelper
import com.example.data.util.PreferencesManager
import com.example.data.util.configureAppCheck
import com.example.ui.navigation.BigBazerAppRoot
import com.example.ui.theme.BigBazerTheme

class MainActivity : ComponentActivity() {
    private var pendingOpenTarget by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        LocalNotificationHelper.ensureChannels(applicationContext)
        pendingOpenTarget = intent?.getStringExtra(LocalNotificationHelper.EXTRA_OPEN_TARGET)

        setContent {
            val prefs = remember { PreferencesManager(applicationContext) }
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val language by prefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)

            BigBazerTheme(themeMode = themeMode) {
                BigBazerAppRoot(
                    language = language,
                    themeMode = themeMode,
                    prefsManager = prefs,
                    pendingOpenTarget = pendingOpenTarget,
                    onConsumeOpenTarget = { pendingOpenTarget = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = intent.getStringExtra(LocalNotificationHelper.EXTRA_OPEN_TARGET)
        if (!target.isNullOrBlank()) {
            pendingOpenTarget = target
        }
    }
}
