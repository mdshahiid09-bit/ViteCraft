package dev.vitecraft.ide.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vitecraft.ide.data.EditorTab
import dev.vitecraft.ide.data.FileNode
import dev.vitecraft.ide.data.FileTreeManager
import dev.vitecraft.ide.data.IdeSettings
import dev.vitecraft.ide.server.ServerForegroundService
import dev.vitecraft.ide.ui.theme.ElectricCyan
import dev.vitecraft.ide.ui.theme.NeonViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val QuickSymbols = listOf("{", "}", "(", ")", "<", ">", "/", ";", "=>", "=", """, "'", "[", "]")

private val CodeSnippets = listOf(
    "useState" to "const [state, setState] = useState(null);",
    "useEffect" to "useEffect(() => {
  
}, []);",
    "rafce" to "import React from 'react';

export default function Component() {
  return (
    <div className="p-4">
      Hello
    </div>
  );
}",
    "div" to "<div className=""></div>",
    "log" to "console.log();",
    "map" to "{items.map((item) => (
  <div key={item.id}>{item.name}</div>
))}",
    "imp" to "import React from 'react';"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    projectDir: File,
    settings: IdeSettings,
    onRunPreview: () -> Unit,
    onExportZip: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToProjects: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var fileTree by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var openTabs by remember { mutableStateOf<List<EditorTab>>(emptyList()) }
    var activeTabIndex by remember { mutableIntStateOf(-1) }
    var showFindBar by remember { mutableStateOf(false) }
    var showSnippets by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var pendingCloseTabIndex by remember { mutableStateOf<Int?>(null) }
    var showExitUnsavedDialog by remember { mutableStateOf(false) }

    val activeTab = openTabs.getOrNull(activeTabIndex)
    var textFieldValue by remember(activeTab?.file?.absolutePath) {
        mutableStateOf(TextFieldValue(activeTab?.content ?: ""))
    }

    // Keep textFieldValue synced when undo/redo/replace mutates activeTab.content externally
    LaunchedEffect(activeTab?.content) {
        if (activeTab != null && activeTab.content != textFieldValue.text) {
            textFieldValue = textFieldValue.copy(text = activeTab.content)
        }
    }

    fun reloadTree() {
        scope.launch { fileTree = FileTreeManager.buildTree(projectDir) }
    }

    fun openFile(file: File) {
        val existingIdx = openTabs.indexOfFirst { it.file.absolutePath == file.absolutePath }
        if (existingIdx >= 0) {
            activeTabIndex = existingIdx
            return
        }
        val text = runCatching { file.readText() }.getOrDefault("")
        val rel = file.relativeTo(projectDir).path.replace("\", "/")
        openTabs = openTabs + EditorTab(file, rel, text, text)
        activeTabIndex = openTabs.lastIndex
    }

    fun saveTab(index: Int) {
        val tab = openTabs.getOrNull(index) ?: return
        runCatching { tab.file.writeText(tab.content) }
        openTabs = openTabs.toMutableList().also {
            it[index] = tab.copy(savedContent = tab.content)
        }
        ServerForegroundService.notifyFileChanged()
    }

    fun saveAllDirty() {
        openTabs.forEachIndexed { idx, tab ->
            if (tab.isDirty) saveTab(idx)
        }
    }

    fun updateActiveContent(newText: String, pushUndo: Boolean = true) {
        val idx = activeTabIndex
        val tab = openTabs.getOrNull(idx) ?: return
        if (tab.content == newText) return
        val nextUndo = if (pushUndo) (tab.undoStack + tab.content).takeLast(50) else tab.undoStack
        openTabs = openTabs.toMutableList().also {
            it[idx] = tab.copy(content = newText, undoStack = nextUndo, redoStack = emptyList())
        }
    }

    fun insertAtCursor(snippet: String) {
        val sel = textFieldValue.selection
        val current = textFieldValue.text
        val start = sel.start.coerceIn(0, current.length)
        val end = sel.end.coerceIn(0, current.length)
        val updated = current.substring(0, start) + snippet + current.substring(end)
        textFieldValue = TextFieldValue(updated, TextRange(start + snippet.length))
        updateActiveContent(updated)
    }

    // Initial load: build tree & open src/App.jsx or src/App.tsx
    LaunchedEffect(projectDir) {
        fileTree = FileTreeManager.buildTree(projectDir)
        val defaultFile = listOf("src/App.jsx", "src/App.tsx", "index.html")
            .map { File(projectDir, it) }
            .firstOrNull { it.exists() }
        if (defaultFile != null) openFile(defaultFile)
    }

    // Debounced Auto-Save + Instant Localhost Live-Reload
    LaunchedEffect(activeTab?.content, settings.autoSave) {
        if (settings.autoSave && activeTab != null && activeTab.isDirty) {
            delay(900)
            saveTab(activeTabIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            FileTreeDrawer(
                projectName = projectDir.name,
                projectRoot = projectDir,
                tree = fileTree,
                activeFilePath = activeTab?.file?.absolutePath,
                dirtyFilePaths = openTabs.filter { it.isDirty }.map { it.file.absolutePath }.toSet(),
                onFileClick = { file ->
                    openFile(file)
                    scope.launch { drawerState.close() }
                },
                onCreateFile = { parentDir, name ->
                    scope.launch {
                        FileTreeManager.createFile(parentDir, name).onSuccess { created ->
                            reloadTree()
                            openFile(created)
                            ServerForegroundService.notifyFileChanged()
                            drawerState.close()
                        }.onFailure { snackbarHostState.showSnackbar(it.message ?: "Error") }
                    }
                },
                onCreateFolder = { parentDir, name ->
                    scope.launch {
                        FileTreeManager.createFolder(parentDir, name).onSuccess {
                            reloadTree()
                        }.onFailure { snackbarHostState.showSnackbar(it.message ?: "Error") }
                    }
                },
                onRename = { target, newName ->
                    scope.launch {
                        FileTreeManager.renameNode(target, newName).onSuccess { renamed ->
                            openTabs = openTabs.map { tab ->
                                if (tab.file.absolutePath == target.absolutePath) {
                                    tab.copy(
                                        file = renamed,
                                        relativePath = renamed.relativeTo(projectDir).path.replace("\", "/")
                                    )
                                } else tab
                            }
                            reloadTree()
                            ServerForegroundService.notifyFileChanged()
                        }.onFailure { snackbarHostState.showSnackbar(it.message ?: "Rename failed") }
                    }
                },
                onDuplicate = { target ->
                    scope.launch {
                        FileTreeManager.duplicateNode(target).onSuccess {
                            reloadTree()
                            ServerForegroundService.notifyFileChanged()
                        }
                    }
                },
                onDelete = { target ->
                    scope.launch {
                        if (FileTreeManager.deleteNode(target)) {
                            openTabs = openTabs.filterNot { it.file.absolutePath.startsWith(target.absolutePath) }
                            if (activeTabIndex >= openTabs.size) activeTabIndex = openTabs.lastIndex
                            reloadTree()
                            ServerForegroundService.notifyFileChanged()
                        }
                    }
                },
                onRefresh = { reloadTree() },
                onExportZip = onExportZip,
                onBackToProjects = {
                    if (openTabs.any { it.isDirty }) showExitUnsavedDialog = true
                    else onBackToProjects()
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "File Tree", tint = ElectricCyan)
                        }
                    },
                    title = {
                        Text(
                            text = projectDir.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val tab = activeTab ?: return@IconButton
                                if (tab.undoStack.isNotEmpty()) {
                                    val prev = tab.undoStack.last()
                                    openTabs = openTabs.toMutableList().also {
                                        it[activeTabIndex] = tab.copy(
                                            content = prev,
                                            undoStack = tab.undoStack.dropLast(1),
                                            redoStack = tab.redoStack + tab.content
                                        )
                                    }
                                }
                            },
                            enabled = (activeTab?.undoStack?.isNotEmpty() == true)
                        ) { Icon(Icons.Default.Undo, contentDescription = "Undo") }

                        IconButton(
                            onClick = {
                                val tab = activeTab ?: return@IconButton
                                if (tab.redoStack.isNotEmpty()) {
                                    val next = tab.redoStack.last()
                                    openTabs = openTabs.toMutableList().also {
                                        it[activeTabIndex] = tab.copy(
                                            content = next,
                                            undoStack = tab.undoStack + tab.content,
                                            redoStack = tab.redoStack.dropLast(1)
                                        )
                                    }
                                }
                            },
                            enabled = (activeTab?.redoStack?.isNotEmpty() == true)
                        ) { Icon(Icons.Default.Redo, contentDescription = "Redo") }

                        IconButton(onClick = { showFindBar = !showFindBar }) {
                            Icon(Icons.Default.Search, contentDescription = "Find & Replace")
                        }
                        IconButton(onClick = {
                            saveAllDirty()
                            scope.launch { snackbarHostState.showSnackbar("Saved & Live-Reloaded") }
                        }) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Tune, contentDescription = "Settings")
                        }
                        Button(
                            onClick = {
                                saveAllDirty()
                                onRunPreview()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.padding(end = 8.dp).height(34.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Run", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Multi-Tab Strip
                if (openTabs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        openTabs.forEachIndexed { idx, tab ->
                            val selected = idx == activeTabIndex
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                    .clickable { activeTabIndex = idx }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tab.name,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (tab.isDirty) {
                                    Text(" ●", fontSize = 10.sp, color = NeonViolet)
                                }
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close Tab",
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            if (tab.isDirty) pendingCloseTabIndex = idx
                                            else {
                                                openTabs = openTabs.filterIndexed { i, _ -> i != idx }
                                                if (activeTabIndex >= openTabs.size) activeTabIndex = openTabs.lastIndex
                                            }
                                        },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Find & Replace Bar
                if (showFindBar && activeTab != null) {
                    val matchCount = if (findQuery.isNotEmpty()) {
                        Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE)
                            .findAll(activeTab.content).count()
                    } else 0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                placeholder = { Text("Find...", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                            )
                            Text("$matchCount", fontSize = 12.sp, color = ElectricCyan)
                            OutlinedTextField(
                                value = replaceQuery,
                                onValueChange = { replaceQuery = it },
                                placeholder = { Text("Replace...", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                            )
                            TextButton(onClick = {
                                if (findQuery.isNotEmpty()) {
                                    val replaced = activeTab.content.replace(findQuery, replaceQuery, ignoreCase = true)
                                    updateActiveContent(replaced)
                                }
                            }) { Text("All", fontSize = 12.sp) }
                        }
                    }
                }

                // Main Code Editor Area (Synchronized Line Numbers + Syntax Highlighting)
                if (activeTab == null) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No file open", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { scope.launch { drawerState.open() } }) {
                                Text("Open File Tree")
                            }
                        }
                    }
                } else {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    val lineCount = remember(textFieldValue.text) {
                        textFieldValue.text.count { it == '
' } + 1
                    }
                    val syntaxVisual = remember(activeTab.file.extension) {
                        CodeSyntaxTransformation(activeTab.file.extension)
                    }
                    val lineHeightSp = (settings.fontSizeSp * 1.45f).sp

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(vScroll)
                            .padding(vertical = 8.dp)
                    ) {
                        // Line Numbers Gutter
                        Column(
                            modifier = Modifier
                                .width(44.dp)
                                .padding(end = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            for (line in 1..lineCount) {
                                Text(
                                    text = "$line",
                                    fontSize = settings.fontSizeSp.sp,
                                    lineHeight = lineHeightSp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }

                        // Code Field with Auto-Indent & Bracket Auto-Close
                        val editorModifier = if (settings.wordWrap) {
                            Modifier.weight(1f).padding(end = 12.dp)
                        } else {
                            Modifier.weight(1f).horizontalScroll(hScroll).padding(end = 16.dp)
                        }

                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = { incoming ->
                                val processed = applyAutoIndentAndBrackets(
                                    oldValue = textFieldValue,
                                    newValue = incoming,
                                    tabSize = settings.tabSize
                                )
                                textFieldValue = processed
                                updateActiveContent(processed.text)
                            },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = lineHeightSp,
                                fontFamily = FontFamily.Monospace
                            ),
                            cursorBrush = SolidColor(ElectricCyan),
                            visualTransformation = syntaxVisual,
                            modifier = editorModifier
                        )
                    }
                }

                // Optional 1-Tap Snippets Bar
                if (showSnippets) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CodeSnippets.forEach { (label, code) ->
                            SuggestionChip(
                                onClick = { insertAtCursor(code) },
                                label = { Text(label, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = ElectricCyan) }
                            )
                        }
                    }
                }

                // Bottom Quick-Symbol Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showSnippets,
                        onClick = { showSnippets = !showSnippets },
                        label = { Text("Snippets", fontSize = 11.sp) }
                    )
                    QuickSymbols.forEach { sym ->
                        FilledTonalButton(
                            onClick = { insertAtCursor(sym) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(sym, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    // Unsaved Tab Close Warning
    pendingCloseTabIndex?.let { idx ->
        val tab = openTabs.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { pendingCloseTabIndex = null },
            title = { Text("Unsaved changes") },
            text = { Text("Save changes to '${tab?.name}' before closing?") },
            confirmButton = {
                Button(onClick = {
                    saveTab(idx)
                    openTabs = openTabs.filterIndexed { i, _ -> i != idx }
                    if (activeTabIndex >= openTabs.size) activeTabIndex = openTabs.lastIndex
                    pendingCloseTabIndex = null
                }) { Text("Save & Close") }
            },
            dismissButton = {
                TextButton(onClick = {
                    openTabs = openTabs.filterIndexed { i, _ -> i != idx }
                    if (activeTabIndex >= openTabs.size) activeTabIndex = openTabs.lastIndex
                    pendingCloseTabIndex = null
                }) { Text("Discard") }
            }
        )
    }

    // Unsaved Project Exit Warning
    if (showExitUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showExitUnsavedDialog = false },
            title = { Text("Unsaved files") },
            text = { Text("You have unsaved changes. Save everything before leaving?") },
            confirmButton = {
                Button(onClick = {
                    saveAllDirty()
                    showExitUnsavedDialog = false
                    onBackToProjects()
                }) { Text("Save & Exit") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExitUnsavedDialog = false
                    onBackToProjects()
                }) { Text("Discard") }
            }
        )
    }
}

private fun applyAutoIndentAndBrackets(
    oldValue: TextFieldValue,
    newValue: TextFieldValue,
    tabSize: Int
): TextFieldValue {
    val oldText = oldValue.text
    val newText = newValue.text
    if (newText.length != oldText.length + 1) return newValue
    val cursor = newValue.selection.start
    if (cursor <= 0 || cursor > newText.length) return newValue
    val inserted = newText[cursor - 1]

    // Auto-indent on Enter
    if (inserted == '
') {
        val beforeNewline = newText.substring(0, cursor - 1)
        val lastLine = beforeNewline.substringAfterLast('
')
        val baseIndent = lastLine.takeWhile { it == ' ' || it == '	' }
        val extra = if (lastLine.trimEnd().endsWith("{") || lastLine.trimEnd().endsWith("(")) {
            " ".repeat(tabSize)
        } else ""
        val indent = baseIndent + extra
        if (indent.isNotEmpty()) {
            val result = newText.substring(0, cursor) + indent + newText.substring(cursor)
            return TextFieldValue(result, TextRange(cursor + indent.length))
        }
    }

    // Bracket & Quote Auto-Close
    val closing = when (inserted) {
        '{' -> '}'
        '(' -> ')'
        '[' -> ']'
        '"' -> '"'
        ''' -> '''
        else -> null
    }
    if (closing != null) {
        val result = newText.substring(0, cursor) + closing + newText.substring(cursor)
        return TextFieldValue(result, TextRange(cursor))
    }
    return newValue
}
