package com.hmorix.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hmorix.editor.feature.editor.EditorScreen
import com.hmorix.editor.feature.editor.EditorViewModel
import com.hmorix.editor.feature.export.ExportScreen
import com.hmorix.editor.feature.export.ExportViewModel
import com.hmorix.editor.feature.projects.ProjectsScreen
import com.hmorix.editor.feature.projects.ProjectsViewModel

private object Routes {
    const val PROJECTS = "projects"
    const val EDITOR = "editor/{projectId}"
    const val EXPORT = "export/{projectId}"
}

@UnstableApi
@Composable
fun HmorixNavHost(app: HmorixApplication) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.PROJECTS) {
        composable(Routes.PROJECTS) {
            val vm: ProjectsViewModel = viewModel(
                factory = ProjectsViewModel.Factory(app.projectRepository, app.presetRepository),
            )
            ProjectsScreen(
                viewModel = vm,
                onOpenProject = { projectId -> navController.navigate("editor/$projectId") },
            )
        }

        composable(
            route = Routes.EDITOR,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId").orEmpty()
            val vm: EditorViewModel = viewModel(
                key = "editor_$projectId",
                factory = EditorViewModel.Factory(projectId, app.projectRepository, app.presetRepository),
            )
            EditorScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onExportClick = { id -> navController.navigate("export/$id") },
            )
        }

        composable(
            route = Routes.EXPORT,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId").orEmpty()
            val context = LocalContext.current
            val vm: ExportViewModel = viewModel(
                key = "export_$projectId",
                factory = ExportViewModel.Factory(projectId, app.projectRepository, context),
            )
            ExportScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
