package com.githubmanager.shahid.app.feature.advanced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.di.AppContainer
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.CodeScanningAlert
import com.githubmanager.shahid.app.core.network.CodeSearchItem
import com.githubmanager.shahid.app.core.network.ContributorItem
import com.githubmanager.shahid.app.core.network.CreateVariableRequest
import com.githubmanager.shahid.app.core.network.DependabotAlert
import com.githubmanager.shahid.app.core.network.GraphQlRequest
import com.githubmanager.shahid.app.core.network.PagesInfo
import com.githubmanager.shahid.app.core.network.PutSecretRequest
import com.githubmanager.shahid.app.core.network.RepoDeployment
import com.githubmanager.shahid.app.core.network.RepoEnvironment
import com.githubmanager.shahid.app.core.network.RepoSecretItem
import com.githubmanager.shahid.app.core.network.RepoTag
import com.githubmanager.shahid.app.core.network.RepoVariableItem
import com.githubmanager.shahid.app.core.network.SecretScanningAlert
import com.githubmanager.shahid.app.core.network.TrafficClonesResponse
import com.githubmanager.shahid.app.core.network.TrafficViewsResponse
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.ui.LiveRelativeTimeText
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedRepoSectionScreen(
    owner: String,
    repo: String,
    section: String,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenEditor: (String, String, String, String) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val title = when (section) {
        "security" -> stringResource(R.string.title_security)
        "secrets" -> stringResource(R.string.title_secrets_vars)
        "environments" -> stringResource(R.string.title_environments)
        "insights" -> stringResource(R.string.title_insights)
        "tags" -> stringResource(R.string.title_tags_blame)
        "pages" -> stringResource(R.string.title_pages)
        "projects" -> stringResource(R.string.title_projects)
        "wiki" -> stringResource(R.string.title_wiki_discussions)
        "search" -> stringResource(R.string.title_code_search)
        else -> section
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("$title • $repo") },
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
                "security" -> SecurityAlertsView(owner, repo, container, snackbarHostState)
                "secrets" -> SecretsAndVarsView(owner, repo, container, snackbarHostState)
                "environments" -> EnvironmentsView(owner, repo, container, snackbarHostState)
                "insights" -> InsightsView(owner, repo, container, snackbarHostState)
                "tags" -> TagsAndBlameView(owner, repo, container, snackbarHostState)
                "pages" -> PagesView(owner, repo, container, snackbarHostState)
                "projects" -> ProjectsKanbanView(owner, repo, container, snackbarHostState)
                "wiki" -> WikiAndDiscussionsView(owner, repo, container, snackbarHostState)
                "search" -> RepoCodeSearchView(owner, repo, container, snackbarHostState, onOpenEditor)
            }
        }
    }
}

@Composable
private fun SecurityAlertsView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    var dependabot by remember { mutableStateOf<List<DependabotAlert>>(emptyList()) }
    var codeScanning by remember { mutableStateOf<List<CodeScanningAlert>>(emptyList()) }
    var secretScanning by remember { mutableStateOf<List<SecretScanningAlert>>(emptyList()) }

    LaunchedEffect(owner, repo) {
        (safeApiCall { container.apiService.listDependabotAlerts(owner, repo) } as? ApiResult.Success)?.let { dependabot = it.data }
        (safeApiCall { container.apiService.listCodeScanningAlerts(owner, repo) } as? ApiResult.Success)?.let { codeScanning = it.data }
        (safeApiCall { container.apiService.listSecretScanningAlerts(owner, repo) } as? ApiResult.Success)?.let { secretScanning = it.data }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Dependabot Alerts (${dependabot.size})", fontWeight = FontWeight.Bold) }
        items(dependabot) { a ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("#${a.number} [${a.advisory.severity.uppercase()}] ${a.advisory.summary}", fontWeight = FontWeight.SemiBold)
                    LiveRelativeTimeText(a.createdAt)
                }
            }
        }
        item { Text("Code Scanning Alerts (${codeScanning.size})", fontWeight = FontWeight.Bold) }
        items(codeScanning) { a ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("#${a.number} [${a.rule.severity?.uppercase() ?: "INFO"}] ${a.rule.description}", fontWeight = FontWeight.SemiBold)
                    LiveRelativeTimeText(a.createdAt)
                }
            }
        }
        item { Text("Secret Scanning Alerts (${secretScanning.size})", fontWeight = FontWeight.Bold) }
        items(secretScanning) { a ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("#${a.number} ${a.secretTypeDisplayName ?: "Detected secret"} (${a.state})", fontWeight = FontWeight.SemiBold)
                    LiveRelativeTimeText(a.createdAt)
                }
            }
        }
    }
}

