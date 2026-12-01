package com.githubmanager.shahid.app.feature.actions.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.CreateReleaseRequest
import com.githubmanager.shahid.app.core.network.GitHubApiService
import com.githubmanager.shahid.app.core.network.GitHubRelease
import com.githubmanager.shahid.app.core.network.PutFileRequest
import com.githubmanager.shahid.app.core.network.WorkflowArtifact
import com.githubmanager.shahid.app.core.network.WorkflowDispatchRequest
import com.githubmanager.shahid.app.core.network.WorkflowItem
import com.githubmanager.shahid.app.core.network.WorkflowJob
import com.githubmanager.shahid.app.core.network.WorkflowRun
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.security.AccountManager
import com.githubmanager.shahid.app.core.storage.BuildHistoryDao
import com.githubmanager.shahid.app.core.storage.BuildHistoryEntity
import com.githubmanager.shahid.app.core.util.AndroidBuildConfig
import com.githubmanager.shahid.app.core.util.WorkflowYamlGenerator
import com.githubmanager.shahid.app.core.util.ZipHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class ActionsRepository(
    private val context: Context,
    private val api: GitHubApiService,
    private val buildHistoryDao: BuildHistoryDao,
    private val accountManager: AccountManager
) {
    private val noRedirectAuthClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    private val cleanDownloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun fetchGitHubRedirectedBytes(url: String): ApiResult<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val token = accountManager.getActiveToken()
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "GitHubManagerPro-Android/1.0")
            if (!token.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
            }
            noRedirectAuthClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code in listOf(301, 302, 303, 307, 308)) {
                    val location = resp.header("Location")
                        ?: return@withContext ApiResult.Error(resp.code, "Redirect missing Location header")
                    cleanDownloadClient.newCall(Request.Builder().url(location).build()).execute().use { cdnResp ->
                        if (cdnResp.isSuccessful) {
                            ApiResult.Success(cdnResp.body?.bytes() ?: ByteArray(0))
                        } else {
                            ApiResult.Error(cdnResp.code, "Download failed (${cdnResp.code})")
                        }
                    }
                } else if (resp.isSuccessful) {
                    ApiResult.Success(resp.body?.bytes() ?: ByteArray(0))
                } else {
                    ApiResult.Error(resp.code, "GitHub download error (${resp.code})")
                }
            }
        } catch (e: Exception) {
            ApiResult.Error(-1, e.localizedMessage ?: "Download failed", isNetworkError = true)
        }
    }

    private fun copyToPublicDownloads(file: File, mimeType: String) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/GitHubManagerPro")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { it.copyTo(out) }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val pubDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GitHubManagerPro").apply { mkdirs() }
                file.copyTo(File(pubDir, file.name), overwrite = true)
            }
        }
    }

    fun observeLatestBuild(): Flow<BuildHistoryEntity?> {
        val accountId = accountManager.activeAccount.value?.id ?: return flowOf(null)
        return buildHistoryDao.observeLatest(accountId)
    }

    suspend fun listWorkflows(owner: String, repo: String): ApiResult<List<WorkflowItem>> {
        return when (val res = safeApiCall { api.listWorkflows(owner, repo) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.workflows)
            is ApiResult.Error -> res
        }
    }

    suspend fun listRuns(owner: String, repo: String, page: Int = 1): ApiResult<List<WorkflowRun>> {
        return when (val res = safeApiCall { api.listWorkflowRuns(owner, repo, page = page) }) {
            is ApiResult.Success -> {
                val accountId = accountManager.activeAccount.value?.id
                res.data.workflowRuns.firstOrNull()?.let { latest ->
                    if (accountId != null) {
                        buildHistoryDao.upsert(
                            BuildHistoryEntity(
                                runId = latest.id,
                                accountId = accountId,
                                repoFullName = "$owner/$repo",
                                workflowName = latest.name ?: latest.displayTitle ?: "Workflow",
                                branch = latest.headBranch ?: "main",
                                status = latest.status,
                                conclusion = latest.conclusion,
                                updatedAt = latest.updatedAt,
                                htmlUrl = latest.htmlUrl
                            )
                        )
                    }
                }
                ApiResult.Success(res.data.workflowRuns, res.pagination)
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun getRun(owner: String, repo: String, runId: Long) =
        safeApiCall { api.getWorkflowRun(owner, repo, runId) }

    suspend fun getRunJobs(owner: String, repo: String, runId: Long): ApiResult<List<WorkflowJob>> {
        return when (val res = safeApiCall { api.getWorkflowRunJobs(owner, repo, runId) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.jobs)
            is ApiResult.Error -> res
        }
    }

    suspend fun getJobLogs(owner: String, repo: String, jobId: Long): ApiResult<String> {
        val url = "https://api.github.com/repos/$owner/$repo/actions/jobs/$jobId/logs"
        return when (val res = fetchGitHubRedirectedBytes(url)) {
            is ApiResult.Success -> ApiResult.Success(String(res.data, Charsets.UTF_8))
            is ApiResult.Error -> res
        }
    }

    suspend fun dispatchWorkflow(owner: String, repo: String, workflowId: String, branch: String, inputs: Map<String, String>) =
        safeApiCall { api.dispatchWorkflow(owner, repo, workflowId, WorkflowDispatchRequest(branch, inputs)) }

    suspend fun rerunWorkflow(owner: String, repo: String, runId: Long) =
        safeApiCall { api.rerunWorkflow(owner, repo, runId) }

    suspend fun cancelRun(owner: String, repo: String, runId: Long) =
        safeApiCall { api.cancelWorkflowRun(owner, repo, runId) }

    suspend fun listArtifacts(owner: String, repo: String, runId: Long): ApiResult<List<WorkflowArtifact>> {
        return when (val res = safeApiCall { api.listRunArtifacts(owner, repo, runId) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.artifacts)
            is ApiResult.Error -> res
        }
    }

    suspend fun downloadArtifactToCache(artifact: WorkflowArtifact): ApiResult<File> {
        return when (val res = fetchGitHubRedirectedBytes(artifact.archiveDownloadUrl)) {
            is ApiResult.Success -> {
                val outDir = File(context.cacheDir, "downloads").apply { mkdirs() }
                val bytes = res.data
                val apkFile = ZipHelper.extractFirstApk(bytes, outDir)
                val finalFile = apkFile ?: File(outDir, "${artifact.name}.zip").apply { writeBytes(bytes) }
                val mime = if (finalFile.name.endsWith(".apk", true)) "application/vnd.android.package-archive" else "application/zip"
                copyToPublicDownloads(finalFile, mime)
                ApiResult.Success(finalFile)
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun downloadUrlToCache(url: String, fileName: String): ApiResult<File> {
        return when (val res = fetchGitHubRedirectedBytes(url)) {
            is ApiResult.Success -> {
                val outDir = File(context.cacheDir, "downloads").apply { mkdirs() }
                val outFile = File(outDir, fileName).apply { writeBytes(res.data) }
                val mime = if (fileName.endsWith(".apk", true)) "application/vnd.android.package-archive" else "application/octet-stream"
                copyToPublicDownloads(outFile, mime)
                ApiResult.Success(outFile)
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun ensureAndRunAndroidApkBuild(
        owner: String,
        repo: String,
        branch: String,
        overrideConfig: AndroidBuildConfig? = null
    ): ApiResult<String> {
        val existingWorkflows = (listWorkflows(owner, repo) as? ApiResult.Success)?.data.orEmpty()
        val existingPaths = existingWorkflows.map { it.path }

        val gradleContent = (safeApiCall { api.getFileContent(owner, repo, "app/build.gradle.kts", branch) } as? ApiResult.Success)
            ?.data?.content?.replace("\n", "")
            ?.let { runCatching { String(Base64.decode(it, Base64.DEFAULT), Charsets.UTF_8) }.getOrNull() }

        val detected = WorkflowYamlGenerator.detectAndroidConfig(gradleContent).copy(defaultBranch = branch)
        val finalConfig = overrideConfig ?: detected

        val generated = WorkflowYamlGenerator.generateAndroidBuildWorkflow(finalConfig, existingPaths)
        val alreadyHasTarget = existingPaths.any { it == generated.filePath }
        if (!alreadyHasTarget) {
            val encoded = Base64.encodeToString(generated.yamlContent.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val commitRes = safeApiCall {
                api.createOrUpdateFile(
                    owner, repo, generated.filePath,
                    PutFileRequest(
                        message = "Add GitHub Manager Pro Android APK build workflow",
                        content = encoded,
                        branch = branch
                    )
                )
            }
            if (commitRes is ApiResult.Error) return commitRes
        }

        val workflowFileName = generated.filePath.substringAfterLast('/')
        val dispatchRes = dispatchWorkflow(
            owner, repo, workflowFileName, branch,
            mapOf(
                "variant" to finalConfig.variant,
                "module" to finalConfig.moduleName,
                "jdk_version" to finalConfig.jdkVersion
            )
        )
        return when (dispatchRes) {
            is ApiResult.Success -> ApiResult.Success(generated.filePath)
            is ApiResult.Error -> dispatchRes
        }
    }

    suspend fun ensureAndRunWebPagesDeploy(
        owner: String,
        repo: String,
        branch: String
    ): ApiResult<String> {
        val existingWorkflows = (listWorkflows(owner, repo) as? ApiResult.Success)?.data.orEmpty()
        val existingPaths = existingWorkflows.map { it.path }
        val generated = WorkflowYamlGenerator.generateWebPagesWorkflow(defaultBranch = branch, existingWorkflowPaths = existingPaths)
        if (!existingPaths.contains(generated.filePath)) {
            val encoded = Base64.encodeToString(generated.yamlContent.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val commitRes = safeApiCall {
                api.createOrUpdateFile(
                    owner, repo, generated.filePath,
                    PutFileRequest(message = "Add GitHub Pages deploy workflow", content = encoded, branch = branch)
                )
            }
            if (commitRes is ApiResult.Error) return commitRes
        }
        val wfName = generated.filePath.substringAfterLast('/')
        return when (val d = dispatchWorkflow(owner, repo, wfName, branch, emptyMap())) {
            is ApiResult.Success -> ApiResult.Success(generated.filePath)
            is ApiResult.Error -> d
        }
    }

    suspend fun listReleases(owner: String, repo: String, page: Int = 1) =
        safeApiCall { api.listReleases(owner, repo, page = page) }

    suspend fun createReleaseWithOptionalLatestApk(
        owner: String,
        repo: String,
        tagName: String,
        title: String,
        notes: String,
        attachLatestApk: Boolean
    ): ApiResult<GitHubRelease> {
        val createRes = safeApiCall {
            api.createRelease(owner, repo, CreateReleaseRequest(tagName = tagName, name = title, body = notes))
        }
        if (createRes is ApiResult.Error || !attachLatestApk) return createRes
        val release = (createRes as ApiResult.Success).data

        val runs = (listRuns(owner, repo) as? ApiResult.Success)?.data.orEmpty()
        val latestSuccess = runs.firstOrNull { it.conclusion == "success" }
        if (latestSuccess != null) {
            val artifacts = (listArtifacts(owner, repo, latestSuccess.id) as? ApiResult.Success)?.data.orEmpty()
            val apkArtifact = artifacts.firstOrNull { it.name.contains("apk", ignoreCase = true) } ?: artifacts.firstOrNull()
            if (apkArtifact != null) {
                val downloaded = downloadArtifactToCache(apkArtifact)
                if (downloaded is ApiResult.Success) {
                    val file = downloaded.data
                    val cleanUploadUrl = release.uploadUrl.substringBefore("{") + "?name=${file.name}"
                    val mime = if (file.name.endsWith(".apk")) "application/vnd.android.package-archive" else "application/zip"
                    safeApiCall { api.uploadReleaseAsset(cleanUploadUrl, mime, file.asRequestBody(mime.toMediaType())) }
                }
            }
        }
        return ApiResult.Success(release)
    }

    suspend fun updateRelease(owner: String, repo: String, releaseId: Long, tagName: String, title: String, notes: String) =
        safeApiCall { api.updateRelease(owner, repo, releaseId, CreateReleaseRequest(tagName = tagName, name = title, body = notes)) }

    suspend fun deleteRelease(owner: String, repo: String, releaseId: Long) =
        safeApiCall { api.deleteRelease(owner, repo, releaseId) }
}
