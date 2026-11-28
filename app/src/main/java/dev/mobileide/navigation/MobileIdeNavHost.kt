package dev.mobileide.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import dev.mobileide.feature.build.BuildConfigScreen
import dev.mobileide.feature.build.BuildScreen
import dev.mobileide.feature.createproject.CreateProjectScreen
import dev.mobileide.feature.git.GitProjectScreen
import dev.mobileide.feature.git.GitScreen
import dev.mobileide.feature.home.HomeScreen
import dev.mobileide.feature.lsp.LspSettingsScreen
import dev.mobileide.feature.projects.ProjectsScreen
import dev.mobileide.feature.runtimes.RuntimesScreen
import dev.mobileide.feature.settings.SettingsScreen
import dev.mobileide.feature.terminal.TerminalScreen
import dev.mobileide.feature.workspace.ProjectWorkspaceScreen

@Composable
fun MobileIdeNavHost(
    navController: NavHostController,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Shared by the three routes that host the workspace; Navigation fills the
    // same SavedStateHandle for the ViewModels that read projectId/path/dir.
    val workspace: @Composable (
        projectId: Long,
        onBack: () -> Unit
    ) -> Unit = { projectId, onBack ->
        ProjectWorkspaceScreen(
            onBack = onBack,
            onOpenBuildConfig = { navController.navigate(Routes.buildConfig(projectId)) },
            onOpenTerminal = { navController.navigate(Routes.terminal(projectId)) },
            onOpenGit = { navController.navigate(Routes.gitProject(projectId)) },
            onOpenLspSettings = { navController.navigate(Routes.LSP) },
            onOpenRuntimes = { navController.navigate(Routes.RUNTIMES) },
            onShowMessage = onShowMessage
        )
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onNewProject = { navController.navigate(Routes.CREATE_PROJECT) },
                onOpenWorkspace = { projectId ->
                    navController.navigate(Routes.project(projectId))
                },
                onOpenGit = { projectId ->
                    navController.navigate(Routes.gitProject(projectId))
                },
                onViewAllProjects = { navController.navigate(Routes.PROJECTS) },
                onOpenGitRepositories = { navController.navigate(Routes.GIT) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onShowMessage = onShowMessage
            )
        }

        composable(Routes.PROJECTS) {
            ProjectsScreen(
                onShowMessage = onShowMessage,
                onOpenWorkspace = { projectId ->
                    navController.navigate(Routes.project(projectId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.GIT) {
            GitScreen(
                onOpenProjectGit = { projectId ->
                    navController.navigate(Routes.gitProject(projectId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.GIT_PROJECT,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            GitProjectScreen(
                onBack = { navController.popBackStack() },
                onOpenRuntimes = { navController.navigate(Routes.RUNTIMES) },
                onOpenFile = { path -> navController.navigate(Routes.project(projectId, path = path)) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenRuntimes = { navController.navigate(Routes.RUNTIMES) },
                onOpenLsp = { navController.navigate(Routes.LSP) }
            )
        }

        composable(Routes.LSP) {
            LspSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenRuntimes = { navController.navigate(Routes.RUNTIMES) }
            )
        }

        composable(Routes.RUNTIMES) {
            RuntimesScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.CREATE_PROJECT) {
            CreateProjectScreen(
                onBack = { navController.popBackStack() },
                onCreated = { projectId ->
                    navController.navigate(Routes.project(projectId)) {
                        popUpTo(Routes.CREATE_PROJECT) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.PROJECT,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("path") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("dir") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            workspace(projectId) { navController.popBackStack() }
        }

        // Deep-link aliases kept for builds, Git and older shortcuts.
        composable(
            route = Routes.WORKSPACE,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("dir") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            workspace(projectId) { navController.popBackStack() }
        }

        composable(
            route = Routes.EDITOR,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("path") { type = NavType.StringType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            workspace(projectId) { navController.popBackStack() }
        }

        composable(
            route = Routes.BUILD,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            BuildScreen(
                onBack = { navController.popBackStack() },
                onOpenConfig = { navController.navigate(Routes.buildConfig(projectId)) },
                onOpenEditor = { path ->
                    navController.navigate(Routes.project(projectId, path = path))
                },
                onOpenArtifacts = { directory ->
                    navController.navigate(Routes.project(projectId, directory = directory))
                },
                onOpenRuntimes = { navController.navigate(Routes.RUNTIMES) },
                onOpenTerminal = { navController.navigate(Routes.terminal(projectId)) }
            )
        }

        composable(
            route = Routes.BUILD_CONFIG,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) {
            BuildConfigScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.TERMINAL,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) {
            TerminalScreen(onBack = { navController.popBackStack() })
        }
    }
}