@Composable
private fun SecretsAndVarsView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var secrets by remember { mutableStateOf<List<RepoSecretItem>>(emptyList()) }
    var variables by remember { mutableStateOf<List<RepoVariableItem>>(emptyList()) }
    var secretName by remember { mutableStateOf("") }
    var secretValue by remember { mutableStateOf("") }
    var varName by remember { mutableStateOf("") }
    var varValue by remember { mutableStateOf("") }

    fun load() {
        scope.launch {
            (safeApiCall { container.apiService.listRepoSecrets(owner, repo) } as? ApiResult.Success)?.let { secrets = it.data.secrets }
            (safeApiCall { container.apiService.listRepoVariables(owner, repo) } as? ApiResult.Success)?.let { variables = it.data.variables }
        }
    }
    LaunchedEffect(owner, repo) { load() }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Repository Secrets (Write-only, LibSodium encrypted)", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = secretName, onValueChange = { secretName = it.uppercase() }, label = { Text("Secret Name (e.g. KEYSTORE_PASSWORD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = secretValue, onValueChange = { secretValue = it }, label = { Text("Secret Value") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Button(enabled = secretName.isNotBlank() && secretValue.isNotBlank(), onClick = {
                scope.launch {
                    val pkRes = safeApiCall { container.apiService.getRepoPublicKey(owner, repo) }
                    if (pkRes is ApiResult.Success) {
                        val encrypted = runCatching {
                            container.secretEncryptor.encryptForGitHubSecret(pkRes.data.key, secretValue)
                        }.getOrNull()
                        if (encrypted != null) {
                            when (val putRes = safeApiCall {
                                container.apiService.putRepoSecret(owner, repo, secretName.trim(), PutSecretRequest(encrypted, pkRes.data.keyId))
                            }) {
                                is ApiResult.Success -> { secretName = ""; secretValue = ""; load(); snackbar.showSnackbar("Secret saved") }
                                is ApiResult.Error -> snackbar.showSnackbar(putRes.message)
                            }
                        } else {
                            snackbar.showSnackbar("Secret encryption failed")
                        }
                    } else if (pkRes is ApiResult.Error) {
                        snackbar.showSnackbar(pkRes.message)
                    }
                }
            }) { Text(stringResource(R.string.action_save_secret)) }
        }
        items(secrets, key = { it.name }) { s ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.name, fontWeight = FontWeight.SemiBold)
                        LiveRelativeTimeText(s.updatedAt)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            safeApiCall { container.apiService.deleteRepoSecret(owner, repo, s.name) }
                            load()
                        }
                    }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("Repository Variables", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = varName, onValueChange = { varName = it.uppercase() }, label = { Text("Variable Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = varValue, onValueChange = { varValue = it }, label = { Text("Variable Value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Button(enabled = varName.isNotBlank() && varValue.isNotBlank(), onClick = {
                scope.launch {
                    val exists = variables.any { it.name == varName.trim() }
                    val res = if (exists) {
                        safeApiCall { container.apiService.updateRepoVariable(owner, repo, varName.trim(), CreateVariableRequest(varName.trim(), varValue)) }
                    } else {
                        safeApiCall { container.apiService.createRepoVariable(owner, repo, CreateVariableRequest(varName.trim(), varValue)) }
                    }
                    if (res is ApiResult.Success) { varName = ""; varValue = ""; load(); snackbar.showSnackbar("Variable saved") }
                    else if (res is ApiResult.Error) snackbar.showSnackbar(res.message)
                }
            }) { Text(stringResource(R.string.action_save_variable)) }
        }
        items(variables, key = { it.name }) { v ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.name, fontWeight = FontWeight.SemiBold)
                        Text(v.value, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            safeApiCall { container.apiService.deleteRepoVariable(owner, repo, v.name) }
                            load()
                        }
                    }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentsView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    var envs by remember { mutableStateOf<List<RepoEnvironment>>(emptyList()) }
    var deployments by remember { mutableStateOf<List<RepoDeployment>>(emptyList()) }
    LaunchedEffect(owner, repo) {
        (safeApiCall { container.apiService.listEnvironments(owner, repo) } as? ApiResult.Success)?.let { envs = it.data.environments }
        (safeApiCall { container.apiService.listDeployments(owner, repo) } as? ApiResult.Success)?.let { deployments = it.data }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Environments (${envs.size})", fontWeight = FontWeight.Bold) }
        items(envs) { e -> Card(modifier = Modifier.fillMaxWidth()) { Text(e.name, modifier = Modifier.padding(12.dp)) } }
        item { Text("Deployments (${deployments.size})", fontWeight = FontWeight.Bold) }
        items(deployments) { d ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${d.environment} • ${d.ref}", fontWeight = FontWeight.SemiBold)
                    LiveRelativeTimeText(d.createdAt, showSecondaryIst = true)
                }
            }
        }
    }
}

