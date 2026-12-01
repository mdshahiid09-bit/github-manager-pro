package com.githubmanager.shahid.app.feature.global.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.di.AppContainer
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.CreateGistRequest
import com.githubmanager.shahid.app.core.network.CreateGpgKeyRequest
import com.githubmanager.shahid.app.core.network.CreateSshKeyRequest
import com.githubmanager.shahid.app.core.network.GistFileInput
import com.githubmanager.shahid.app.core.network.GitHubGist
import com.githubmanager.shahid.app.core.network.GitHubNotification
import com.githubmanager.shahid.app.core.network.GitHubOrg
import com.githubmanager.shahid.app.core.network.GitHubPackage
import com.githubmanager.shahid.app.core.network.GitHubRepo
import com.githubmanager.shahid.app.core.network.GitHubTeam
import com.githubmanager.shahid.app.core.network.UserGpgKey
import com.githubmanager.shahid.app.core.network.UserSshKey
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.ui.EmptyStateView
import com.githubmanager.shahid.app.core.ui.LiveRelativeTimeText
import com.githubmanager.shahid.app.core.util.TimeUtils
import com.githubmanager.shahid.app.core.worker.SyncQueueWorker
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalActionsTabScreen(
    container: AppContainer,
    onOpenRepo: (String, String) -> Unit
) {
    val repos by container.repoRepository.observeCachedRepos().collectAsState(initial = emptyList())
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_actions), fontWeight = FontWeight.Bold) }) }) { padding ->
        if (repos.isEmpty()) {
            EmptyStateView(
                title = stringResource(R.string.empty_actions_title),
                subtitle = stringResource(R.string.empty_actions_subtitle),
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text(stringResource(R.string.actions_select_repo_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(repos, key = { it.id }) { repo ->
                    Card(onClick = { onOpenRepo(repo.ownerLogin, repo.name) }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(repo.fullName, fontWeight = FontWeight.SemiBold)
                            Text("Default branch: ${repo.defaultBranch}", style = MaterialTheme.typography.labelSmall)
                            LiveRelativeTimeText(repo.updatedAt)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalUtilityScreen(
    section: String,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenRepo: (String, String) -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    val title = when (section) {
        "orgs" -> stringResource(R.string.title_organizations)
        "keys" -> stringResource(R.string.title_ssh_gpg)
        "packages" -> stringResource(R.string.title_packages)
        "gists" -> stringResource(R.string.title_gists)
        "notifications" -> stringResource(R.string.nav_notifications)
        "sync_queue" -> stringResource(R.string.title_sync_queue)
        else -> section
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp)) {
            when (section) {
                "orgs" -> OrgsAndTeamsView(container, snackbar, onOpenRepo)
                "keys" -> SshGpgKeysView(container, snackbar)
                "packages" -> PackagesView(container, snackbar)
                "gists" -> GistsView(container, snackbar)
                "notifications" -> NotificationsInboxView(container, snackbar)
                "sync_queue" -> SyncQueueView(container, snackbar)
            }
        }
    }
}

@Composable
private fun OrgsAndTeamsView(container: AppContainer, snackbar: SnackbarHostState, onOpenRepo: (String, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var orgs by remember { mutableStateOf<List<GitHubOrg>>(emptyList()) }
    var orgRepos by remember { mutableStateOf<List<GitHubRepo>>(emptyList()) }
    var orgTeams by remember { mutableStateOf<List<GitHubTeam>>(emptyList()) }
    var selectedOrg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        (safeApiCall { container.apiService.listUserOrgs() } as? ApiResult.Success)?.let { orgs = it.data }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(orgs) { org ->
            Card(onClick = {
                selectedOrg = org.login
                scope.launch {
                    (safeApiCall { container.apiService.listOrgRepos(org.login) } as? ApiResult.Success)?.let { orgRepos = it.data }
                    (safeApiCall { container.apiService.listOrgTeams(org.login) } as? ApiResult.Success)?.let { orgTeams = it.data }
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(org.login, fontWeight = FontWeight.Bold)
                    if (!org.description.isNullOrBlank()) Text(org.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        selectedOrg?.let { org ->
            item { Text("$org Teams (${orgTeams.size})", fontWeight = FontWeight.Bold) }
            items(orgTeams) { t -> Text("• ${t.name} (${t.permission})", style = MaterialTheme.typography.bodySmall) }
            item { Text("$org Repositories (${orgRepos.size})", fontWeight = FontWeight.Bold) }
            items(orgRepos) { r ->
                Card(onClick = { onOpenRepo(r.owner.login, r.name) }, modifier = Modifier.fillMaxWidth()) {
                    Text(r.fullName, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SshGpgKeysView(container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var sshKeys by remember { mutableStateOf<List<UserSshKey>>(emptyList()) }
    var gpgKeys by remember { mutableStateOf<List<UserGpgKey>>(emptyList()) }
    var sshTitle by remember { mutableStateOf("") }
    var sshKey by remember { mutableStateOf("") }
    var gpgArmored by remember { mutableStateOf("") }

    fun load() {
        scope.launch {
            (safeApiCall { container.apiService.listSshKeys() } as? ApiResult.Success)?.let { sshKeys = it.data }
            (safeApiCall { container.apiService.listGpgKeys() } as? ApiResult.Success)?.let { gpgKeys = it.data }
        }
    }
    LaunchedEffect(Unit) { load() }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("SSH Keys", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = sshTitle, onValueChange = { sshTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = sshKey, onValueChange = { sshKey = it }, label = { Text("Public Key (ssh-ed25519 ...)") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = sshTitle.isNotBlank() && sshKey.isNotBlank(), onClick = {
                scope.launch {
                    val r = safeApiCall { container.apiService.addSshKey(CreateSshKeyRequest(sshTitle, sshKey)) }
                    if (r is ApiResult.Success) { sshTitle = ""; sshKey = ""; load() } else if (r is ApiResult.Error) snackbar.showSnackbar(r.message)
                }
            }) { Text("Add SSH Key") }
        }
        items(sshKeys) { k ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(k.title, modifier = Modifier.weight(1f))
                    IconButton(onClick = { scope.launch { safeApiCall { container.apiService.deleteSshKey(k.id) }; load() } }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        item {
            Text("GPG Keys", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = gpgArmored, onValueChange = { gpgArmored = it }, label = { Text("Armored Public Key") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = gpgArmored.isNotBlank(), onClick = {
                scope.launch {
                    val r = safeApiCall { container.apiService.addGpgKey(CreateGpgKeyRequest(gpgArmored)) }
                    if (r is ApiResult.Success) { gpgArmored = ""; load() } else if (r is ApiResult.Error) snackbar.showSnackbar(r.message)
                }
            }) { Text("Add GPG Key") }
        }
        items(gpgKeys) { g ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(g.keyId, modifier = Modifier.weight(1f))
                    IconButton(onClick = { scope.launch { safeApiCall { container.apiService.deleteGpgKey(g.id) }; load() } }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun PackagesView(container: AppContainer, snackbar: SnackbarHostState) {
    var packages by remember { mutableStateOf<List<GitHubPackage>>(emptyList()) }
    LaunchedEffect(Unit) {
        (safeApiCall { container.apiService.listPackages("maven") } as? ApiResult.Success)?.let { packages = it.data }
    }
    if (packages.isEmpty()) {
        EmptyStateView(title = "No Packages", subtitle = "Published GitHub Packages will appear here.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(packages) { pkg ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(pkg.name, fontWeight = FontWeight.Bold)
                        Text("${pkg.packageType} • ${pkg.visibility}", style = MaterialTheme.typography.labelSmall)
                        LiveRelativeTimeText(pkg.updatedAt)
                    }
                }
            }
        }
    }
}

@Composable
private fun GistsView(container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var gists by remember { mutableStateOf<List<GitHubGist>>(emptyList()) }
    var fileName by remember { mutableStateOf("snippet.kt") }
    var desc by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(false) }

    fun load() {
        scope.launch {
            (safeApiCall { container.apiService.listGists() } as? ApiResult.Success)?.let { gists = it.data }
        }
    }
    LaunchedEffect(Unit) { load() }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Filename") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Public Gist")
                Switch(checked = isPublic, onCheckedChange = { isPublic = it })
            }
            Button(enabled = fileName.isNotBlank() && content.isNotBlank(), onClick = {
                scope.launch {
                    val r = safeApiCall { container.apiService.createGist(CreateGistRequest(desc, isPublic, mapOf(fileName to GistFileInput(content)))) }
                    if (r is ApiResult.Success) { content = ""; desc = ""; load(); snackbar.showSnackbar("Gist created") }
                    else if (r is ApiResult.Error) snackbar.showSnackbar(r.message)
                }
            }) { Text("Create Gist") }
        }
        items(gists, key = { it.id }) { g ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(g.files.keys.firstOrNull() ?: g.id, fontWeight = FontWeight.SemiBold)
                        if (!g.description.isNullOrBlank()) Text(g.description, style = MaterialTheme.typography.bodySmall)
                        LiveRelativeTimeText(g.updatedAt)
                    }
                    IconButton(onClick = { scope.launch { safeApiCall { container.apiService.deleteGist(g.id) }; load() } }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsInboxView(container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<GitHubNotification>>(emptyList()) }
    fun load() {
        scope.launch {
            (safeApiCall { container.apiService.listNotifications(all = false) } as? ApiResult.Success)?.let { list = it.data }
        }
    }
    LaunchedEffect(Unit) { load() }

    if (list.isEmpty()) {
        EmptyStateView(title = "All caught up", subtitle = "No unread GitHub notifications.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { n ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.subject.title, fontWeight = FontWeight.SemiBold)
                            Text("${n.repository.fullName} • ${n.reason}", style = MaterialTheme.typography.labelSmall)
                            LiveRelativeTimeText(n.updatedAt, showSecondaryIst = true)
                        }
                        IconButton(onClick = {
                            scope.launch {
                                safeApiCall { container.apiService.markNotificationRead(n.id) }
                                load()
                            }
                        }) { Icon(Icons.Default.Done, contentDescription = "Mark read") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncQueueView(container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val ops by container.database.pendingOperationDao().observeAll().collectAsState(initial = emptyList())

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(enabled = ops.isNotEmpty(), onClick = {
            SyncQueueWorker.enqueue(context)
            scope.launch { snackbar.showSnackbar("Queued sync retry") }
        }) {
            Icon(Icons.Default.Sync, contentDescription = null)
            Text(" Retry All Pending Operations")
        }
        if (ops.isEmpty()) {
            EmptyStateView(title = "Sync Queue Empty", subtitle = "Offline edits will appear here and sync automatically when online.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ops, key = { it.id }) { op ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${op.operationType}: ${op.repoFullName}/${op.path}", fontWeight = FontWeight.SemiBold)
                                Text("Branch: ${op.branch} • ${TimeUtils.formatIstDateTime(op.createdAtMillis)}", style = MaterialTheme.typography.labelSmall)
                                op.lastError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                            }
                            OutlinedButton(onClick = {
                                scope.launch { container.database.pendingOperationDao().deleteById(op.id) }
                            }) { Text("Discard") }
                        }
                    }
                }
            }
        }
    }
}
