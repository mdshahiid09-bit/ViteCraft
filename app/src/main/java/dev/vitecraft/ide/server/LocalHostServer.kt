package dev.vitecraft.ide.server

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicLong

class LocalHostServer(
    private val context: Context,
    port: Int,
    @Volatile var projectRoot: File
) : NanoHTTPD("127.0.0.1", port) {

    private val versionCounter = AtomicLong(1L)

    fun bumpVersion() {
        versionCounter.incrementAndGet()
    }

    override fun serve(session: IHTTPSession): Response {
        val rawPath = session.uri.substringBefore("?").ifBlank { "/" }

        // Live-reload version endpoint
        if (rawPath == "/__vitecraft_version") {
            return newFixedLengthResponse(Response.Status.OK, "text/plain", versionCounter.get().toString()).apply {
                addHeader("Cache-Control", "no-store")
            }
        }

        // Runtime preview bridge script
        if (rawPath == "/__vitecraft_bridge.js") {
            val js = context.assets.open("runtime/preview-bridge.js").bufferedReader().use { it.readText() }
            return newFixedLengthResponse(Response.Status.OK, "application/javascript; charset=utf-8", js).apply {
                addHeader("Cache-Control", "no-store")
            }
        }

        val cleanPath = if (rawPath == "/") "/index.html" else rawPath
        val requested = File(projectRoot, cleanPath.removePrefix("/"))

        // Prevent path traversal outside projectRoot
        if (!requested.canonicalPath.startsWith(projectRoot.canonicalPath)) {
            return newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "Forbidden")
        }

        val fileToServe = when {
            requested.exists() && requested.isFile -> requested
            else -> {
                // SPA fallback for routes without extension
                val indexHtml = File(projectRoot, "index.html")
                if (!cleanPath.contains(".") && indexHtml.exists()) indexHtml else null
            }
        } ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found: $cleanPath")

        val mime = guessMimeType(fileToServe.name)
        return newFixedLengthResponse(
            Response.Status.OK,
            mime,
            FileInputStream(fileToServe),
            fileToServe.length()
        ).apply {
            addHeader("Cache-Control", "no-store, no-cache, must-revalidate")
            addHeader("Access-Control-Allow-Origin", "*")
        }
    }

    private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html; charset=utf-8"
        "js", "mjs", "jsx", "ts", "tsx" -> "application/javascript; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "json" -> "application/json; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "ico" -> "image/x-icon"
        "woff2" -> "font/woff2"
        else -> "text/plain; charset=utf-8"
    }
}
