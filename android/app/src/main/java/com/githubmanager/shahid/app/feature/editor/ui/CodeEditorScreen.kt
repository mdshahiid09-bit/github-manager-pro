package com.githubmanager.shahid.app.feature.editor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.storage.SettingsDataStore
import com.githubmanager.shahid.app.core.util.CodeFormatter
import com.githubmanager.shahid.app.core.util.YamlValidator
import com.githubmanager.shahid.app.feature.repos.data.RepoRepository
import kotlinx.coroutines.launch

data class EditorTab(
    val path: String,
    val branch: String,
    val content: String,
    val sha: String?,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val isDirty: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditorScreen(
    owner: String,
    repo: String,
    initialPath: String,
    initialBranch: String,
    repoRepository: RepoRepository,
    settingsDataStore: SettingsDataStore,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by settingsDataStore.settingsFlow.collectAsState(initial = com.githubmanager.shahid.app.core.storage.AppSettings())

    val tabs = remember { mutableStateListOf<EditorTab>() }
    var activeTabIndex by remember { mutableStateOf(0) }
    var fontSizeSp by remember { mutableFloatStateOf(13f) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showMarkdownPreview by remember { mutableStateOf(false) }
    var showCommitSheet by remember { mutableStateOf(false) }
    var commitMessage by remember { mutableStateOf("Update $initialPath") }
    var commitBranch by remember { mutableStateOf(initialBranch) }
    var conflictWarning by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(owner, repo, initialPath, initialBranch) {
        when (val res = repoRepository.getFileContent(owner, repo, initialPath, initialBranch)) {
            is ApiResult.Success -> {
                tabs.clear()
                tabs.add(EditorTab(initialPath, initialBranch, res.data.first, res.data.second))
            }
            is ApiResult.Error -> {
                tabs.clear()
                tabs.add(EditorTab(initialPath, initialBranch, "", null))
                if (res.code != 404) snackbarHostState.showSnackbar(res.message)
            }
        }
    }

    val currentTab = tabs.getOrNull(activeTabIndex)
    val isYaml = currentTab?.path?.endsWith(".yml") == true || currentTab?.path?.endsWith(".yaml") == true
    val isMarkdown = currentTab?.path?.endsWith(".md", ignoreCase = true) == true
    val yamlIssues = remember(currentTab?.content, isYaml) {
        if (isYaml && currentTab != null) YamlValidator.validate(currentTab.content) else emptyList()
    }

    fun updateActiveContent(newContent: String, pushUndo: Boolean = true) {
        val tab = tabs.getOrNull(activeTabIndex) ?: return
        if (tab.content == newContent) return
        val newUndo = if (pushUndo) (tab.undoStack + tab.content).takeLast(40) else tab.undoStack
        tabs[activeTabIndex] = tab.copy(content = newContent, undoStack = newUndo, redoStack = emptyList(), isDirty = true)
    }

    val mobileKeys = listOf("TAB", "{", "}", "(", ")", "[", "]", "<", ">", "=", ":", ";", "\"", "'", "/", "_", "-")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(currentTab?.path?.substringAfterLast('/') ?: initialPath, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(
                        enabled = currentTab?.undoStack?.isNotEmpty() == true,
                        onClick = {
                            val tab = currentTab ?: return@IconButton
                            val prev = tab.undoStack.lastOrNull() ?: return@IconButton
                            tabs[activeTabIndex] = tab.copy(
                                content = prev,
                                undoStack = tab.undoStack.dropLast(1),
                                redoStack = tab.redoStack + tab.content
                            )
                        }
                    ) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.action_undo)) }
                    IconButton(
                        enabled = currentTab?.redoStack?.isNotEmpty() == true,
                        onClick = {
                            val tab = currentTab ?: return@IconButton
                            val next = tab.redoStack.lastOrNull() ?: return@IconButton
                            tabs[activeTabIndex] = tab.copy(
                                content = next,
                                undoStack = tab.undoStack + tab.content,
                                redoStack = tab.redoStack.dropLast(1)
                            )
                        }
                    ) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.action_redo)) }
                    IconButton(onClick = { showFindReplace = !showFindReplace }) {
                        Icon(Icons.Default.FindReplace, contentDescription = stringResource(R.string.action_find_replace))
                    }
                    IconButton(onClick = {
                        currentTab?.let { updateActiveContent(CodeFormatter.format(it.path, it.content)) }
                    }) { Icon(Icons.Default.AutoFixHigh, contentDescription = stringResource(R.string.action_format)) }
                    if (isMarkdown) {
                        IconButton(onClick = { showMarkdownPreview = !showMarkdownPreview }) {
                            Icon(Icons.Default.Preview, contentDescription = stringResource(R.string.action_preview_markdown))
                        }
                    }
                    IconButton(onClick = {
                        commitMessage = "Update ${currentTab?.path ?: initialPath}"
                        showCommitSheet = true
                    }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.action_save)) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Multi-tab bar
            if (tabs.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tabs.indices.toList()) { idx ->
                        val tab = tabs[idx]
                        FilterChip(
                            selected = idx == activeTabIndex,
                            onClick = { activeTabIndex = idx },
                            label = { Text(tab.path.substringAfterLast('/') + if (tab.isDirty) " *" else "") },
                            trailingIcon = if (tabs.size > 1) {
                                {
                                    IconButton(onClick = {
                                        tabs.removeAt(idx)
                                        activeTabIndex = activeTabIndex.coerceAtMost((tabs.size - 1).coerceAtLeast(0))
                                    }) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close)) }
                                }
                            } else null
                        )
                    }
                }
            }

            if (showFindReplace && currentTab != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { findQuery = it },
                        label = { Text(stringResource(R.string.editor_find)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = replaceQuery,
                        onValueChange = { replaceQuery = it },
                        label = { Text(stringResource(R.string.editor_replace)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = findQuery.isNotEmpty(),
                        onClick = {
                            updateActiveContent(currentTab.content.replace(findQuery, replaceQuery))
                        }
                    ) { Text(stringResource(R.string.action_replace_all)) }
                }
            }

            if (yamlIssues.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "YAML Line ${yamlIssues.first().line}: ${yamlIssues.first().message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            if (showMarkdownPreview && currentTab != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentTab.content.lines().forEach { line ->
                        when {
                            line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            line.startsWith("- ") || line.startsWith("* ") -> Text("• ${line.drop(2)}", style = MaterialTheme.typography.bodyMedium)
                            else -> Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (currentTab != null) {
                val verticalScroll = rememberScrollState()
                val horizontalScroll = rememberScrollState()
                val lineCount = currentTab.content.lines().size.coerceAtLeast(1)
                val highlightTransformation = remember(currentTab.path) {
                    VisualTransformation { text ->
                        TransformedText(
                            SyntaxHighlighter.highlight(currentTab.path, text.text),
                            OffsetMapping.Identity
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                fontSizeSp = (fontSizeSp * zoom).coerceIn(10f, 24f)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(verticalScroll)
                            .padding(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(42.dp)
                                .padding(end = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            for (i in 1..lineCount) {
                                Text(
                                    text = i.toString(),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.45f).sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        BasicTextField(
                            value = currentTab.content,
                            onValueChange = { updateActiveContent(it) },
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.45f).sp,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            visualTransformation = highlightTransformation,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .horizontalScroll(horizontalScroll)
                        )
                    }
                }
            }

            // Mobile quick symbol bar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(mobileKeys) { key ->
                    AssistChip(
                        onClick = {
                            val insert = if (key == "TAB") "    " else key
                            currentTab?.let { updateActiveContent(it.content + insert) }
                        },
                        label = { Text(key, fontFamily = FontFamily.Monospace) }
                    )
                }
            }
        }
    }

    if (showCommitSheet && currentTab != null) {
        ModalBottomSheet(onDismissRequest = { showCommitSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.commit_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    label = { Text(stringResource(R.string.commit_message_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commitBranch,
                    onValueChange = { commitBranch = it },
                    label = { Text(stringResource(R.string.commit_branch_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                conflictWarning?.let { warn ->
                    Text(warn, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                    OutlinedButton(onClick = { showCommitSheet = false }) { Text(stringResource(R.string.action_cancel)) }
                    Button(
                        enabled = commitMessage.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val res = repoRepository.commitFile(
                                    owner = owner,
                                    repo = repo,
                                    path = currentTab.path,
                                    branch = commitBranch,
                                    content = currentTab.content,
                                    sha = currentTab.sha,
                                    commitMessage = commitMessage,
                                    authorName = settings.commitAuthorName,
                                    authorEmail = settings.commitAuthorEmail,
                                    checkConflict = true
                                )
                                when (res) {
                                    is ApiResult.Success -> {
                                        val isQueued = res.data == "QUEUED_OFFLINE"
                                        tabs[activeTabIndex] = currentTab.copy(
                                            sha = if (isQueued) currentTab.sha else res.data,
                                            isDirty = false
                                        )
                                        conflictWarning = null
                                        showCommitSheet = false
                                        snackbarHostState.showSnackbar(
                                            if (isQueued) "Offline: queued commit in Sync Queue." else "Committed to $commitBranch"
                                        )
                                    }
                                    is ApiResult.Error -> {
                                        if (res.isConflict) {
                                            conflictWarning = res.message
                                        } else {
                                            showCommitSheet = false
                                            if (res.code != 404) snackbarHostState.showSnackbar(res.message)
                                        }
                                    }
                                }
                            }
                        }
                    ) { Text(stringResource(R.string.action_commit_push)) }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
