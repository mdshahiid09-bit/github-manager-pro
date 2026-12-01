package com.githubmanager.shahid.app

import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.GitHubApiService
import com.githubmanager.shahid.app.core.network.GitHubRepo
import com.githubmanager.shahid.app.core.network.GitHubUser
import com.githubmanager.shahid.app.core.security.AccountManager
import com.githubmanager.shahid.app.core.security.StoredAccount
import com.githubmanager.shahid.app.core.storage.FileCacheDao
import com.githubmanager.shahid.app.core.storage.PendingOperationDao
import com.githubmanager.shahid.app.core.storage.RepoDao
import com.githubmanager.shahid.app.core.storage.SettingsDataStore
import com.githubmanager.shahid.app.feature.auth.data.AuthRepository
import com.githubmanager.shahid.app.feature.auth.data.LoginValidationResult
import com.githubmanager.shahid.app.feature.auth.ui.AuthViewModel
import com.githubmanager.shahid.app.feature.repos.data.RepoRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class RepoRepositoryAndAuthViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `fetchRepos caches returned repositories for active account`() = runTest {
        val api = mockk<GitHubApiService>()
        val repoDao = mockk<RepoDao>(relaxed = true)
        val fileDao = mockk<FileCacheDao>(relaxed = true)
        val pendingDao = mockk<PendingOperationDao>(relaxed = true)
        val accountManager = mockk<AccountManager>(relaxed = true)
        every { accountManager.activeAccount } returns MutableStateFlow(StoredAccount(1L, "shahid", "Shahid", ""))
        coEvery { repoDao.getRepo(1L, "shahid/demo") } returns null
        coEvery { api.listUserRepos(any(), any(), any(), any(), any()) } returns Response.success(
            listOf(GitHubRepo(id = 42L, name = "demo", fullName = "shahid/demo", owner = GitHubUser(1L, "shahid")))
        )

        val repository = RepoRepository(api, repoDao, fileDao, pendingDao, accountManager, Json { ignoreUnknownKeys = true })
        val result = repository.fetchRepos()

        assertTrue(result is ApiResult.Success)
        coVerify(exactly = 1) { repoDao.upsertAll(match { it.size == 1 && it[0].fullName == "shahid/demo" }) }
    }

    @Test
    fun `auth repository rejects classic token missing workflow scope`() = runTest {
        val api = mockk<GitHubApiService>()
        val accountManager = mockk<AccountManager>(relaxed = true)
        val headers = Headers.headersOf("X-OAuth-Scopes", "repo")
        coEvery { api.getAuthenticatedUser(any(), any()) } returns Response.success(
            GitHubUser(id = 9L, login = "shahid", name = "Shahid"),
            headers
        )

        val authRepo = AuthRepository(api, accountManager)
        val result = authRepo.validateAndLogin("ghp_validtokenmissingworkflow")
        assertTrue(result is LoginValidationResult.Failure)
        assertTrue((result as LoginValidationResult.Failure).missingScopes.contains("workflow"))
    }

    @Test
    fun `auth viewmodel sets error message on 401 unauthorized`() = runTest {
        val api = mockk<GitHubApiService>()
        val accountManager = mockk<AccountManager>(relaxed = true)
        every { accountManager.accounts } returns MutableStateFlow(emptyList())
        every { accountManager.activeAccount } returns MutableStateFlow(null)
        every { accountManager.sessionExpired } returns MutableStateFlow(false)
        val settings = mockk<SettingsDataStore>(relaxed = true)
        coEvery { api.getAuthenticatedUser(any(), any()) } returns Response.error(
            401,
            "{\"message\":\"Bad credentials\"}".toResponseBody("application/json".toMediaType())
        )

        val vm = AuthViewModel(AuthRepository(api, accountManager), settings)
        vm.onTokenChanged("ghp_invalid")
        vm.login {}
        advanceUntilIdle()

        assertEquals("Invalid or expired Personal Access Token (401 Unauthorized).", vm.uiState.value.errorMessage)
    }
}
