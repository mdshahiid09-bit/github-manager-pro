package com.githubmanager.shahid.app.core.worker

import android.content.Context
import android.util.Base64
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.githubmanager.shahid.app.GitHubManagerApp
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.CreateCommentRequest
import com.githubmanager.shahid.app.core.network.CreateIssueRequest
import com.githubmanager.shahid.app.core.network.DeleteFileRequest
import com.githubmanager.shahid.app.core.network.PutFileRequest
import com.githubmanager.shahid.app.core.network.safeApiCall
import kotlinx.serialization.Serializable

@Serializable
data class QueuedFilePayload(val content: String, val sha: String? = null)

@Serializable
data class QueuedIssuePayload(val title: String, val body: String)

@Serializable
data class QueuedCommentPayload(val issueNumber: Int, val body: String)

class SyncQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as GitHubManagerApp).container
        val dao = container.database.pendingOperationDao()
        val api = container.apiService
        val json = container.json

        val operations = dao.getAllOnce()
        var anyFailed = false
        for (op in operations) {
            val parts = op.repoFullName.split("/")
            if (parts.size != 2) {
                dao.deleteById(op.id)
                continue
            }
            val (owner, repo) = parts
            val res: ApiResult<*> = when (op.operationType) {
                "CREATE_OR_UPDATE_FILE" -> {
                    val payload = json.decodeFromString<QueuedFilePayload>(op.payloadJson)
                    val encoded = Base64.encodeToString(payload.content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                    safeApiCall {
                        api.createOrUpdateFile(
                            owner, repo, op.path,
                            PutFileRequest(message = op.commitMessage, content = encoded, branch = op.branch, sha = payload.sha)
                        )
                    }
                }
                "DELETE_FILE" -> {
                    val payload = json.decodeFromString<QueuedFilePayload>(op.payloadJson)
                    safeApiCall {
                        api.deleteFile(
                            owner, repo, op.path,
                            DeleteFileRequest(message = op.commitMessage, sha = payload.sha.orEmpty(), branch = op.branch)
                        )
                    }
                }
                "CREATE_ISSUE" -> {
                    val payload = json.decodeFromString<QueuedIssuePayload>(op.payloadJson)
                    safeApiCall { api.createIssue(owner, repo, CreateIssueRequest(payload.title, payload.body)) }
                }
                "CREATE_COMMENT" -> {
                    val payload = json.decodeFromString<QueuedCommentPayload>(op.payloadJson)
                    safeApiCall { api.createIssueComment(owner, repo, payload.issueNumber, CreateCommentRequest(payload.body)) }
                }
                else -> ApiResult.Error(400, "Unknown operation type")
            }

            when (res) {
                is ApiResult.Success -> dao.deleteById(op.id)
                is ApiResult.Error -> {
                    dao.recordFailure(op.id, res.message)
                    anyFailed = true
                }
            }
        }
        return if (anyFailed) Result.retry() else Result.success()
    }

    companion object {
        private const val WORK_NAME = "ghmp_sync_queue_work"
        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<SyncQueueWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, req)
        }
    }
}
