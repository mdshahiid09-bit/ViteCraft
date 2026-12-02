package dev.vitecraft.ide.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ZipManager {

    suspend fun exportDirectory(sourceDir: File, outputStream: OutputStream): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                ZipOutputStream(outputStream).use { zos ->
                    sourceDir.walkTopDown().forEach { file ->
                        if (file == sourceDir) return@forEach
                        val rel = file.relativeTo(sourceDir).path.replace('\\', '/')
                        if (file.isDirectory) {
                            zos.putNextEntry(ZipEntry("$rel/"))
                            zos.closeEntry()
                        } else {
                            zos.putNextEntry(ZipEntry(rel))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            }
        }

    suspend fun importProject(inputStream: InputStream, projectsRoot: File, projectName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = projectName.trim().replace(Regex("[^a-zA-Z0-9_-]"), "-")
                    .ifBlank { "imported-project" }
                var destDir = File(projectsRoot, safeName)
                var suffix = 1
                while (destDir.exists()) {
                    destDir = File(projectsRoot, "${safeName}_$suffix")
                    suffix++
                }
                destDir.mkdirs()
                unzipSafe(inputStream, destDir)
                destDir
            }
        }

    suspend fun restoreAllProjects(inputStream: InputStream, projectsRoot: File): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                projectsRoot.mkdirs()
                unzipSafe(inputStream, projectsRoot)
                projectsRoot.listFiles()?.count { it.isDirectory } ?: 0
            }
        }

    private fun unzipSafe(inputStream: InputStream, destDir: File) {
        val canonicalDest = destDir.canonicalPath
        ZipInputStream(inputStream).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val outFile = File(destDir, entry.name)
                if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                    throw SecurityException("Blocked unsafe ZIP entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { zis.copyTo(it) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
