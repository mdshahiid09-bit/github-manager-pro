package com.githubmanager.shahid.app.navigation

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.githubmanager.shahid.app.R
import com.githubmanager.shahid.app.core.di.AppContainer
import com.githubmanager.shahid.app.core.storage.AppSettings
import com.githubmanager.shahid.app.core.ui.FullOfflineScreen
import com.githubmanager.shahid.app.core.ui.OfflineBanner
import com.githubmanager.shahid.app.feature.advanced.ui.AdvancedRepoSectionScreen
import com.githubmanager.shahid.app.feature.auth.ui.AccountSwitcherScreen
import com.githubmanager.shahid.app.feature.auth.ui.AppLockScreen
import com.githubmanager.shahid.app.feature.auth.ui.AuthViewModel
import com.githubmanager.shahid.app.feature.auth.ui.FirstRunWizardScreen
import com.githubmanager.shahid.app.feature.auth.ui.LoginScreen
import com.githubmanager.shahid.app.feature.auth.ui.SplashScreen
import com.githubmanager.shahid.app.feature.editor.ui.CodeEditorScreen
import com.githubmanager.shahid.app.feature.global.ui.GlobalActionsTabScreen
import com.githubmanager.shahid.app.feature.global.ui.GlobalUtilityScreen
import com.githubmanager.shahid.app.feature.home.ui.HomeScreen
import com.githubmanager.shahid.app.feature.repos.ui.CreateRepoScreen
import com.githubmanager.shahid.app.feature.repos.ui.RepoDetailScreen
import com.githubmanager.shahid.app.feature.repos.ui.ReposListScreen
import com.githubmanager.shahid.app.feature.repos.ui.ReposViewModel
import com.githubmanager.shahid.app.feature.settings.ui.SettingsScreen
import kotlinx.coroutines.launch

object Routes {
    const val SPLASH = "splash"
    const val WIZARD = "wizard"
    const val LOGIN = "login"
    const val ACCOUNTS = "accounts"
    const val HOME = "home"
    const val REPOS = "repos"
    const val ACTIONS = "actions"
    const val SETTINGS = "settings"
    const val CREATE_REPO = "create_repo"
    const val REPO_DETAIL = "repo/{owner}/{name}"
    const val CODE_EDITOR = "editor/{owner}/{name}/{branch}/{path}"
    const val REPO_ADVANCED = "advanced/{owner}/{name}/{section}"
    const val GLOBAL_UTILITY = "global/{section}"
}

