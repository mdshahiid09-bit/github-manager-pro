package com.githubmanager.shahid.app

import android.app.Application
import com.githubmanager.shahid.app.core.di.AppContainer
import com.githubmanager.shahid.app.core.security.CrashLogHandler
import com.githubmanager.shahid.app.core.worker.BuildStatusMonitorWorker
import com.githubmanager.shahid.app.core.worker.SyncQueueWorker

class GitHubManagerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        CrashLogHandler(this).install()
        container = AppContainer(this)
        BuildStatusMonitorWorker.schedule(this)
        SyncQueueWorker.enqueue(this)
    }
}
