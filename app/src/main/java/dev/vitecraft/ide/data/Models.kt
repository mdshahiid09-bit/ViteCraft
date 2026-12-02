package dev.vitecraft.ide.data

import java.io.File

enum class StarterTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val assetFolder: String
) {
    REACT_JS_TAILWIND(
        id = "react-js-tailwind",
        title = "React JS + Tailwind CSS",
        subtitle = "Classic Vite structure with JSX & interactive state",
        assetFolder = "templates/react-js-tailwind"
    ),
    REACT_TS_TAILWIND(
        id = "react-ts-tailwind",
        title = "React TypeScript (.tsx)",
        subtitle = "Typed components, interfaces & Tailwind styling",
        assetFolder = "templates/react-ts-tailwind"
    ),
    REACT_ROUTER_MULTI(
        id = "react-router-multi",
        title = "React + Router Multi-Page",
        subtitle = "HashRouter with Navbar, Home & About pages",
        assetFolder = "templates/react-router-multi"
    )
}

enum class ThemePreset(val label: String) {
    VSCODE_DARK("VS Code Dark + Neon"),
    AMOLED_BLACK("AMOLED Pitch Black"),
    MIDNIGHT_VIOLET("Midnight Violet")
}

enum class PreviewViewport(val label: String, val widthDp: Int?) {
    MOBILE("Mobile", 390),
    TABLET("Tablet", 768),
    DESKTOP("Desktop", null)
}

data class IdeSettings(
    val themePreset: ThemePreset = ThemePreset.VSCODE_DARK,
    val fontSizeSp: Int = 14,
    val tabSize: Int = 2,
    val wordWrap: Boolean = false,
    val autoSave: Boolean = true,
    val localhostPort: Int = 8080
)

data class ProjectInfo(
    val name: String,
    val directory: File,
    val fileCount: Int,
    val lastModified: Long
)

data class FileNode(
    val file: File,
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val depth: Int,
    val children: List<FileNode> = emptyList()
)

data class EditorTab(
    val file: File,
    val relativePath: String,
    val content: String,
    val savedContent: String,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList()
) {
    val isDirty: Boolean get() = content != savedContent
    val name: String get() = file.name
}

data class ConsoleEntry(
    val id: Long,
    val level: String,
    val message: String,
    val timestamp: String
)

data class DomNodeInfo(
    val id: String,
    val depth: Int,
    val tag: String,
    val domId: String,
    val classes: String,
    val text: String,
    val size: String,
    val color: String,
    val bg: String,
    val fontSize: String
)
