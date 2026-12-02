package dev.vitecraft.ide.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vitecraft.ide.data.FileNode
import dev.vitecraft.ide.ui.theme.ElectricCyan
import dev.vitecraft.ide.ui.theme.NeonViolet
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FileTreeDrawer(
    projectName: String,
    projectRoot: File,
    tree: List<FileNode>,
    activeFilePath: String?,
    dirtyFilePaths: Set<String>,
    onFileClick: (File) -> Unit,
    onCreateFile: (parentDir: File, fileName: String) -> Unit,
    onCreateFolder: (parentDir: File, folderName: String) -> Unit,
    onRename: (target: File, newName: String) -> Unit,
    onDuplicate: (target: File) -> Unit,
    onDelete: (target: File) -> Unit,
    onRefresh: () -> Unit,
    onExportZip: () -> Unit,
    onBackToProjects: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedPaths by remember { mutableStateOf(setOf("src", "src/components", "src/pages")) }
    var actionTarget by remember { mutableStateOf<FileNode?>(null) }
    var createDialogState by remember { mutableStateOf<Pair<File, Boolean>?>(null) } // Pair(parentDir, isFolder)
    var renameTarget by remember { mutableStateOf<FileNode?>(null) }
    var deleteTarget by remember { mutableStateOf<FileNode?>(null) }
    val clipboard = LocalClipboardManager.current

    fun flatten(nodes: List<FileNode>): List<FileNode> {
        val result = mutableListOf<FileNode>()
        for (node in nodes) {
            if (searchQuery.isNotBlank()) {
                if (node.name.contains(searchQuery, ignoreCase = true)) result.add(node)
                if (node.isDirectory) result.addAll(flatten(node.children))
            } else {
                result.add(node)
                if (node.isDirectory && expandedPaths.contains(node.relativePath)) {
                    result.addAll(flatten(node.children))
                }
            }
        }
        return result
    }

    val visibleNodes = remember(tree, expandedPaths, searchQuery) { flatten(tree) }

    ModalDrawerSheet(
        modifier = Modifier.width(310.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        // Explorer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToProjects, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Projects", tint = ElectricCyan)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = projectName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("EXPLORER", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { createDialogState = projectRoot to false }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.NoteAdd, contentDescription = "New File", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { createDialogState = projectRoot to true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = "New Folder", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { expandedPaths = emptySet() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.UnfoldLess, contentDescription = "Collapse All", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
            }
        }

        // Search Filter
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search files...", fontSize = 12.sp) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
        )

        Spacer(Modifier.height(4.dp))

        // Tree List
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(visibleNodes, key = { it.file.absolutePath }) { node ->
                val isActive = node.file.absolutePath == activeFilePath
                val isDirty = dirtyFilePaths.contains(node.file.absolutePath)
                val isExpanded = expandedPaths.contains(node.relativePath)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isActive) ElectricCyan.copy(alpha = 0.14f) else Color.Transparent)
                        .combinedClickable(
                            onClick = {
                                if (node.isDirectory) {
                                    expandedPaths = if (isExpanded) expandedPaths - node.relativePath
                                    else expandedPaths + node.relativePath
                                } else {
                                    onFileClick(node.file)
                                }
                            },
                            onLongClick = { actionTarget = node }
                        )
                        .padding(start = (8 + node.depth * 14).dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (node.isDirectory) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = Color(0xFFFBBF24)
                        )
                    } else {
                        Spacer(Modifier.width(18.dp))
                        FileBadge(node.name)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = node.name,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (isActive) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isDirty) {
                        Text("●", color = NeonViolet, fontSize = 10.sp, modifier = Modifier.padding(end = 4.dp))
                    }
                    IconButton(onClick = { actionTarget = node }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Actions",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        TextButton(
            onClick = onExportZip,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Export Project as ZIP")
        }
    }

    // Action Bottom Sheet
    actionTarget?.let { node ->
        ModalBottomSheet(onDismissRequest = { actionTarget = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = node.relativePath,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                if (node.isDirectory) {
                    SheetAction(Icons.Default.NoteAdd, "New File Here") {
                        createDialogState = node.file to false
                        actionTarget = null
                    }
                    SheetAction(Icons.Default.CreateNewFolder, "New Folder Here") {
                        createDialogState = node.file to true
                        actionTarget = null
                    }
                }
                SheetAction(Icons.Default.DriveFileRenameOutline, "Rename") {
                    renameTarget = node
                    actionTarget = null
                }
                SheetAction(Icons.Default.ContentCopy, "Duplicate") {
                    onDuplicate(node.file)
                    actionTarget = null
                }
                SheetAction(Icons.Default.Link, "Copy Relative Path") {
                    clipboard.setText(AnnotatedString("./${node.relativePath}"))
                    actionTarget = null
                }
                SheetAction(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error) {
                    deleteTarget = node
                    actionTarget = null
                }
            }
        }
    }

    // Create File/Folder Dialog
    createDialogState?.let { (parentDir, isFolder) ->
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createDialogState = null },
            title = { Text(if (isFolder) "New Folder" else "New File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text(if (isFolder) "Folder name" else "File name (e.g. Card.jsx)") },
                        singleLine = true
                    )
                    if (!isFolder) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(".jsx", ".tsx", ".css", ".js", ".json").forEach { ext ->
                                AssistChip(
                                    onClick = { if (!input.endsWith(ext)) input += ext },
                                    label = { Text(ext, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (input.isNotBlank()) {
                        if (isFolder) onCreateFolder(parentDir, input) else onCreateFile(parentDir, input)
                        createDialogState = null
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { createDialogState = null }) { Text("Cancel") }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { node ->
        var newName by remember { mutableStateOf(node.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("New name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank() && newName != node.name) {
                        onRename(node.file, newName)
                    }
                    renameTarget = null
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { node ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete '${node.name}'?") },
            text = {
                Text(
                    if (node.isDirectory) "This will permanently delete this folder and all files inside it."
                    else "This file will be permanently deleted."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(node.file)
                        deleteTarget = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = tint, fontSize = 15.sp)
    }
}

@Composable
private fun FileBadge(name: String) {
    val (tag, color) = when (name.substringAfterLast('.', "").lowercase()) {
        "jsx", "tsx" -> "RX" to ElectricCyan
        "js" -> "JS" to Color(0xFFFACC15)
        "ts" -> "TS" to Color(0xFF3B82F6)
        "css" -> "CS" to Color(0xFF38BDF8)
        "html" -> "HT" to Color(0xFFF97316)
        "json" -> "{}" to Color(0xFF4ADE80)
        else -> "TX" to Color(0xFF94A3B8)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(tag, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
