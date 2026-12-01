package com.githubmanager.shahid.app.core.storage

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_repos")
data class CachedRepoEntity(
    @PrimaryKey val id: Long,
    val accountId: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val ownerAvatarUrl: String,
    val description: String,
    val isPrivate: Boolean,
    val isArchived: Boolean,
    val isFork: Boolean,
    val defaultBranch: String,
    val language: String,
    val stargazersCount: Int,
    val forksCount: Int,
    val openIssuesCount: Int,
    val updatedAt: String,
    val htmlUrl: String,
    val isFavorite: Boolean = false
)

@Entity(tableName = "cached_files", primaryKeys = ["repoFullName", "branch", "path"])
data class CachedFileEntity(
    val repoFullName: String,
    val branch: String,
    val path: String,
    val sha: String,
    val content: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "pending_operations")
data class PendingOperationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val operationType: String, // CREATE_OR_UPDATE_FILE, DELETE_FILE, CREATE_ISSUE, CREATE_COMMENT
    val repoFullName: String,
    val branch: String,
    val path: String,
    val payloadJson: String,
    val commitMessage: String,
    val createdAtMillis: Long,
    val retryCount: Int = 0,
    val lastError: String? = null
)

@Entity(tableName = "build_history")
data class BuildHistoryEntity(
    @PrimaryKey val runId: Long,
    val accountId: Long,
    val repoFullName: String,
    val workflowName: String,
    val branch: String,
    val status: String,
    val conclusion: String?,
    val updatedAt: String,
    val htmlUrl: String,
    val notified: Boolean = false
)