@Composable
private fun InsightsView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    var views by remember { mutableStateOf<TrafficViewsResponse?>(null) }
    var clones by remember { mutableStateOf<TrafficClonesResponse?>(null) }
    var contributors by remember { mutableStateOf<List<ContributorItem>>(emptyList()) }
    LaunchedEffect(owner, repo) {
        (safeApiCall { container.apiService.getTrafficViews(owner, repo) } as? ApiResult.Success)?.let { views = it.data }
        (safeApiCall { container.apiService.getTrafficClones(owner, repo) } as? ApiResult.Success)?.let { clones = it.data }
        (safeApiCall { container.apiService.listContributors(owner, repo) } as? ApiResult.Success)?.let { contributors = it.data }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Traffic (14 days)", fontWeight = FontWeight.Bold)
                    Text("Views: ${views?.count ?: 0} (${views?.uniques ?: 0} unique)")
                    Text("Clones: ${clones?.count ?: 0} (${clones?.uniques ?: 0} unique)")
                }
            }
        }
        item { Text("Top Contributors", fontWeight = FontWeight.Bold) }
        items(contributors) { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("@${c.login}", fontWeight = FontWeight.SemiBold)
                    Text("${c.contributions} commits")
                }
            }
        }
    }
}

@Composable
private fun TagsAndBlameView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var tags by remember { mutableStateOf<List<RepoTag>>(emptyList()) }
    var blamePath by remember { mutableStateOf("README.md") }
    var blameOutput by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(owner, repo) {
        (safeApiCall { container.apiService.listTags(owner, repo) } as? ApiResult.Success)?.let { tags = it.data }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("File Blame", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = blamePath, onValueChange = { blamePath = it }, label = { Text("File path") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    scope.launch {
                        val gql = "query { repository(owner: \"$owner\", name: \"$repo\") { defaultBranchRef { target { ... on Commit { blame(path: \"$blamePath\") { ranges { startingLine endingLine commit { oid messageHeadline author { name date } } } } } } } } }"
                        when (val r = safeApiCall { container.apiService.executeGraphQl(GraphQlRequest(gql)) }) {
                            is ApiResult.Success -> blameOutput = r.data.string().take(2500)
                            is ApiResult.Error -> snackbar.showSnackbar(r.message)
                        }
                    }
                }) { Text("Blame") }
            }
            blameOutput?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        item { Text("Tags (${tags.size})", fontWeight = FontWeight.Bold) }
        items(tags) { t ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t.name, fontWeight = FontWeight.SemiBold)
                    Text(t.commit.sha.take(7))
                }
            }
        }
    }
}

@Composable
private fun PagesView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<PagesInfo?>(null) }
    LaunchedEffect(owner, repo) {
        (safeApiCall { container.apiService.getPagesInfo(owner, repo) } as? ApiResult.Success)?.let { info = it.data }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("GitHub Pages Status: ${info?.status ?: "Not configured"}", fontWeight = FontWeight.Bold)
        info?.htmlUrl?.let { Text("URL: $it", color = MaterialTheme.colorScheme.primary) }
        info?.source?.let { Text("Source: ${it.branch} (${it.path})") }
        Button(onClick = {
            scope.launch {
                when (val r = safeApiCall { container.apiService.triggerPagesBuild(owner, repo) }) {
                    is ApiResult.Success -> snackbar.showSnackbar("Pages deploy triggered (${r.data.status})")
                    is ApiResult.Error -> snackbar.showSnackbar(r.message)
                }
            }
        }) { Text(stringResource(R.string.action_trigger_pages_deploy)) }
    }
}

