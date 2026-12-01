package com.githubmanager.shahid.app.feature.settings.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.githubmanager.shahid.app.BuildConfig
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.di.AppContainer
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.security.CrashLogHandler
import com.githubmanager.shahid.app.core.security.StoredAccount
import com.githubmanager.shahid.app.core.storage.AppSettings
import com.githubmanager.shahid.app.core.storage.ThemeMode
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
private data class AppBackupPayload(
    val settings: AppSettings,
    val accountsWithoutTokens: List<StoredAccount>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    onOpenAccounts: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val settings by container.settingsDataStore.settingsFlow.collectAsState(initial = AppSettings())

    var defaultBranch by remember(settings.defaultBranch) { mutableStateOf(settings.defaultBranch) }
    var authorName by remember(settings.commitAuthorName) { mutableStateOf(settings.commitAuthorName) }
    var authorEmail by remember(settings.commitAuthorEmail) { mutableStateOf(settings.commitAuthorEmail) }
    var lockTimeout by remember(settings.appLockTimeoutSeconds) { mutableStateOf(settings.appLockTimeoutSeconds.toString()) }
    var showCrashLogs by remember { mutableStateOf(false) }
    var backupJson by remember { mutableStateOf("") }
    var showBackupSheet by remember { mutableStateOf(false) }
    var updateApkUrl by remember { mutableStateOf<String?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_settings), fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { scope.launch { container.settingsDataStore.setThemeMode(mode) } },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            OutlinedTextField(value = defaultBranch, onValueChange = { defaultBranch = it }, label = { Text("Default Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = authorName, onValueChange = { authorName = it }, label = { Text("Commit Author Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = authorEmail, onValueChange = { authorEmail = it }, label = { Text("Commit Author Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                scope.launch {
                    container.settingsDataStore.setDefaultBranch(defaultBranch)
                    container.settingsDataStore.setCommitAuthor(authorName, authorEmail)
                    snackbar.showSnackbar("Git preferences saved")
                }
            }) { Text(stringResource(R.string.action_save_settings)) }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_notifications))
                Switch(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { scope.launch { container.settingsDataStore.setNotificationsEnabled(it) } }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_app_lock))
                Switch(
                    checked = settings.appLockEnabled,
                    onCheckedChange = {
                        scope.launch { container.settingsDataStore.setAppLock(it, lockTimeout.toIntOrNull() ?: 60) }
                    }
                )
            }
            OutlinedTextField(
                value = lockTimeout,
                onValueChange = { lockTimeout = it.filter(Char::isDigit) },
                label = { Text("App Lock Timeout (seconds)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenAccounts, modifier = Modifier.weight(1f)) { Text("Accounts") }
                OutlinedButton(onClick = {
                    scope.launch {
                        container.database.repoDao().clearAll()
                        container.database.fileCacheDao().clearAll()
                        snackbar.showSnackbar("Local cache cleared")
                    }
                }, modifier = Modifier.weight(1f)) { Text("Clear Cache") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    backupJson = container.json.encodeToString(
                        AppBackupPayload(settings, container.accountManager.exportAccountsWithoutTokens())
                    )
                    showBackupSheet = true
                }, modifier = Modifier.weight(1f)) { Text("Backup / Restore") }
                OutlinedButton(onClick = { showCrashLogs = true }, modifier = Modifier.weight(1f)) { Text("Crash Logs") }
            }

            Button(
                onClick = {
                    scope.launch {
                        val res = safeApiCall {
                            container.apiService.getLatestRelease(BuildConfig.APP_REPO_OWNER, BuildConfig.APP_REPO_NAME)
                        }
                        when (res) {
                            is ApiResult.Success -> {
                                val latestTag = res.data.tagName.removePrefix("v")
                                if (latestTag != BuildConfig.VERSION_NAME) {
                                    updateApkUrl = res.data.assets.firstOrNull { it.name.endsWith(".apk") }?.browserDownloadUrl ?: res.data.htmlUrl
                                    snackbar.showSnackbar("Update available: ${res.data.tagName}")
                                } else {
                                    snackbar.showSnackbar("You are on the latest version (${BuildConfig.VERSION_NAME})")
                                }
                            }
                            is ApiResult.Error -> snackbar.showSnackbar(res.message)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Check for App Updates (v${BuildConfig.VERSION_NAME})") }

            updateApkUrl?.let { url ->
                Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Download Latest APK")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                    Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall)
                    Text("Package: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.labelSmall)
                    Text("Git Strategy: GitHub REST API v3 (Contents, Git Data, Actions, Releases) + GraphQL for Projects/Blame/Discussions.", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCrashLogs) {
        val logs = remember { CrashLogHandler.readCrashLogs(context).ifBlank { "No crashes recorded." } }
        ModalBottomSheet(onDismissRequest = { showCrashLogs = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Crash Logs (Tokens Redacted)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(logs.take(4000), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                    CrashLogHandler.clearCrashLogs(context)
                    showCrashLogs = false
                }) { Text("Clear Crash Logs") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showBackupSheet) {
        ModalBottomSheet(onDismissRequest = { showBackupSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Backup & Restore (No Tokens)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = backupJson, onValueChange = { backupJson = it }, label = { Text("Backup JSON") }, maxLines = 8, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    scope.launch {
                        runCatching {
                            val parsed = container.json.decodeFromString<AppBackupPayload>(backupJson)
                            container.settingsDataStore.restoreFromBackup(parsed.settings)
                            snackbar.showSnackbar("Settings restored from backup")
                            showBackupSheet = false
                        }.onFailure { snackbar.showSnackbar("Invalid backup JSON") }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Restore Settings") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
