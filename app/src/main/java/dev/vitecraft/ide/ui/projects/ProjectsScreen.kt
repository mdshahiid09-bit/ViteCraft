package dev.vitecraft.ide.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vitecraft.ide.data.ProjectInfo
import dev.vitecraft.ide.data.StarterTemplate
import dev.vitecraft.ide.ui.theme.ElectricCyan
import dev.vitecraft.ide.ui.theme.NeonViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    projects: List<ProjectInfo>,
    onCreateProject: (name: String, template: StarterTemplate) -> Unit,
    onOpenProject: (ProjectInfo) -> Unit,
    onExportProject: (ProjectInfo) -> Unit,
    onDeleteProject: (ProjectInfo) -> Unit,
    onImportZip: () -> Unit,
    onBackupAll: () -> Unit,
    onRestoreAll: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }
    var showBackupMenu by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ProjectInfo?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vite", fontWeight = FontWeight.ExtraBold, color = ElectricCyan, fontSize = 20.sp)
                        Text("Craft", fontWeight = FontWeight.ExtraBold, color = NeonViolet, fontSize = 20.sp)
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showBackupMenu = true }) {
                            Icon(Icons.Default.CloudSync, contentDescription = "Backup & Restore")
                        }
                        DropdownMenu(expanded = showBackupMenu, onDismissRequest = { showBackupMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Backup All Projects (ZIP)") },
                                leadingIcon = { Icon(Icons.Default.Backup, contentDescription = null) },
                                onClick = {
                                    showBackupMenu = false
                                    onBackupAll()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Restore All Projects (ZIP)") },
                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                onClick = {
                                    showBackupMenu = false
                                    onRestoreAll()
                                }
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewDialog = true },
                containerColor = ElectricCyan,
                contentColor = Color.Black,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Project", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Quick Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showNewDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New React App")
                }
                OutlinedButton(
                    onClick = onImportZip,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import ZIP")
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "YOUR PROJECTS (${projects.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            if (projects.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Code,
                            contentDescription = null,
                            tint = ElectricCyan.copy(alpha = 0.5f),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No projects yet", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tap 'New Project' to launch a React + Tailwind workspace",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projects, key = { it.directory.absolutePath }) { project ->
                        val dateText = remember(project.lastModified) {
                            SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(project.lastModified))
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProject(project) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NeonViolet.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("RX", color = ElectricCyan, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(project.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "${project.fileCount} files • Updated $dateText",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onExportProject(project) }) {
                                    Icon(Icons.Default.Archive, contentDescription = "Export ZIP", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { deleteCandidate = project }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // New Project Dialog with 3 Starter Templates
    if (showNewDialog) {
        var name by remember { mutableStateOf("my-react-app") }
        var selectedTemplate by remember { mutableStateOf(StarterTemplate.REACT_JS_TAILWIND) }

        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Create React Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Project Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Starter Template", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                    StarterTemplate.entries.forEach { tpl ->
                        val active = tpl == selectedTemplate
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ElectricCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectedTemplate = tpl }
                                .padding(10.dp)
                        ) {
                            Text(tpl.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (active) ElectricCyan else MaterialTheme.colorScheme.onSurface)
                            Text(tpl.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreateProject(name, selectedTemplate)
                        showNewDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation
    deleteCandidate?.let { project ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete '${project.name}'?") },
            text = { Text("All files inside this project will be permanently removed.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteProject(project)
                        deleteCandidate = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}