@Composable
private fun ProjectsKanbanView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    var columns by remember { mutableStateOf(mapOf("Todo" to emptyList<String>(), "In Progress" to emptyList<String>(), "Done" to emptyList<String>())) }
    LaunchedEffect(owner, repo) {
        val gql = "query { repository(owner: \"$owner\", name: \"$repo\") { projectsV2(first: 1) { nodes { title items(first: 30) { nodes { content { ... on Issue { title state } ... on DraftIssue { title } } } } } } } }"
        val res = safeApiCall { container.apiService.executeGraphQl(GraphQlRequest(gql)) }
        if (res is ApiResult.Success) {
            val raw = res.data.string()
            val titles = Regex("\"title\"\\s*:\\s*\"([^\"]+)\"").findAll(raw).map { it.groupValues[1] }.toList()
            columns = mapOf(
                "Todo" to titles.drop(1).take(10),
                "In Progress" to emptyList(),
                "Done" to emptyList()
            )
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(columns.entries.toList()) { (colName, cards) ->
            Card(modifier = Modifier.width(240.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$colName (${cards.size})", fontWeight = FontWeight.Bold)
                    if (cards.isEmpty()) Text("No items", style = MaterialTheme.typography.bodySmall)
                    cards.forEach { title ->
                        Card(modifier = Modifier.fillMaxWidth()) { Text(title, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WikiAndDiscussionsView(owner: String, repo: String, container: AppContainer, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var discussionsRaw by remember { mutableStateOf("Loading discussions...") }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }

    LaunchedEffect(owner, repo) {
        val gql = "query { repository(owner: \"$owner\", name: \"$repo\") { discussions(first: 15) { nodes { number title author { login } updatedAt } } } }"
        when (val r = safeApiCall { container.apiService.executeGraphQl(GraphQlRequest(gql)) }) {
            is ApiResult.Success -> discussionsRaw = r.data.string().take(2000)
            is ApiResult.Error -> discussionsRaw = r.message
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Wiki & Discussions", fontWeight = FontWeight.Bold)
        Text("Wiki URL: https://github.com/$owner/$repo/wiki", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("New Wiki Page / Discussion Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newBody, onValueChange = { newBody = it }, label = { Text("Markdown Content") }, modifier = Modifier.fillMaxWidth())
        Button(enabled = newTitle.isNotBlank(), onClick = {
            scope.launch {
                val path = "docs/wiki/${newTitle.trim().replace(" ", "-")}.md"
                val r = container.repoRepository.commitFile(owner, repo, path, "main", "# $newTitle\n\n$newBody", null, "Add wiki doc $newTitle", "", "", checkConflict = false)
                if (r is ApiResult.Success) { newTitle = ""; newBody = ""; snackbar.showSnackbar("Saved $path") }
                else if (r is ApiResult.Error) snackbar.showSnackbar(r.message)
            }
        }) { Text("Save Wiki Page") }
        Text("Discussions Feed:", fontWeight = FontWeight.SemiBold)
        Text(discussionsRaw, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RepoCodeSearchView(
    owner: String,
    repo: String,
    container: AppContainer,
    snackbar: SnackbarHostState,
    onOpenEditor: (String, String, String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<CodeSearchItem>>(emptyList()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search code in $repo") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(enabled = query.isNotBlank(), onClick = {
                scope.launch {
                    when (val r = safeApiCall { container.apiService.searchCode("$query repo:$owner/$repo") }) {
                        is ApiResult.Success -> results = r.data.items
                        is ApiResult.Error -> snackbar.showSnackbar(r.message)
                    }
                }
            }) { Text(stringResource(R.string.action_search)) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(results) { item ->
                Card(onClick = { onOpenEditor(owner, repo, item.path, "main") }, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(item.name, fontWeight = FontWeight.SemiBold)
                        Text(item.path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
