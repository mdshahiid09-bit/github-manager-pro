package com.githubmanager.shahid.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import com.githubmanager.shahid.app.core.storage.AppSettings
import com.githubmanager.shahid.app.core.ui.GitHubManagerTheme
import com.githubmanager.shahid.app.navigation.GitHubManagerNavApp

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as GitHubManagerApp).container
        setContent {
            val settings by container.settingsDataStore.settingsFlow.collectAsState(initial = AppSettings())
            GitHubManagerTheme(themeMode = settings.themeMode) {
                GitHubManagerNavApp(
                    container = container,
                    onExitApp = { finish() }
                )
            }
        }
    }
}
