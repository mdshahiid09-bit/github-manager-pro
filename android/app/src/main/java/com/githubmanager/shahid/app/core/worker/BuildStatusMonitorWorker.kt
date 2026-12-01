package com.githubmanager.shahid.app.core.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.githubmanager.shahid.app.GitHubManagerApp
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.safeApiCall
import com.githubmanager.shahid.app.core.storage.BuildHistoryEntity
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class BuildStatusMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as GitHubManagerApp).container
        val settings = container.settingsDataStore.settingsFlow.first()
        if (!settings.notificationsEnabled) return Result.success()

        val account = container.accountManager.activeAccount.value ?: return Result.success()
        val reposRes = safeApiCall { container.apiService.listUserRepos(perPage = 5, page = 1) }
        val repos = (reposRes as? ApiResult.Success)?.data ?: return Result.success()

        val buildDao = container.database.buildHistoryDao()
        for (repo in repos) {
            val runsRes = safeApiCall { container.apiService.listWorkflowRuns(repo.owner.login, repo.name, perPage = 1) }
            val latestRun = (runsRes as? ApiResult.Success)?.data?.workflowRuns?.firstOrNull() ?: continue
            val existing = buildDao.getByRunId(latestRun.id)
            val isCompleted = latestRun.status == "completed"
            val shouldNotify = isCompleted && (existing == null || !existing.notified)

            buildDao.upsert(
                BuildHistoryEntity(
                    runId = latestRun.id,
                    accountId = account.id,
                    repoFullName = repo.fullName,
                    workflowName = latestRun.name ?: latestRun.displayTitle ?: "Workflow",
                    branch = latestRun.headBranch ?: repo.defaultBranch,
                    status = latestRun.status,
                    conclusion = latestRun.conclusion,
                    updatedAt = latestRun.updatedAt,
                    htmlUrl = latestRun.htmlUrl,
                    notified = shouldNotify || (existing?.notified == true)
                )
            )
            if (shouldNotify) {
                showBuildNotification(
                    title = "${repo.name}: ${latestRun.conclusion?.uppercase() ?: "COMPLETED"}",
                    body = "${latestRun.name ?: "Build"} on ${latestRun.headBranch ?: repo.defaultBranch}",
                    id = latestRun.id.toInt()
                )
            }
        }
        return Result.success()
    }

    private fun showBuildNotification(title: String, body: String, id: Int) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Build Status", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(id, notification) }
    }

    companion object {
        private const val CHANNEL_ID = "ghmp_build_status"
        private const val WORK_NAME = "ghmp_build_monitor_periodic"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<BuildStatusMonitorWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
