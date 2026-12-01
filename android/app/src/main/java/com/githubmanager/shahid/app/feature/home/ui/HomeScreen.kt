package com.githubmanager.shahid.app.feature.home.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.security.StoredAccount
import com.githubmanager.shahid.app.core.storage.BuildHistoryEntity
import com.githubmanager.shahid.app.core.storage.CachedRepoEntity
import com.githubmanager.shahid.app.core.ui.EmptyStateView
import com.githubmanager.shahid.app.core.ui.LiveRelativeTimeText
import com.githubmanager.shahid.app.feature.actions.data.ActionsRepository
import com.githubmanager.shahid.app.feature.repos.ui.ReposViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    activeAccount: StoredAccount?,
    reposViewModel: ReposViewModel,
    actionsRepository: ActionsRepository,
    pendingSyncCount: Int,
    onOpenAccountSwitcher: () -> Unit,
    onCreateRepo: () -> Unit,
    onOpenRepo: (String, String) -> Unit,
    onOpenActionsTab: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenGists: () -> Unit,
    onOpenOrgs: () -> Unit,
    onOpenSshGpg: () -> Unit,
    onOpenPackages: () -> Unit,
    onOpenSyncQueue: () -> Unit
) {
    val repos by reposViewModel.filteredRepos.collectAsState()
    val latestBuild by actionsRepository.observeLatestBuild().collectAsState(initial = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(Icons.Default.Notifications, contentDescription = stringResource(R.string.nav_notifications))
                    }
                    IconButton(onClick = onOpenAccountSwitcher) {
                        if (activeAccount?.avatarUrl?.isNotBlank() == true) {
                            AsyncImage(
                                model = activeAccount.avatarUrl,
                                contentDescription = stringResource(R.string.cd_switch_account),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(Icons.Default.Group, contentDescription = stringResource(R.string.cd_switch_account))
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_welcome, activeAccount?.displayName ?: "Developer"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Quick Actions
            item {
                Text(stringResource(R.string.home_quick_actions), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        AssistChip(
                            onClick = onCreateRepo,
                            label = { Text(stringResource(R.string.action_create_repo)) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                val first = repos.firstOrNull()
                                if (first != null) onOpenRepo(first.ownerLogin, first.name) else onCreateRepo()
                            },
                            label = { Text(stringResource(R.string.action_new_file)) },
                            leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenActionsTab,
                            label = { Text(stringResource(R.string.action_run_workflow)) },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenSyncQueue,
                            label = { Text(stringResource(R.string.home_sync_queue_badge, pendingSyncCount)) },
                            leadingIcon = { Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenGists,
                            label = { Text(stringResource(R.string.title_gists)) },
                            leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenOrgs,
                            label = { Text(stringResource(R.string.title_organizations)) },
                            leadingIcon = { Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenSshGpg,
                            label = { Text(stringResource(R.string.title_ssh_gpg)) },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPackages,
                            label = { Text(stringResource(R.string.title_packages)) },
                            leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }

            // Latest Build Status Card
            item {
                LatestBuildCard(latestBuild = latestBuild, onClick = onOpenActionsTab)
            }

            // Recent Repositories
            item {
                Text(stringResource(R.string.home_recent_repos), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            if (repos.isEmpty()) {
                item {
                    EmptyStateView(
                        title = stringResource(R.string.empty_repos_title),
                        subtitle = stringResource(R.string.empty_repos_subtitle),
                        actionLabel = stringResource(R.string.action_create_repo),
                        onAction = onCreateRepo
                    )
                }
            } else {
                items(repos.take(6), key = { it.id }) { repo ->
                    RecentRepoRow(repo = repo, onClick = { onOpenRepo(repo.ownerLogin, repo.name) })
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun LatestBuildCard(latestBuild: BuildHistoryEntity?, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_latest_build), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (latestBuild == null) {
                    Text(stringResource(R.string.home_no_builds_yet), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text("${latestBuild.repoFullName} • ${latestBuild.workflowName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${latestBuild.status.uppercase()} (${latestBuild.conclusion ?: "running"}) • ${latestBuild.branch}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LiveRelativeTimeText(isoTimestamp = latestBuild.updatedAt, showSecondaryIst = true)
                }
            }
        }
    }
}

@Composable
private fun RecentRepoRow(repo: CachedRepoEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(repo.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (repo.isPrivate) stringResource(R.string.label_private) else stringResource(R.string.label_public),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (repo.description.isNotBlank()) {
                Text(repo.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (repo.language.isNotBlank()) {
                    Text(repo.language, style = MaterialTheme.typography.labelSmall)
                }
                Text("★ ${repo.stargazersCount}", style = MaterialTheme.typography.labelSmall)
                LiveRelativeTimeText(isoTimestamp = repo.updatedAt)
            }
        }
    }
}
