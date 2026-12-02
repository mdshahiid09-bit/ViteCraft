package dev.vitecraft.ide

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import dev.vitecraft.ide.data.*
import dev.vitecraft.ide.server.ServerForegroundService
import dev.vitecraft.ide.ui.editor.EditorScreen
import dev.vitecraft.ide.ui.preview.PreviewScreen
import dev.vitecraft.ide.ui.projects.ProjectsScreen
import dev.vitecraft.ide.ui.settings.SettingsDialog
import dev.vitecraft.ide.ui.theme.ViteCraftTheme
import kotlinx.coroutines.launch
import java.io.File

private sealed interface Screen {
    data object Projects : Screen
    data class Editor(val projectDir: File) : Screen
    data class Preview(val projectDir: File, val url: String) : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val repo = ProjectRepository(applicationContext)
        val settingsStore = SettingsStore(applicationContext)

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val settings by settingsStore.settingsFlow.collectAsState(initial = IdeSettings())

            var screen by remember { mutableStateOf<Screen>(Screen.Projects) }
            var projects by remember { mutableStateOf<List<ProjectInfo>>(emptyList()) }
            var showSettings by remember { mutableStateOf(false) }
            var pendingExportDir by remember { mutableStateOf<File?>(null) }

            fun refreshProjects() {
                scope.launch { projects = repo.listProjects() }
            }

            LaunchedEffect(Unit) { refreshProjects() }

            // Export Single Project ZIP
            val exportProjectLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/zip")
            ) { uri ->
                val dir = pendingExportDir ?: return@rememberLauncherForActivityResult
                if (uri != null) {
                    scope.launch {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ZipManager.exportDirectory(dir, out)
                        }
                        Toast.makeText(context, "Exported ${dir.name}.zip", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Import Single Project ZIP
            val importZipLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            ZipManager.importProject(input, repo.projectsRoot, "imported-react-app")
                        }
                        refreshProjects()
                        Toast.makeText(context, "Project imported!", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Backup All Projects ZIP
            val backupAllLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/zip")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ZipManager.exportDirectory(repo.projectsRoot, out)
                        }
                        Toast.makeText(context, "All projects backed up!", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Restore All Projects ZIP
            val restoreAllLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            ZipManager.restoreAllProjects(input, repo.projectsRoot)
                        }
                        refreshProjects()
                        Toast.makeText(context, "Workspace restored!", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            ViteCraftTheme(preset = settings.themePreset) {
                when (val current = screen) {
                    is Screen.Projects -> {
                        ProjectsScreen(
                            projects = projects,
                            onCreateProject = { name, template ->
                                scope.launch {
                                    repo.createProject(name, template)
                                        .onSuccess { created ->
                                            refreshProjects()
                                            screen = Screen.Editor(created.directory)
                                        }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            },
                            onOpenProject = { project ->
                                screen = Screen.Editor(project.directory)
                            },
                            onExportProject = { project ->
                                pendingExportDir = project.directory
                                exportProjectLauncher.launch("${project.name}.zip")
                            },
                            onDeleteProject = { project ->
                                scope.launch {
                                    repo.deleteProject(project)
                                    refreshProjects()
                                }
                            },
                            onImportZip = { importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                            onBackupAll = { backupAllLauncher.launch("ViteCraft-All-Projects-Backup.zip") },
                            onRestoreAll = { restoreAllLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                            onOpenSettings = { showSettings = true }
                        )
                    }

                    is Screen.Editor -> {
                        EditorScreen(
                            projectDir = current.projectDir,
                            settings = settings,
                            onRunPreview = {
                                ServerForegroundService.start(context, current.projectDir, settings.localhostPort)
                                screen = Screen.Preview(
                                    projectDir = current.projectDir,
                                    url = "http://127.0.0.1:${settings.localhostPort}"
                                )
                            },
                            onExportZip = {
                                pendingExportDir = current.projectDir
                                exportProjectLauncher.launch("${current.projectDir.name}.zip")
                            },
                            onOpenSettings = { showSettings = true },
                            onBackToProjects = {
                                refreshProjects()
                                screen = Screen.Projects
                            }
                        )
                    }

                    is Screen.Preview -> {
                        PreviewScreen(
                            url = current.url,
                            projectName = current.projectDir.name,
                            onBack = { screen = Screen.Editor(current.projectDir) }
                        )
                    }
                }

                if (showSettings) {
                    SettingsDialog(
                        current = settings,
                        onSave = { updated -> scope.launch { settingsStore.update(updated) } },
                        onDismiss = { showSettings = false }
                    )
                }
            }
        }
    }
}
