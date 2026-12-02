package dev.vitecraft.ide.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object FileTreeManager {

    private val invalidNameRegex = Regex("""[/\\:*?"<>|]""")

    fun isValidName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isNotEmpty() &&
            trimmed != "." &&
            trimmed != ".." &&
            !invalidNameRegex.containsMatchIn(trimmed)
    }

    suspend fun buildTree(projectRoot: File): List<FileNode> = withContext(Dispatchers.IO) {
        buildChildren(projectRoot, projectRoot, 0)
    }

    private fun buildChildren(root: File, dir: File, depth: Int): List<FileNode> {
        val children = dir.listFiles() ?: return emptyList()
        return children
            .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            .map { file ->
                val rel = file.relativeTo(root).path.replace('\\', '/')
                FileNode(
                    file = file,
                    name = file.name,
                    relativePath = rel,
                    isDirectory = file.isDirectory,
                    depth = depth,
                    children = if (file.isDirectory) buildChildren(root, file, depth + 1) else emptyList()
                )
            }
    }

    suspend fun createFile(parentDir: File, fileName: String, initialContent: String = ""): Result<File> =
        withContext(Dispatchers.IO) {
            val trimmed = fileName.trim()
            if (!isValidName(trimmed)) {
                return@withContext Result.failure(IllegalArgumentException("Invalid file name"))
            }
            val target = File(parentDir, trimmed)
            if (target.exists()) {
                return@withContext Result.failure(IllegalStateException("File '$trimmed' already exists"))
            }
            target.parentFile?.mkdirs()
            target.writeText(initialContent)
            Result.success(target)
        }

    suspend fun createFolder(parentDir: File, folderName: String): Result<File> =
        withContext(Dispatchers.IO) {
            val trimmed = folderName.trim()
            if (!isValidName(trimmed)) {
                return@withContext Result.failure(IllegalArgumentException("Invalid folder name"))
            }
            val target = File(parentDir, trimmed)
            if (target.exists()) {
                return@withContext Result.failure(IllegalStateException("Folder '$trimmed' already exists"))
            }
            if (target.mkdirs()) Result.success(target)
            else Result.failure(IllegalStateException("Failed to create folder"))
        }

    suspend fun renameNode(target: File, newName: String): Result<File> =
        withContext(Dispatchers.IO) {
            val trimmed = newName.trim()
            if (!isValidName(trimmed)) {
                return@withContext Result.failure(IllegalArgumentException("Invalid name"))
            }
            val dest = File(target.parentFile, trimmed)
            if (dest.exists()) {
                return@withContext Result.failure(IllegalStateException("'$trimmed' already exists"))
            }
            if (target.renameTo(dest)) Result.success(dest)
            else Result.failure(IllegalStateException("Rename failed"))
        }

    suspend fun duplicateNode(target: File): Result<File> = withContext(Dispatchers.IO) {
        val base = target.nameWithoutExtension
        val ext = if (target.extension.isNotEmpty()) ".${target.extension}" else ""
        var idx = 1
        var copy = File(target.parentFile, "${base}_copy$ext")
        while (copy.exists()) {
            idx++
            copy = File(target.parentFile, "${base}_copy$idx$ext")
        }
        runCatching {
            if (target.isDirectory) target.copyRecursively(copy, overwrite = false)
            else target.copyTo(copy, overwrite = false)
            copy
        }
    }

    suspend fun deleteNode(target: File): Boolean = withContext(Dispatchers.IO) {
        target.deleteRecursively()
    }
}
