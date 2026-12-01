package com.githubmanager.shahid.app.feature.repos.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ForkRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.storage.CachedRepoEntity
import com.githubmanager.shahid.app.core.ui.DeleteRepoConfirmDialog
import com.githubmanager.shahid.app.core.ui.EmptyStateView
import com.githubmanager.shahid.app.core.ui.FullErrorScreen
import com.githubmanager.shahid.app.core.ui.LiveRelativeTimeText
import com.githubmanager.shahid.app.core.ui.ShimmerListPlaceholder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ReposListScreen(
    viewModel: ReposViewModel,
    onCreateRepo: () -> Unit,
    onOpenRepo: (String, String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val repos by viewModel.filteredRepos.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var repoToDelete by remember { mutableStateOf<CachedRepoEntity?>(null) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= (repos.size - 3).coerceAtLeast(0) && state.hasNextPage && !state.isLoadingMore
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadNextPage()
    }

    LaunchedEffect(state.errorMessage, state.statusMessage) {
        state.errorMessage?.let { msg ->
            val res = snackbarHostState.showSnackbar(msg, actionLabel = "Retry")
            if (res == SnackbarResult.ActionPerformed) viewModel.refresh()
            viewModel.clearStatus()
        }
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_repos), fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateRepo) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_create_repo))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChanged,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.repos_search_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RepoFilter.entries) { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { viewModel.onFilterChanged(filter) },
                        label = { Text(filter.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
                items(RepoSort.entries) { sort ->
                    FilterChip(
                        selected = state.sort == sort,
                        onClick = { viewModel.onSortChanged(sort) },
                        label = { Text("Sort: ${sort.name.lowercase()}") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            when {
                state.isLoading && repos.isEmpty() -> ShimmerListPlaceholder()
                state.errorMessage != null && repos.isEmpty() -> FullErrorScreen(state.errorMessage.orEmpty(), onRetry = viewModel::refresh)
                repos.isEmpty() -> EmptyStateView(
                    title = stringResource(R.string.empty_repos_title),
                    subtitle = stringResource(R.string.empty_repos_subtitle),
                    actionLabel = stringResource(R.string.action_create_repo),
                    onAction = onCreateRepo
                )
                else -> {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(repos, key = { it.id }) { repo ->
                            var showMenu by remember { mutableStateOf(false) }
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.StartToEnd) {
                                        viewModel.toggleFavorite(repo)
                                    } else if (value == SwipeToDismissBoxValue.EndToStart) {
                                        repoToDelete = repo
                                    }
                                    false
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {}
                            ) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { onOpenRepo(repo.ownerLogin, repo.name) },
                                            onLongClick = { showMenu = true }
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(repo.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = buildString {
                                                        append(if (repo.isPrivate) "Private" else "Public")
                                                        if (repo.isArchived) append(" • Archived")
                                                        if (repo.language.isNotBlank()) append(" • ${repo.language}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { viewModel.toggleFavorite(repo) }) {
                                                Icon(
                                                    imageVector = if (repo.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                                    contentDescription = stringResource(R.string.cd_favorite_repo),
                                                    tint = if (repo.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (repo.description.isNotBlank()) {
                                            Text(repo.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("★ ${repo.stargazersCount}", style = MaterialTheme.typography.labelSmall)
                                            Text("⑂ ${repo.forksCount}", style = MaterialTheme.typography.labelSmall)
                                            LiveRelativeTimeText(isoTimestamp = repo.updatedAt)
                                        }
                                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_toggle_favorite)) },
                                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                                                onClick = {
                                                    viewModel.toggleFavorite(repo)
                                                    showMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_fork_repo)) },
                                                leadingIcon = { Icon(Icons.Default.ForkRight, contentDescription = null) },
                                                onClick = {
                                                    viewModel.forkRepo(repo.ownerLogin, repo.name)
                                                    showMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_delete)) },
                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    repoToDelete = repo
                                                    showMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    repoToDelete?.let { target ->
        DeleteRepoConfirmDialog(
            repoName = target.name,
            onConfirmDelete = { viewModel.deleteRepo(target.ownerLogin, target.name) },
            onDismiss = { repoToDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRepoScreen(
    viewModel: ReposViewModel,
    onBack: () -> Unit,
    onCreated: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var initReadme by remember { mutableStateOf(true) }
    var selectedGitignore by remember { mutableStateOf("None") }
    var selectedLicense by remember { mutableStateOf("None") }
    var selectedTemplate by remember { mutableStateOf("None") }
    val state by viewModel.uiState.collectAsState()

    val gitignores = listOf("None", "Android", "Kotlin", "Node", "Python", "Java")
    val licenses = listOf("None", "mit", "apache-2.0", "gpl-3.0")
    val templates = listOf("None", "Android", "Web")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_repo_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.create_repo_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.create_repo_description)) },
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.create_repo_private))
                Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.create_repo_readme))
                Switch(checked = initReadme, onCheckedChange = { initReadme = it })
            }

            Text(stringResource(R.string.create_repo_gitignore), style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(gitignores) { item ->
                    FilterChip(selected = selectedGitignore == item, onClick = { selectedGitignore = item }, label = { Text(item) })
                }
            }

            Text(stringResource(R.string.create_repo_license), style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(licenses) { item ->
                    FilterChip(selected = selectedLicense == item, onClick = { selectedLicense = item }, label = { Text(item.uppercase()) })
                }
            }

            Text(stringResource(R.string.create_repo_template), style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(templates) { item ->
                    FilterChip(selected = selectedTemplate == item, onClick = { selectedTemplate = item }, label = { Text(item) })
                }
            }

            state.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    viewModel.createRepo(
                        name = name,
                        description = description,
                        isPrivate = isPrivate,
                        autoInit = initReadme,
                        gitignore = selectedGitignore.takeIf { it != "None" },
                        license = selectedLicense.takeIf { it != "None" },
                        starterTemplate = selectedTemplate.takeIf { it != "None" },
                        onCreated = onCreated
                    )
                },
                enabled = name.isNotBlank() && !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_create_repo))
            }
        }
    }
}
