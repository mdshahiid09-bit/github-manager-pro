package com.githubmanager.shahid.app.feature.repos.data

import android.util.Base64
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.CommitAuthorInfo
import com.githubmanager.shahid.app.core.network.CreateRepoRequest
import com.githubmanager.shahid.app.core.network.DeleteFileRequest
import com.githubmanager.shahid.app.core.network.GitHubApiService
import com.githubmanager.shahid.app.core.network.GitHubRepo
import com.githubmanager.shahid.app.core.network.PutFileRequest
import com.githubmanager.shahid.app.core.network.RepoContentItem
import com.githubmanager.shahid.app.core.network.TopicsRequest
import com.githubmanager.shahid.app.core.network.UpdateRepoRequest
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.security.AccountManager
import com.githubmanager.shahid.app.core.storage.CachedFileEntity
import com.githubmanager.shahid.app.core.storage.CachedRepoEntity
import com.githubmanager.shahid.app.core.storage.FileCacheDao
import com.githubmanager.shahid.app.core.storage.PendingOperationDao
import com.githubmanager.shahid.app.core.storage.PendingOperationEntity
import com.githubmanager.shahid.app.core.storage.RepoDao
import com.githubmanager.shahid.app.core.worker.QueuedFilePayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RepoRepository(
    private val api: GitHubApiService,
    private val repoDao: RepoDao,
    private val fileCacheDao: FileCacheDao,
    private val pendingOpDao: PendingOperationDao,
    private val accountManager: AccountManager,
    private val json: Json
) {
    fun observeCachedRepos(): Flow<List<CachedRepoEntity>> {
        val accountId = accountManager.activeAccount.value?.id ?: return flowOf(emptyList())
        return repoDao.observeRepos(accountId)
    }

    suspend fun fetchRepos(sort: String = "updated", page: Int = 1): ApiResult<List<GitHubRepo>> {
        val res = safeApiCall(onUnauthorized = { accountManager.markSessionExpired() }) {
            api.listUserRepos(sort = sort, page = page, perPage = 30)
        }
        val accountId = accountManager.activeAccount.value?.id
        if (res is ApiResult.Success && accountId != null) {
            val entities = res.data.map { repo ->
                val existing = repoDao.getRepo(accountId, repo.fullName)
                CachedRepoEntity(
                    id = repo.id,
                    accountId = accountId,
                    name = repo.name,
                    fullName = repo.fullName,
                    ownerLogin = repo.owner.login,
                    ownerAvatarUrl = repo.owner.avatarUrl,
                    description = repo.description.orEmpty(),
                    isPrivate = repo.private,
                    isArchived = repo.archived,
                    isFork = repo.fork,
                    defaultBranch = repo.defaultBranch,
                    language = repo.language.orEmpty(),
                    stargazersCount = repo.stargazersCount,
                    forksCount = repo.forksCount,
                    openIssuesCount = repo.openIssuesCount,
                    updatedAt = repo.updatedAt,
                    htmlUrl = repo.htmlUrl,
                    isFavorite = existing?.isFavorite ?: false
                )
            }
            repoDao.upsertAll(entities)
        }
        return res
    }

    suspend fun toggleFavorite(repoId: Long, isFavorite: Boolean) {
        repoDao.setFavorite(repoId, isFavorite)
    }

    suspend fun createRepo(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignoreTemplate: String?,
        licenseTemplate: String?,
        starterTemplate: String? // "Android", "Web", or null
    ): ApiResult<GitHubRepo> {
        val res = safeApiCall {
            api.createRepo(
                CreateRepoRequest(
                    name = name.trim(),
                    description = description.trim(),
                    private = isPrivate,
                    autoInit = autoInit || starterTemplate != null,
                    gitignoreTemplate = gitignoreTemplate?.takeIf { it.isNotBlank() && it != "None" },
                    licenseTemplate = licenseTemplate?.takeIf { it.isNotBlank() && it != "None" }
                )
            )
        }
        if (res is ApiResult.Success && !starterTemplate.isNullOrBlank() && starterTemplate != "None") {
            val repo = res.data
            applyStarterTemplate(repo.owner.login, repo.name, repo.defaultBranch, starterTemplate)
        }
        return res
    }

    private suspend fun applyStarterTemplate(owner: String, repo: String, branch: String, template: String) {
        val files = when (template) {
            "Android" -> mapOf(
                "settings.gradle.kts" to "rootProject.name = \"$repo\"\ninclude(\":app\")\n",
                "app/build.gradle.kts" to "plugins {\n    id(\"com.android.application\")\n    id(\"org.jetbrains.kotlin.android\")\n}\nandroid {\n    namespace = \"com.example.${repo.lowercase().replace("-", "")}\"\n    compileSdk = 35\n    defaultConfig {\n        minSdk = 26\n        targetSdk = 35\n    }\n}\n"
            )
            "Web" -> mapOf(
                "index.html" to "<!DOCTYPE html>\n<html lang=\"en\">\n<head><meta charset=\"UTF-8\"><title>$repo</title></head>\n<body><h1>$repo</h1><script type=\"module\" src=\"/src/main.ts\"></script></body>\n</html>\n",
                "src/main.ts" to "console.log('Hello from $repo');\n"
            )
            else -> emptyMap()
        }
        for ((path, content) in files) {
            val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            safeApiCall {
                api.createOrUpdateFile(
                    owner, repo, path,
                    PutFileRequest(message = "Initialize $template starter template: $path", content = encoded, branch = branch)
                )
            }
        }
    }

    suspend fun getRepo(owner: String, repo: String) = safeApiCall { api.getRepo(owner, repo) }

    suspend fun updateRepo(owner: String, repo: String, request: UpdateRepoRequest) =
        safeApiCall { api.updateRepo(owner, repo, request) }

    suspend fun updateTopics(owner: String, repo: String, topics: List<String>) =
        safeApiCall { api.replaceTopics(owner, repo, TopicsRequest(topics)) }

    suspend fun deleteRepo(owner: String, repo: String): ApiResult<Unit> {
        val res = safeApiCall { api.deleteRepo(owner, repo) }
        if (res is ApiResult.Success) {
            accountManager.activeAccount.value?.id?.let { repoDao.deleteRepo(it, "$owner/$repo") }
        }
        return res
    }

    suspend fun forkRepo(owner: String, repo: String) = safeApiCall { api.forkRepo(owner, repo) }

    suspend fun listContents(owner: String, repo: String, path: String, branch: String): ApiResult<List<RepoContentItem>> =
        safeApiCall { api.getDirectoryContents(owner, repo, path, branch) }

    suspend fun getFileContent(owner: String, repo: String, path: String, branch: String): ApiResult<Pair<String, String>> {
        val res = safeApiCall { api.getFileContent(owner, repo, path, branch) }
        return when (res) {
            is ApiResult.Success -> {
                val rawB64 = res.data.content.orEmpty().replace("\n", "")
                val decoded = if (rawB64.isNotBlank()) String(Base64.decode(rawB64, Base64.DEFAULT), Charsets.UTF_8) else ""
                fileCacheDao.upsert(
                    CachedFileEntity("$owner/$repo", branch, path, res.data.sha, decoded, System.currentTimeMillis())
                )
                ApiResult.Success(decoded to res.data.sha)
            }
            is ApiResult.Error -> {
                val cached = fileCacheDao.getFile("$owner/$repo", branch, path)
                if (res.isNetworkError && cached != null) {
                    ApiResult.Success(cached.content to cached.sha)
                } else {
                    res
                }
            }
        }
    }

    suspend fun commitFile(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        content: String,
        sha: String?,
        commitMessage: String,
        authorName: String,
        authorEmail: String,
        checkConflict: Boolean = true,
        queueIfOffline: Boolean = true
    ): ApiResult<String> {
        if (checkConflict && !sha.isNullOrBlank()) {
            val remoteCheck = safeApiCall { api.getFileContent(owner, repo, path, branch) }
            if (remoteCheck is ApiResult.Success && remoteCheck.data.sha != sha) {
                return ApiResult.Error(
                    code = 409,
                    message = "Remote file changed since you opened it (non-fast-forward). Reload latest changes before committing.",
                    isConflict = true
                )
            }
        }
        val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val author = if (authorName.isNotBlank() && authorEmail.isNotBlank()) CommitAuthorInfo(authorName, authorEmail) else null
        val res = safeApiCall {
            api.createOrUpdateFile(
                owner, repo, path,
                PutFileRequest(
                    message = commitMessage,
                    content = encoded,
                    branch = branch,
                    sha = sha,
                    committer = author,
                    author = author
                )
            )
        }
        return when (res) {
            is ApiResult.Success -> {
                val newSha = res.data.content?.sha.orEmpty()
                fileCacheDao.upsert(CachedFileEntity("$owner/$repo", branch, path, newSha, content, System.currentTimeMillis()))
                ApiResult.Success(newSha)
            }
            is ApiResult.Error -> {
                if (res.isNetworkError && queueIfOffline) {
                    val accountId = accountManager.activeAccount.value?.id ?: 0L
                    pendingOpDao.insert(
                        PendingOperationEntity(
                            accountId = accountId,
                            operationType = "CREATE_OR_UPDATE_FILE",
                            repoFullName = "$owner/$repo",
                            branch = branch,
                            path = path,
                            payloadJson = json.encodeToString(QueuedFilePayload(content, sha)),
                            commitMessage = commitMessage,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                    ApiResult.Success("QUEUED_OFFLINE")
                } else {
                    res
                }
            }
        }
    }

    suspend fun deleteFile(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        sha: String,
        commitMessage: String
    ): ApiResult<Unit> = safeApiCall {
        api.deleteFile(owner, repo, path, DeleteFileRequest(commitMessage, sha, branch))
    }

    suspend fun renameFile(
        owner: String,
        repo: String,
        oldPath: String,
        newPath: String,
        branch: String,
        sha: String,
        content: String,
        authorName: String,
        authorEmail: String
    ): ApiResult<Unit> {
        val createRes = commitFile(owner, repo, newPath, branch, content, null, "Rename $oldPath to $newPath", authorName, authorEmail, checkConflict = false)
        if (createRes is ApiResult.Error) return createRes
        return deleteFile(owner, repo, oldPath, branch, sha, "Remove old path $oldPath after rename")
    }
}
