package com.githubmanager.shahid.app.feature.repos.ui

import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.content.FileProvider
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.di.AppContainer
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.CollaboratorInviteRequest
import com.githubmanager.shahid.app.core.network.CreateCommentRequest
import com.githubmanager.shahid.app.core.network.CreateIssueRequest
import com.githubmanager.shahid.app.core.network.CreatePullReviewRequest
import com.githubmanager.shahid.app.core.network.CreateRefRequest
import com.githubmanager.shahid.app.core.network.CreateVariableRequest
import com.githubmanager.shahid.app.core.network.CreateWebhookRequest
import com.githubmanager.shahid.app.core.network.GitBranch
import com.githubmanager.shahid.app.core.network.GitCommitItem
import com.githubmanager.shahid.app.core.network.GitHubIssue
import com.githubmanager.shahid.app.core.network.GitHubPullRequest
import com.githubmanager.shahid.app.core.network.GitHubRelease
import com.githubmanager.shahid.app.core.network.GitHubRepo
import com.githubmanager.shahid.app.core.network.GitHubUser
import com.githubmanager.shahid.app.core.network.MergePullRequest
import com.githubmanager.shahid.app.core.network.PutSecretRequest
import com.githubmanager.shahid.app.core.network.RepoContentItem
import com.githubmanager.shahid.app.core.network.UpdateIssueRequest
import com.githubmanager.shahid.app.core.network.UpdateRepoRequest
import com.githubmanager.shahid.app.core.network.WebhookConfig
import com.githubmanager.shahid.app.core.network.WorkflowItem
import com.githubmanager.shahid.app.core.network.WorkflowRun
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.ui.ConfirmBottomSheet
import com.githubmanager.shahid.app.core.ui.DeleteRepoConfirmDialog
import com.githubmanager.shahid.app.core.ui.EmptyStateView
import com.githubmanager.shahid.app.core.ui.LiveRelativeTimeText
import com.githubmanager.shahid.app.core.ui.ShimmerListPlaceholder
import com.githubmanager.shahid.app.core.util.AndroidBuildConfig
import com.githubmanager.shahid.app.core.util.ZipHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    owner: String,
    repoName: String,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenEditor: (owner: String, repo: String, path: String, branch: String) -> Unit,
    onOpenAdvanced: (owner: String, repo: String, section: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val tabs = listOf("Files", "Branches", "Commits", "Actions", "Issues", "Pull Requests", "Releases", "Settings")
    var selectedTab by remember { mutableIntStateOf(0) }
    var repoInfo by remember { mutableStateOf<GitHubRepo?>(null) }
    var currentBranch by remember { mutableStateOf("main") }

    LaunchedEffect(owner, repoName) {
        when (val res = container.repoRepository.getRepo(owner, repoName)) {
            is ApiResult.Success -> {
                repoInfo = res.data
                currentBranch = res.data.defaultBranch
            }
            is ApiResult.Error -> snackbarHostState.showSnackbar(res.message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(repoName, maxLines = 1, fontWeight = FontWeight.Bold)
                        Text("$owner • $currentBranch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = { onOpenAdvanced(owner, repoName, "search") }) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.title_code_search))
                    }
                    IconButton(onClick = { onOpenAdvanced(owner, repoName, "security") }) {
                        Icon(Icons.Default.Security, contentDescription = stringResource(R.string.title_security))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
                }
            }

            // Quick bar for advanced repo modules (Secrets, Environments, Insights, Tags/Blame, Pages, Projects, Wiki, Discussions)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val extras = listOf(
                    "secrets" to "Secrets & Vars",
                    "environments" to "Environments",
                    "insights" to "Insights",
                    "tags" to "Tags & Blame",
                    "pages" to "Pages",
                    "projects" to "Projects",
                    "wiki" to "Wiki & Discussions"
                )
                items(extras) { (key, label) ->
                    AssistChip(onClick = { onOpenAdvanced(owner, repoName, key) }, label = { Text(label) })
                }
            }

            when (selectedTab) {
                0 -> FilesTabContent(
                    owner = owner,
                    repo = repoName,
                    branch = currentBranch,
                    container = container,
                    snackbarHostState = snackbarHostState,
                    onOpenEditor = { path -> onOpenEditor(owner, repoName, path, currentBranch) }
                )
                1 -> BranchesTabContent(
                    owner = owner,
                    repo = repoName,
                    currentBranch = currentBranch,
                    onSelectBranch = { currentBranch = it },
                    container = container,
                    snackbarHostState = snackbarHostState
                )
                2 -> CommitsTabContent(owner, repoName, currentBranch, container, snackbarHostState)
                3 -> ActionsTabContent(owner, repoName, currentBranch, container, snackbarHostState)
                4 -> IssuesTabContent(owner, repoName, container, snackbarHostState)
                5 -> PullRequestsTabContent(owner, repoName, container, snackbarHostState)
                6 -> ReleasesTabContent(owner, repoName, container, snackbarHostState)
                7 -> RepoSettingsTabContent(
                    owner = owner,
                    repoName = repoName,
                    repoInfo = repoInfo,
                    container = container,
                    snackbarHostState = snackbarHostState,
                    onRepoDeleted = onBack,
                    onRepoUpdated = { repoInfo = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilesTabContent(
    owner: String,
    repo: String,
    branch: String,
    container: AppContainer,
    snackbarHostState: SnackbarHostState,
    onOpenEditor: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<RepoContentItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showCreateFileSheet by remember { mutableStateOf(false) }
    var showCreateFolderSheet by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var newFolderName by remember { mutableStateOf("") }
    var itemToDelete by remember { mutableStateOf<RepoContentItem?>(null) }

    fun loadDir(path: String) {
        scope.launch {
            isLoading = true
            when (val res = container.repoRepository.listContents(owner, repo, path, branch)) {
                is ApiResult.Success -> {
                    currentPath = path
                    items = res.data.sortedWith(compareBy<RepoContentItem> { it.type != "dir" }.thenBy { it.name.lowercase() })
                }
                is ApiResult.Error -> snackbarHostState.showSnackbar(res.message)
            }
            isLoading = false
        }
    }

    LaunchedEffect(owner, repo, branch) { loadDir("") }

    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val cr = context.contentResolver
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "uploaded_file"
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@launch
            if (fileName.endsWith(".zip", ignoreCase = true)) {
                val extracted = ZipHelper.extractEntries(bytes.inputStream())
                val oversized = extracted.filter { it.exceeds100Mb }
                if (oversized.isNotEmpty()) {
                    snackbarHostState.showSnackbar("Warning: ${oversized.size} file(s) exceed 100 MB (use Git LFS). Skipped oversized files.")
                }
                var uploaded = 0
                for (entry in extracted.filterNot { it.exceeds100Mb }.take(30)) {
                    val target = if (currentPath.isBlank()) entry.relativePath else "$currentPath/${entry.relativePath}"
                    val b64 = Base64.encodeToString(entry.bytes, Base64.NO_WRAP)
                    val r = safeApiCall {
                        container.apiService.createOrUpdateFile(
                            owner, repo, target,
                            com.githubmanager.shahid.app.core.network.PutFileRequest("Import $target from ZIP", b64, branch)
                        )
                    }
                    if (r is ApiResult.Success) uploaded++
                }
                snackbarHostState.showSnackbar("Imported $uploaded file(s) from ZIP.")
                loadDir(currentPath)
            } else {
                if (bytes.size.toLong() > ZipHelper.GITHUB_MAX_FILE_BYTES) {
                    snackbarHostState.showSnackbar("File exceeds 100 MB GitHub limit. Configure Git LFS for large binaries.")
                    return@launch
                }
                val target = if (currentPath.isBlank()) fileName else "$currentPath/$fileName"
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                when (val r = safeApiCall {
                    container.apiService.createOrUpdateFile(
                        owner, repo, target,
                        com.githubmanager.shahid.app.core.network.PutFileRequest("Upload $target", b64, branch)
                    )
                }) {
                    is ApiResult.Success -> {
                        snackbarHostState.showSnackbar("Uploaded $target")
                        loadDir(currentPath)
                    }
                    is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPath.isNotBlank()) {
                OutlinedButton(onClick = {
                    val parent = currentPath.substringBeforeLast('/', "")
                    loadDir(parent)
                }) { Text("..") }
            }
            Text(text = "/$currentPath", modifier = Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = { showCreateFileSheet = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_new_file))
            }
            IconButton(onClick = { showCreateFolderSheet = true }) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = stringResource(R.string.action_new_folder))
            }
            IconButton(onClick = { uploadLauncher.launch(arrayOf("*/*")) }) {
                Icon(Icons.Default.UploadFile, contentDescription = stringResource(R.string.action_upload_import))
            }
            IconButton(onClick = {
                scope.launch {
                    when (val res = safeApiCall { container.apiService.downloadZipball(owner, repo, branch) }) {
                        is ApiResult.Success -> {
                            val outDir = File(context.cacheDir, "downloads").apply { mkdirs() }
                            val zipFile = File(outDir, "${repo}-${branch}.zip").apply { writeBytes(res.data.bytes()) }
                            snackbarHostState.showSnackbar("Exported ZIP: ${zipFile.name}")
                        }
                        is ApiResult.Error -> snackbarHostState.showSnackbar(res.message)
                    }
                }
            }) {
                Icon(Icons.Default.Download, contentDescription = stringResource(R.string.action_export_zip))
            }
        }

        if (isLoading) {
            ShimmerListPlaceholder(4)
        } else if (items.isEmpty()) {
            EmptyStateView(
                title = stringResource(R.string.empty_files_title),
                subtitle = stringResource(R.string.empty_files_subtitle),
                actionLabel = stringResource(R.string.action_new_file),
                onAction = { showCreateFileSheet = true }
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items, key = { it.path }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (item.type == "dir") loadDir(item.path) else onOpenEditor(item.path)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (item.type == "dir") Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = item.type,
                                tint = if (item.type == "dir") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodyLarge)
                                if (item.type != "dir") {
                                    Text("${item.size} bytes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (item.type != "dir") {
                                IconButton(onClick = { itemToDelete = item }) {
                                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFileSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateFileSheet = false }, modifier = Modifier.imePadding()) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.new_file_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = { Text(stringResource(R.string.new_file_path_label)) },
                    placeholder = { Text("folder/file.kt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = newFileName.isNotBlank(),
                    onClick = {
                        val full = if (currentPath.isBlank()) newFileName.trim() else "$currentPath/${newFileName.trim()}"
                        showCreateFileSheet = false
                        newFileName = ""
                        onOpenEditor(full)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.action_open_in_editor)) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }


    if (showCreateFolderSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateFolderSheet = false }, modifier = Modifier.imePadding()) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.new_folder_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text(stringResource(R.string.new_folder_path_label)) },
                    placeholder = { Text("src/utils") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = newFolderName.isNotBlank(),
                    onClick = {
                        val clean = newFolderName.trim().trim('/')
                        val keepPath = if (currentPath.isBlank()) "$clean/.gitkeep" else "$currentPath/$clean/.gitkeep"
                        showCreateFolderSheet = false
                        newFolderName = ""
                        scope.launch {
                            when (val r = container.repoRepository.commitFile(owner, repo, keepPath, branch, "", null, "Create folder $clean", "", "", checkConflict = false)) {
                                is ApiResult.Success -> {
                                    snackbarHostState.showSnackbar("Created folder $clean")
                                    loadDir(currentPath)
                                }
                                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.action_create)) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    itemToDelete?.let { file ->
        ConfirmBottomSheet(
            title = stringResource(R.string.delete_file_title),
            message = stringResource(R.string.delete_file_message, file.path),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                scope.launch {
                    when (val r = container.repoRepository.deleteFile(owner, repo, file.path, branch, file.sha, "Delete ${file.path}")) {
                        is ApiResult.Success -> {
                            snackbarHostState.showSnackbar("Deleted ${file.name}")
                            loadDir(currentPath)
                        }
                        is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                    }
                }
            },
            onDismiss = { itemToDelete = null }
        )
    }
}

@Composable
private fun BranchesTabContent(
    owner: String,
    repo: String,
    currentBranch: String,
    onSelectBranch: (String) -> Unit,
    container: AppContainer,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    var branches by remember { mutableStateOf<List<GitBranch>>(emptyList()) }
    var newBranchName by remember { mutableStateOf("") }
    var compareTarget by remember { mutableStateOf("") }
    var compareSummary by remember { mutableStateOf<String?>(null) }
    var branchToDelete by remember { mutableStateOf<GitBranch?>(null) }

    fun load() {
        scope.launch {
            when (val r = safeApiCall { container.apiService.listBranches(owner, repo) }) {
                is ApiResult.Success -> branches = r.data
                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
            }
        }
    }
    LaunchedEffect(owner, repo) { load() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newBranchName,
                    onValueChange = { newBranchName = it },
                    label = { Text(stringResource(R.string.new_branch_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = newBranchName.isNotBlank() && branches.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            val baseSha = branches.firstOrNull { it.name == currentBranch }?.commit?.sha ?: branches.first().commit.sha
                            when (val r = safeApiCall {
                                container.apiService.createRef(owner, repo, CreateRefRequest("refs/heads/${newBranchName.trim()}", baseSha))
                            }) {
                                is ApiResult.Success -> {
                                    newBranchName = ""
                                    load()
                                    snackbarHostState.showSnackbar("Branch created")
                                }
                                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                            }
                        }
                    }
                ) { Text(stringResource(R.string.action_create)) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = compareTarget,
                    onValueChange = { compareTarget = it },
                    label = { Text(stringResource(R.string.compare_branch_label, currentBranch)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    enabled = compareTarget.isNotBlank(),
                    onClick = {
                        scope.launch {
                            when (val r = safeApiCall { container.apiService.compareBranches(owner, repo, currentBranch, compareTarget.trim()) }) {
                                is ApiResult.Success -> compareSummary = "Status: ${r.data.status} • Ahead by ${r.data.aheadBy}, Behind by ${r.data.behindBy} • ${r.data.files.size} changed files"
                                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                            }
                        }
                    }
                ) { Text(stringResource(R.string.action_compare)) }
            }
            compareSummary?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        items(branches, key = { it.name }) { b ->
            Card(onClick = { onSelectBranch(b.name) }, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(b.name + if (b.name == currentBranch) " (active)" else "", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${b.commit.sha.take(7)} • ${if (b.protected) "Protected" else "Unprotected"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (b.name != currentBranch) {
                        IconButton(onClick = { branchToDelete = b }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    branchToDelete?.let { b ->
        ConfirmBottomSheet(
            title = stringResource(R.string.delete_branch_title),
            message = stringResource(R.string.delete_branch_message, b.name),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                scope.launch {
                    when (val r = safeApiCall { container.apiService.deleteBranch(owner, repo, b.name) }) {
                        is ApiResult.Success -> load()
                        is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                    }
                }
            },
            onDismiss = { branchToDelete = null }
        )
    }
}

@Composable
private fun CommitsTabContent(
    owner: String,
    repo: String,
    branch: String,
    container: AppContainer,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    var commits by remember { mutableStateOf<List<GitCommitItem>>(emptyList()) }
    var selectedCommit by remember { mutableStateOf<GitCommitItem?>(null) }

    LaunchedEffect(owner, repo, branch) {
        when (val r = safeApiCall { container.apiService.listCommits(owner, repo, sha = branch) }) {
            is ApiResult.Success -> commits = r.data
            is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        selectedCommit?.let { detail ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Diff: ${detail.sha.take(7)}", fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = { selectedCommit = null }) { Text(stringResource(R.string.action_close)) }
                        }
                        detail.files.forEach { file ->
                            Text("${file.filename} (+${file.additions} / -${file.deletions})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            file.patch?.let { patch ->
                                Text(patch.take(1200), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        items(commits, key = { it.sha }) { commit ->
            Card(
                onClick = {
                    scope.launch {
                        when (val r = safeApiCall { container.apiService.getCommit(owner, repo, commit.sha) }) {
                            is ApiResult.Success -> selectedCommit = r.data
                            is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(commit.commit.message.lines().firstOrNull().orEmpty(), fontWeight = FontWeight.SemiBold)
                    Text("${commit.commit.author.name} • ${commit.sha.take(7)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LiveRelativeTimeText(isoTimestamp = commit.commit.author.date, showSecondaryIst = true)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActionsTabContent(
    owner: String,
    repo: String,
    branch: String,
    container: AppContainer,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var workflows by remember { mutableStateOf<List<WorkflowItem>>(emptyList()) }
    var runs by remember { mutableStateOf<List<WorkflowRun>>(emptyList()) }
    var activeRun by remember { mutableStateOf<WorkflowRun?>(null) }
    var rawLog by remember { mutableStateOf<String?>(null) }
    var runArtifacts by remember { mutableStateOf<List<com.githubmanager.shahid.app.core.network.WorkflowArtifact>>(emptyList()) }
    var showApkBuildSheet by remember { mutableStateOf(false) }
    var jdkInput by remember { mutableStateOf("17") }
    var moduleInput by remember { mutableStateOf("app") }
    var variantInput by remember { mutableStateOf("Debug") }

    fun refreshAll() {
        scope.launch {
            (container.actionsRepository.listWorkflows(owner, repo) as? ApiResult.Success)?.let { workflows = it.data }
            (container.actionsRepository.listRuns(owner, repo) as? ApiResult.Success)?.let { runs = it.data }
        }
    }
    LaunchedEffect(owner, repo) { refreshAll() }

    // 15-second live polling while viewing a run
    LaunchedEffect(activeRun?.id) {
        val id = activeRun?.id ?: return@LaunchedEffect
        while (true) {
            (container.actionsRepository.getRun(owner, repo, id) as? ApiResult.Success)?.let { activeRun = it.data }
            (container.actionsRepository.listArtifacts(owner, repo, id) as? ApiResult.Success)?.let { runArtifacts = it.data }
            if (activeRun?.status == "completed") break
            delay(15_000L)
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showApkBuildSheet = true }) {
                    Icon(Icons.Default.Android, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_build_apk))
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        when (val r = container.actionsRepository.ensureAndRunWebPagesDeploy(owner, repo, branch)) {
                            is ApiResult.Success -> {
                                snackbarHostState.showSnackbar("Website deploy started (${r.data})")
                                refreshAll()
                            }
                            is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                        }
                    }
                }) {
                    Icon(Icons.Default.Language, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_deploy_web))
                }
                OutlinedButton(onClick = { refreshAll() }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_refresh))
                }
            }
        }

        item { Text(stringResource(R.string.workflows_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
        items(workflows, key = { it.id }) { wf ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(wf.name, fontWeight = FontWeight.SemiBold)
                        Text(wf.path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = {
                        scope.launch {
                            when (val r = container.actionsRepository.dispatchWorkflow(owner, repo, wf.id.toString(), branch, emptyMap())) {
                                is ApiResult.Success -> {
                                    snackbarHostState.showSnackbar("Dispatched ${wf.name}")
                                    refreshAll()
                                }
                                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                            }
                        }
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.action_run))
                    }
                }
            }
        }

        item { Text(stringResource(R.string.recent_runs_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
        items(runs, key = { it.id }) { run ->
            Card(
                onClick = {
                    activeRun = run
                    rawLog = null
                    scope.launch {
                        (container.actionsRepository.listArtifacts(owner, repo, run.id) as? ApiResult.Success)?.let {
                            runArtifacts = it.data
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("#${run.runNumber} • ${run.name ?: run.displayTitle}", fontWeight = FontWeight.SemiBold)
                    Text("${run.status} (${run.conclusion ?: "running"}) • ${run.headBranch}", style = MaterialTheme.typography.bodySmall)
                    LiveRelativeTimeText(isoTimestamp = run.updatedAt, showSecondaryIst = true)
                }
            }
        }
    }


    var isDownloadingArtifact by remember { mutableStateOf(false) }
    var sheetStatus by remember { mutableStateOf<String?>(null) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }

    activeRun?.let { run ->
        ModalBottomSheet(onDismissRequest = { activeRun = null; sheetStatus = null; downloadedApkFile = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val pulse = rememberInfiniteTransition(label = "pulseSheet")
                    val pulseAlpha by pulse.animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "pulseSheetAlpha"
                    )
                    if (run.status != "completed") {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .alpha(pulseAlpha)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                    Text("Run #${run.runNumber}: ${run.name ?: run.displayTitle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("Status: ${run.status} • Conclusion: ${run.conclusion ?: "in progress"}")
                LiveRelativeTimeText(isoTimestamp = run.updatedAt, showSecondaryIst = true)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            sheetStatus = "Triggering re-run..."
                            val r = container.actionsRepository.rerunWorkflow(owner, repo, run.id)
                            sheetStatus = if (r is ApiResult.Success) "Re-run triggered!" else (r as ApiResult.Error).message
                        }
                    }) { Text(stringResource(R.string.action_rerun), maxLines = 1, softWrap = false) }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val r = container.actionsRepository.cancelRun(owner, repo, run.id)
                            sheetStatus = if (r is ApiResult.Success) "Cancel requested." else (r as ApiResult.Error).message
                        }
                    }) { Text(stringResource(R.string.action_cancel), maxLines = 1, softWrap = false) }
                    OutlinedButton(onClick = {
                        scope.launch {
                            sheetStatus = "Loading raw logs..."
                            val jobs = (container.actionsRepository.getRunJobs(owner, repo, run.id) as? ApiResult.Success)?.data.orEmpty()
                            val firstJob = jobs.firstOrNull()
                            if (firstJob != null) {
                                when (val logsRes = container.actionsRepository.getJobLogs(owner, repo, firstJob.id)) {
                                    is ApiResult.Success -> {
                                        rawLog = logsRes.data.take(8000)
                                        sheetStatus = null
                                    }
                                    is ApiResult.Error -> sheetStatus = logsRes.message
                                }
                            } else {
                                sheetStatus = "No jobs found yet for this run."
                            }
                        }
                    }) { Text(stringResource(R.string.action_view_logs), maxLines = 1, softWrap = false) }
                }

                if (isDownloadingArtifact) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                sheetStatus?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                downloadedApkFile?.let { apk ->
                    Button(
                        onClick = {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
                            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/vnd.android.package-archive")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(installIntent) }
                                .onFailure { sheetStatus = "Saved in Downloads/GitHubManagerPro/${apk.name}" }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_install_apk) + ": ${apk.name}")
                    }
                }

                Text(stringResource(R.string.artifacts_title), fontWeight = FontWeight.SemiBold)
                if (runArtifacts.isEmpty()) {
                    Text("No artifacts yet (available once build completes).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    runArtifacts.forEach { art ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(art.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${art.sizeInBytes / 1024} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    enabled = !isDownloadingArtifact,
                                    onClick = {
                                        scope.launch {
                                            isDownloadingArtifact = true
                                            sheetStatus = "Downloading ${art.name}..."
                                            when (val dl = container.actionsRepository.downloadArtifactToCache(art)) {
                                                is ApiResult.Success -> {
                                                    val file = dl.data
                                                    sheetStatus = "Saved to Downloads/GitHubManagerPro/${file.name}"
                                                    if (file.name.endsWith(".apk", ignoreCase = true)) {
                                                        downloadedApkFile = file
                                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                                        val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                                            setDataAndType(uri, "application/vnd.android.package-archive")
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        runCatching { context.startActivity(installIntent) }
                                                    }
                                                }
                                                is ApiResult.Error -> sheetStatus = dl.message
                                            }
                                            isDownloadingArtifact = false
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_download), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
                rawLog?.let { logText ->
                    Text(logText, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showApkBuildSheet) {
        ModalBottomSheet(onDismissRequest = { showApkBuildSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.apk_build_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = moduleInput, onValueChange = { moduleInput = it }, label = { Text("Gradle Module") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = jdkInput, onValueChange = { jdkInput = it }, label = { Text("JDK Version (11/17/21)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = variantInput == "Debug", onClick = { variantInput = "Debug" }, label = { Text("Debug") })
                    FilterChip(selected = variantInput == "Release", onClick = { variantInput = "Release" }, label = { Text("Release") })
                }
                Button(
                    onClick = {
                        showApkBuildSheet = false
                        scope.launch {
                            val res = container.actionsRepository.ensureAndRunAndroidApkBuild(
                                owner, repo, branch,
                                AndroidBuildConfig(jdkVersion = jdkInput, moduleName = moduleInput, variant = variantInput, defaultBranch = branch)
                            )
                            when (res) {
                                is ApiResult.Success -> {
                                    snackbarHostState.showSnackbar("APK build started using ${res.data}")
                                    refreshAll()
                                }
                                is ApiResult.Error -> snackbarHostState.showSnackbar(res.message)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.action_start_apk_build)) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IssuesTabContent(
    owner: String,
    repo: String,
    container: AppContainer,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    var issues by remember { mutableStateOf<List<GitHubIssue>>(emptyList()) }
    var selectedIssue by remember { mutableStateOf<GitHubIssue?>(null) }
    var comments by remember { mutableStateOf<List<com.githubmanager.shahid.app.core.network.IssueComment>>(emptyList()) }
    var showCreate by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }

    fun load() {
        scope.launch {
            when (val r = safeApiCall { container.apiService.listIssues(owner, repo) }) {
                is ApiResult.Success -> issues = r.data.filter { it.pullRequestRef == null }
                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
            }
        }
    }
    LaunchedEffect(owner, repo) { load() }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { showCreate = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_new_issue))
            }
        }
        selectedIssue?.let { issue ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("#${issue.number} ${issue.title}", fontWeight = FontWeight.Bold)
                        Text(issue.body.orEmpty())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val nextState = if (issue.state == "open") "closed" else "open"
                                    safeApiCall { container.apiService.updateIssue(owner, repo, issue.number, UpdateIssueRequest(state = nextState)) }
                                    selectedIssue = issue.copy(state = nextState)
                                    load()
                                }
                            }) { Text(if (issue.state == "open") stringResource(R.string.action_close_issue) else stringResource(R.string.action_reopen_issue)) }
                            OutlinedButton(onClick = { selectedIssue = null }) { Text(stringResource(R.string.action_close)) }
                        }
                        comments.forEach { c ->
                            Text("${c.user.login}: ${c.body}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = commentText, onValueChange = { commentText = it }, label = { Text("Comment") }, modifier = Modifier.weight(1f))
                            Button(enabled = commentText.isNotBlank(), onClick = {
                                scope.launch {
                                    safeApiCall { container.apiService.createIssueComment(owner, repo, issue.number, CreateCommentRequest(commentText)) }
                                    commentText = ""
                                    (safeApiCall { container.apiService.listIssueComments(owner, repo, issue.number) } as? ApiResult.Success)?.let { comments = it.data }
                                }
                            }) { Text(stringResource(R.string.action_send)) }
                        }
                    }
                }
            }
        }
        items(issues, key = { it.id }) { issue ->
            Card(
                onClick = {
                    selectedIssue = issue
                    scope.launch {
                        (safeApiCall { container.apiService.listIssueComments(owner, repo, issue.number) } as? ApiResult.Success)?.let { comments = it.data }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("#${issue.number} ${issue.title}", fontWeight = FontWeight.SemiBold)
                    Text("${issue.state.uppercase()} • by ${issue.user.login} • ${issue.labels.joinToString { it.name }}", style = MaterialTheme.typography.labelSmall)
                    LiveRelativeTimeText(isoTimestamp = issue.updatedAt)
                }
            }
        }
    }

    if (showCreate) {
        ModalBottomSheet(onDismissRequest = { showCreate = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.action_new_issue), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Button(enabled = title.isNotBlank(), onClick = {
                    scope.launch {
                        safeApiCall { container.apiService.createIssue(owner, repo, CreateIssueRequest(title, body)) }
                        title = ""; body = ""; showCreate = false; load()
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_create)) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PullRequestsTabContent(
    owner: String,
    repo: String,
    container: AppContainer,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    var pulls by remember { mutableStateOf<List<GitHubPullRequest>>(emptyList()) }
    var selectedPr by remember { mutableStateOf<GitHubPullRequest?>(null) }
    var prFiles by remember { mutableStateOf<List<com.githubmanager.shahid.app.core.network.CommitFileDiff>>(emptyList()) }
    var reviewBody by remember { mutableStateOf("") }
    var showMergeConfirm by remember { mutableStateOf(false) }

    fun load() {
        scope.launch {
            when (val r = safeApiCall { container.apiService.listPullRequests(owner, repo) }) {
                is ApiResult.Success -> pulls = r.data
                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
            }
        }
    }
    LaunchedEffect(owner, repo) { load() }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        selectedPr?.let { pr ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PR #${pr.number}: ${pr.title}", fontWeight = FontWeight.Bold)
                        Text("${pr.head.ref} -> ${pr.base.ref}", style = MaterialTheme.typography.labelMedium)
                        Text(pr.body.orEmpty())
                        prFiles.take(5).forEach { f ->
                            Text("${f.filename} (+${f.additions}/-${f.deletions})", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedTextField(value = reviewBody, onValueChange = { reviewBody = it }, label = { Text("Review comment") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch {
                                    safeApiCall { container.apiService.createPullReview(owner, repo, pr.number, CreatePullReviewRequest(reviewBody.ifBlank { "LGTM" }, "APPROVE")) }
                                    snackbarHostState.showSnackbar("Approved PR #${pr.number}")
                                }
                            }) { Text(stringResource(R.string.action_approve)) }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    safeApiCall { container.apiService.createPullReview(owner, repo, pr.number, CreatePullReviewRequest(reviewBody.ifBlank { "Changes requested" }, "REQUEST_CHANGES")) }
                                    snackbarHostState.showSnackbar("Requested changes")
                                }
                            }) { Text(stringResource(R.string.action_request_changes)) }
                            Button(onClick = { showMergeConfirm = true }) { Text(stringResource(R.string.action_merge)) }
                        }
                    }
                }
            }
        }
        items(pulls, key = { it.id }) { pr ->
            Card(
                onClick = {
                    selectedPr = pr
                    scope.launch {
                        (safeApiCall { container.apiService.listPullFiles(owner, repo, pr.number) } as? ApiResult.Success)?.let { prFiles = it.data }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("#${pr.number} ${pr.title}", fontWeight = FontWeight.SemiBold)
                    Text("${pr.head.ref} -> ${pr.base.ref} • by ${pr.user.login}", style = MaterialTheme.typography.labelSmall)
                    LiveRelativeTimeText(isoTimestamp = pr.updatedAt)
                }
            }
        }
    }

    if (showMergeConfirm && selectedPr != null) {
        ConfirmBottomSheet(
            title = stringResource(R.string.merge_pr_title),
            message = stringResource(R.string.merge_pr_message, selectedPr!!.number),
            confirmLabel = stringResource(R.string.action_merge),
            onConfirm = {
                scope.launch {
                    when (val r = safeApiCall { container.apiService.mergePullRequest(owner, repo, selectedPr!!.number, MergePullRequest()) }) {
                        is ApiResult.Success -> {
                            snackbarHostState.showSnackbar("Merged PR #${selectedPr!!.number}")
                            selectedPr = null
                            load()
                        }
                        is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                    }
                }
            },
            onDismiss = { showMergeConfirm = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReleasesTabContent(
    owner: String,
    repo: String,
    container: AppContainer,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var releases by remember { mutableStateOf<List<GitHubRelease>>(emptyList()) }
    var showCreate by remember { mutableStateOf(false) }
    var tag by remember { mutableStateOf("v1.0.0") }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var attachLatestApk by remember { mutableStateOf(true) }
    var releaseToDelete by remember { mutableStateOf<GitHubRelease?>(null) }

    fun load() {
        scope.launch {
            when (val r = container.actionsRepository.listReleases(owner, repo)) {
                is ApiResult.Success -> releases = r.data
                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
            }
        }
    }
    LaunchedEffect(owner, repo) { load() }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { showCreate = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_create_release))
            }
        }
        items(releases, key = { it.id }) { rel ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rel.tagName} • ${rel.name ?: rel.tagName}", fontWeight = FontWeight.Bold)
                            LiveRelativeTimeText(isoTimestamp = rel.publishedAt ?: rel.createdAt, showSecondaryIst = true)
                        }
                        IconButton(onClick = {
                            val shareUrl = rel.assets.firstOrNull { it.name.endsWith(".apk") }?.browserDownloadUrl ?: rel.htmlUrl
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareUrl)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share release link"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = stringResource(R.string.action_share))
                        }
                        IconButton(onClick = { releaseToDelete = rel }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (!rel.body.isNullOrBlank()) Text(rel.body, style = MaterialTheme.typography.bodySmall)
                    rel.assets.forEach { asset ->
                        Text("Asset: ${asset.name} (${asset.size / 1024} KB • ${asset.downloadCount} downloads)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showCreate) {
        ModalBottomSheet(onDismissRequest = { showCreate = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.action_create_release), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Tag (e.g. v1.0.0)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Release Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Release Notes") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.release_auto_attach_apk))
                    Switch(checked = attachLatestApk, onCheckedChange = { attachLatestApk = it })
                }
                Button(
                    enabled = tag.isNotBlank(),
                    onClick = {
                        showCreate = false
                        scope.launch {
                            when (val r = container.actionsRepository.createReleaseWithOptionalLatestApk(owner, repo, tag.trim(), title.ifBlank { tag }, notes, attachLatestApk)) {
                                is ApiResult.Success -> {
                                    snackbarHostState.showSnackbar("Published release ${r.data.tagName}")
                                    load()
                                }
                                is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.action_publish_release)) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    releaseToDelete?.let { rel ->
        ConfirmBottomSheet(
            title = stringResource(R.string.delete_release_title),
            message = stringResource(R.string.delete_release_message, rel.tagName),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                scope.launch {
                    container.actionsRepository.deleteRelease(owner, repo, rel.id)
                    load()
                }
            },
            onDismiss = { releaseToDelete = null }
        )
    }
}

@Composable
private fun RepoSettingsTabContent(
    owner: String,
    repoName: String,
    repoInfo: GitHubRepo?,
    container: AppContainer,
    snackbarHostState: SnackbarHostState,
    onRepoDeleted: () -> Unit,
    onRepoUpdated: (GitHubRepo) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember(repoInfo) { mutableStateOf(repoInfo?.name ?: repoName) }
    var description by remember(repoInfo) { mutableStateOf(repoInfo?.description.orEmpty()) }
    var defaultBranch by remember(repoInfo) { mutableStateOf(repoInfo?.defaultBranch ?: "main") }
    var topicsText by remember(repoInfo) { mutableStateOf(repoInfo?.topics?.joinToString(", ").orEmpty()) }
    var isPrivate by remember(repoInfo) { mutableStateOf(repoInfo?.private ?: false) }
    var isArchived by remember(repoInfo) { mutableStateOf(repoInfo?.archived ?: false) }
    var collaborators by remember { mutableStateOf<List<GitHubUser>>(emptyList()) }
    var inviteUsername by remember { mutableStateOf("") }
    var collaboratorToRemove by remember { mutableStateOf<GitHubUser?>(null) }
    var webhooks by remember { mutableStateOf<List<com.githubmanager.shahid.app.core.network.RepoWebhook>>(emptyList()) }
    var webhookUrl by remember { mutableStateOf("") }
    var rulesets by remember { mutableStateOf<List<com.githubmanager.shahid.app.core.network.RepoRuleset>>(emptyList()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun loadMeta() {
        scope.launch {
            (safeApiCall { container.apiService.listCollaborators(owner, repoName) } as? ApiResult.Success)?.let { collaborators = it.data }
            (safeApiCall { container.apiService.listWebhooks(owner, repoName) } as? ApiResult.Success)?.let { webhooks = it.data }
            (safeApiCall { container.apiService.listRulesets(owner, repoName) } as? ApiResult.Success)?.let { rulesets = it.data }
        }
    }
    LaunchedEffect(owner, repoName) { loadMeta() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.repo_settings_general), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Repository Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = defaultBranch, onValueChange = { defaultBranch = it }, label = { Text("Default Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = topicsText, onValueChange = { topicsText = it }, label = { Text("Topics (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.create_repo_private))
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.repo_settings_archived))
            Switch(checked = isArchived, onCheckedChange = { isArchived = it })
        }
        Button(
            onClick = {
                scope.launch {
                    val res = container.repoRepository.updateRepo(
                        owner, repoName,
                        UpdateRepoRequest(name = name.trim(), description = description, private = isPrivate, archived = isArchived, defaultBranch = defaultBranch.trim())
                    )
                    val topics = topicsText.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
                    container.repoRepository.updateTopics(owner, repoName, topics)
                    when (res) {
                        is ApiResult.Success -> {
                            onRepoUpdated(res.data)
                            snackbarHostState.showSnackbar("Repository settings saved")
                        }
                        is ApiResult.Error -> snackbarHostState.showSnackbar(res.message)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.action_save_settings)) }

        // Collaborators
        Text(stringResource(R.string.title_collaborators), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = inviteUsername, onValueChange = { inviteUsername = it }, label = { Text("GitHub username") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(enabled = inviteUsername.isNotBlank(), onClick = {
                scope.launch {
                    when (val r = safeApiCall { container.apiService.addCollaborator(owner, repoName, inviteUsername.trim(), CollaboratorInviteRequest()) }) {
                        is ApiResult.Success -> { inviteUsername = ""; loadMeta(); snackbarHostState.showSnackbar("Collaborator invited") }
                        is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                    }
                }
            }) { Text(stringResource(R.string.action_invite)) }
        }
        collaborators.forEach { user ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("@${user.login}")
                IconButton(onClick = { collaboratorToRemove = user }) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_remove), tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Webhooks
        Text(stringResource(R.string.title_webhooks), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = webhookUrl, onValueChange = { webhookUrl = it }, label = { Text("Payload URL") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(enabled = webhookUrl.startsWith("http"), onClick = {
                scope.launch {
                    safeApiCall { container.apiService.createWebhook(owner, repoName, CreateWebhookRequest(config = WebhookConfig(url = webhookUrl.trim()))) }
                    webhookUrl = ""; loadMeta()
                }
            }) { Text(stringResource(R.string.action_add)) }
        }
        webhooks.forEach { hook ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(hook.config.url, modifier = Modifier.weight(1f), maxLines = 1)
                OutlinedButton(onClick = {
                    scope.launch {
                        safeApiCall { container.apiService.testWebhook(owner, repoName, hook.id) }
                        snackbarHostState.showSnackbar("Webhook test delivery triggered")
                    }
                }) { Text(stringResource(R.string.action_test)) }
                IconButton(onClick = {
                    scope.launch {
                        safeApiCall { container.apiService.deleteWebhook(owner, repoName, hook.id) }
                        loadMeta()
                    }
                }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
            }
        }

        // Rulesets
        Text(stringResource(R.string.title_rulesets), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (rulesets.isEmpty()) {
            Text(stringResource(R.string.empty_rulesets), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            rulesets.forEach { rs ->
                Text("• ${rs.name} (${rs.target} • ${rs.enforcement})", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Danger zone: Delete repo (type-to-confirm center dialog)
        Button(
            onClick = { showDeleteDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.delete_repo_title)) }
        Spacer(Modifier.height(24.dp))
    }

    collaboratorToRemove?.let { user ->
        ConfirmBottomSheet(
            title = stringResource(R.string.remove_collaborator_title),
            message = stringResource(R.string.remove_collaborator_message, user.login),
            confirmLabel = stringResource(R.string.action_remove),
            isDestructive = true,
            onConfirm = {
                scope.launch {
                    safeApiCall { container.apiService.removeCollaborator(owner, repoName, user.login) }
                    loadMeta()
                }
            },
            onDismiss = { collaboratorToRemove = null }
        )
    }

    if (showDeleteDialog) {
        DeleteRepoConfirmDialog(
            repoName = repoName,
            onConfirmDelete = {
                scope.launch {
                    when (val r = container.repoRepository.deleteRepo(owner, repoName)) {
                        is ApiResult.Success -> onRepoDeleted()
                        is ApiResult.Error -> snackbarHostState.showSnackbar(r.message)
                    }
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
