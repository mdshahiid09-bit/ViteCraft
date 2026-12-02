package dev.vitecraft.ide.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ProjectRepository(private val context: Context) {

    val projectsRoot: File
        get() = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() }

    suspend fun listProjects(): List<ProjectInfo> = withContext(Dispatchers.IO) {
        projectsRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.lastModified() }
            ?.map { dir ->
                val files = dir.walkTopDown().filter { it.isFile }.toList()
                val latestMod = files.maxOfOrNull { it.lastModified() } ?: dir.lastModified()
                ProjectInfo(
                    name = dir.name,
                    directory = dir,
                    fileCount = files.size,
                    lastModified = latestMod
                )
            }
            ?: emptyList()
    }

    suspend fun createProject(rawName: String, template: StarterTemplate): Result<ProjectInfo> =
        withContext(Dispatchers.IO) {
            val cleanName = rawName.trim().replace(Regex("[^a-zA-Z0-9_-]"), "-")
            if (cleanName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Project name cannot be empty"))
            }
            val targetDir = File(projectsRoot, cleanName)
            if (targetDir.exists()) {
                return@withContext Result.failure(IllegalStateException("Project '$cleanName' already exists"))
            }
            targetDir.mkdirs()
            copyAssetDir(template.assetFolder, targetDir)
            val count = targetDir.walkTopDown().count { it.isFile }
            Result.success(ProjectInfo(cleanName, targetDir, count, System.currentTimeMillis()))
        }

    suspend fun deleteProject(project: ProjectInfo): Boolean = withContext(Dispatchers.IO) {
        project.directory.deleteRecursively()
    }

    private fun copyAssetDir(assetPath: String, destDir: File) {
        val entries = context.assets.list(assetPath) ?: return
        if (entries.isEmpty()) {
            destDir.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                destDir.outputStream().use { output -> input.copyTo(output) }
            }
        } else {
            destDir.mkdirs()
            for (entry in entries) {
                copyAssetDir("$assetPath/$entry", File(destDir, entry))
            }
        }
    }
}