@Composable
fun GitHubManagerNavApp(
    container: AppContainer,
    onExitApp: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val authViewModel = remember { AuthViewModel(container.authRepository, container.settingsDataStore) }
    val reposViewModel = remember { ReposViewModel(container.repoRepository) }

    val activeAccount by authViewModel.activeAccount.collectAsState()
    val sessionExpired by authViewModel.sessionExpired.collectAsState()
    val settings by container.settingsDataStore.settingsFlow.collectAsState(initial = AppSettings())
    val isOnline by container.connectivityObserver.isOnline.collectAsState()
    val pendingOps by container.database.pendingOperationDao().observeAll().collectAsState(initial = emptyList())
    val cachedRepos by container.repoRepository.observeCachedRepos().collectAsState(initial = emptyList())

    var isLocked by remember(settings.appLockEnabled) {
        val elapsedSec = (System.currentTimeMillis() - settings.lastUnlockedAtMillis) / 1000L
        mutableStateOf(settings.appLockEnabled && elapsedSec >= settings.appLockTimeoutSeconds)
    }
    var allowOfflineReadOnly by remember { mutableStateOf(false) }

    LaunchedEffect(sessionExpired) {
        if (sessionExpired) {
            Toast.makeText(context, context.getString(R.string.session_expired_toast), Toast.LENGTH_LONG).show()
            authViewModel.acknowledgeSessionExpired()
            navController.navigate(Routes.LOGIN) { launchSingleTop = true }
        }
    }

    if (isLocked && activeAccount != null) {
        AppLockScreen(
            onUnlocked = {
                isLocked = false
                scope.launch { container.settingsDataStore.recordUnlock(System.currentTimeMillis()) }
            }
        )
        return
    }

    if (!isOnline && !allowOfflineReadOnly && activeAccount != null && cachedRepos.isNotEmpty()) {
        FullOfflineScreen(
            onOpenCached = { allowOfflineReadOnly = true },
            onRetry = { reposViewModel.refresh() }
        )
        return
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val bottomTabs = listOf(
        Triple(Routes.HOME, R.string.nav_home, Icons.Default.Home),
        Triple(Routes.REPOS, R.string.nav_repos, Icons.Default.Folder),
        Triple(Routes.ACTIONS, R.string.nav_actions, Icons.Default.PlayCircle),
        Triple(Routes.SETTINGS, R.string.nav_settings, Icons.Default.Settings)
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.first }

    var lastBackPressMillis by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = currentRoute == Routes.HOME) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMillis <= 2000L) {
            onExitApp()
        } else {
            lastBackPressMillis = now
            Toast.makeText(context, context.getString(R.string.press_back_again_exit), Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { (route, labelRes, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = stringResource(labelRes)) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            OfflineBanner(visible = !isOnline)
            NavHost(navController = navController, startDestination = Routes.SPLASH) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onReady = {
                            val target = when {
                                activeAccount != null -> Routes.HOME
                                !settings.onboardingCompleted -> Routes.WIZARD
                                else -> Routes.LOGIN
                            }
                            navController.navigate(target) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.WIZARD) {
                    FirstRunWizardScreen(
                        authViewModel = authViewModel,
                        onCompleted = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.WIZARD) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        authViewModel = authViewModel,
                        canNavigateBack = activeAccount != null,
                        onBack = { navController.popBackStack() },
                        onLoginSuccess = {
                            reposViewModel.refresh()
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.ACCOUNTS) {
                    AccountSwitcherScreen(
                        authViewModel = authViewModel,
                        onBack = { navController.popBackStack() },
                        onAddAccount = { navController.navigate(Routes.LOGIN) }
                    )
                }
                composable(Routes.HOME) {
                    HomeScreen(
                        activeAccount = activeAccount,
                        reposViewModel = reposViewModel,
                        actionsRepository = container.actionsRepository,
                        pendingSyncCount = pendingOps.size,
                        onOpenAccountSwitcher = { navController.navigate(Routes.ACCOUNTS) },
                        onCreateRepo = { navController.navigate(Routes.CREATE_REPO) },
                        onOpenRepo = { o, n -> navController.navigate("repo/${Uri.encode(o)}/${Uri.encode(n)}") },
                        onOpenActionsTab = { navController.navigate(Routes.ACTIONS) },
                        onOpenNotifications = { navController.navigate("global/notifications") },
                        onOpenGists = { navController.navigate("global/gists") },
                        onOpenOrgs = { navController.navigate("global/orgs") },
                        onOpenSshGpg = { navController.navigate("global/keys") },
                        onOpenPackages = { navController.navigate("global/packages") },
                        onOpenSyncQueue = { navController.navigate("global/sync_queue") }
                    )
                }
                composable(Routes.REPOS) {
                    ReposListScreen(
                        viewModel = reposViewModel,
                        onCreateRepo = { navController.navigate(Routes.CREATE_REPO) },
                        onOpenRepo = { o, n -> navController.navigate("repo/${Uri.encode(o)}/${Uri.encode(n)}") }
                    )
                }
                composable(Routes.CREATE_REPO) {
                    CreateRepoScreen(
                        viewModel = reposViewModel,
                        onBack = { navController.popBackStack() },
                        onCreated = { o, n ->
                            navController.popBackStack()
                            navController.navigate("repo/${Uri.encode(o)}/${Uri.encode(n)}")
                        }
                    )
                }
                composable(
                    route = Routes.REPO_DETAIL,
                    arguments = listOf(navArgument("owner") { type = NavType.StringType }, navArgument("name") { type = NavType.StringType })
                ) { back ->
                    val owner = Uri.decode(back.arguments?.getString("owner").orEmpty())
                    val name = Uri.decode(back.arguments?.getString("name").orEmpty())
                    RepoDetailScreen(
                        owner = owner,
                        repoName = name,
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenEditor = { o, r, p, b ->
                            navController.navigate("editor/${Uri.encode(o)}/${Uri.encode(r)}/${Uri.encode(b)}/${Uri.encode(p)}")
                        },
                        onOpenAdvanced = { o, r, sec ->
                            navController.navigate("advanced/${Uri.encode(o)}/${Uri.encode(r)}/${Uri.encode(sec)}")
                        }
                    )
                }
                composable(
                    route = Routes.CODE_EDITOR,
                    arguments = listOf(
                        navArgument("owner") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType },
                        navArgument("branch") { type = NavType.StringType },
                        navArgument("path") { type = NavType.StringType }
                    )
                ) { back ->
                    CodeEditorScreen(
                        owner = Uri.decode(back.arguments?.getString("owner").orEmpty()),
                        repo = Uri.decode(back.arguments?.getString("name").orEmpty()),
                        initialBranch = Uri.decode(back.arguments?.getString("branch").orEmpty()),
                        initialPath = Uri.decode(back.arguments?.getString("path").orEmpty()),
                        repoRepository = container.repoRepository,
                        settingsDataStore = container.settingsDataStore,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.REPO_ADVANCED,
                    arguments = listOf(
                        navArgument("owner") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType },
                        navArgument("section") { type = NavType.StringType }
                    )
                ) { back ->
                    AdvancedRepoSectionScreen(
                        owner = Uri.decode(back.arguments?.getString("owner").orEmpty()),
                        repo = Uri.decode(back.arguments?.getString("name").orEmpty()),
                        section = Uri.decode(back.arguments?.getString("section").orEmpty()),
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenEditor = { o, r, p, b ->
                            navController.navigate("editor/${Uri.encode(o)}/${Uri.encode(r)}/${Uri.encode(b)}/${Uri.encode(p)}")
                        }
                    )
                }
                composable(Routes.ACTIONS) {
                    GlobalActionsTabScreen(
                        container = container,
                        onOpenRepo = { o, n -> navController.navigate("repo/${Uri.encode(o)}/${Uri.encode(n)}") }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        container = container,
                        onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) }
                    )
                }
                composable(
                    route = Routes.GLOBAL_UTILITY,
                    arguments = listOf(navArgument("section") { type = NavType.StringType })
                ) { back ->
                    GlobalUtilityScreen(
                        section = Uri.decode(back.arguments?.getString("section").orEmpty()),
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenRepo = { o, n -> navController.navigate("repo/${Uri.encode(o)}/${Uri.encode(n)}") }
                    )
                }
            }
        }
    }
}
