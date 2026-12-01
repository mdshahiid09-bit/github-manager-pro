package com.githubmanager.shahid.app.core.di

import android.content.Context
import com.githubmanager.shahid.app.core.network.ConnectivityObserver
import com.githubmanager.shahid.app.core.network.GitHubApiInterceptor
import com.githubmanager.shahid.app.core.network.GitHubApiService
import com.githubmanager.shahid.app.core.security.AccountManager
import com.githubmanager.shahid.app.core.security.LibSodiumSecretEncryptor
import com.githubmanager.shahid.app.core.security.SecretEncryptor
import com.githubmanager.shahid.app.core.security.TokenCryptoManager
import com.githubmanager.shahid.app.core.storage.AppDatabase
import com.githubmanager.shahid.app.core.storage.SettingsDataStore
import com.githubmanager.shahid.app.feature.actions.data.ActionsRepository
import com.githubmanager.shahid.app.feature.auth.data.AuthRepository
import com.githubmanager.shahid.app.feature.repos.data.RepoRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }

    val tokenCryptoManager = TokenCryptoManager()
    val accountManager = AccountManager(appContext, tokenCryptoManager, json)
    val settingsDataStore = SettingsDataStore(appContext)
    val database: AppDatabase = AppDatabase.build(appContext)
    val connectivityObserver = ConnectivityObserver(appContext)
    val secretEncryptor: SecretEncryptor = LibSodiumSecretEncryptor()

    val apiInterceptor = GitHubApiInterceptor(accountManager)

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(apiInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val apiService: GitHubApiService = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GitHubApiService::class.java)

    val authRepository = AuthRepository(apiService, accountManager)
    val repoRepository = RepoRepository(
        api = apiService,
        repoDao = database.repoDao(),
        fileCacheDao = database.fileCacheDao(),
        pendingOpDao = database.pendingOperationDao(),
        accountManager = accountManager,
        json = json
    )
    val actionsRepository = ActionsRepository(
        context = appContext,
        api = apiService,
        buildHistoryDao = database.buildHistoryDao(),
        accountManager = accountManager
    )
}
