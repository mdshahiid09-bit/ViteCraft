package dev.vitecraft.ide.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vitecraft.ide.data.IdeSettings
import dev.vitecraft.ide.data.ThemePreset
import dev.vitecraft.ide.ui.theme.ElectricCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    current: IdeSettings,
    onSave: (IdeSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var theme by remember { mutableStateOf(current.themePreset) }
    var fontSize by remember { mutableFloatStateOf(current.fontSizeSp.toFloat()) }
    var tabSize by remember { mutableIntStateOf(current.tabSize) }
    var wordWrap by remember { mutableStateOf(current.wordWrap) }
    var autoSave by remember { mutableStateOf(current.autoSave) }
    var portText by remember { mutableStateOf(current.localhostPort.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ViteCraft Settings", color = ElectricCyan, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Theme Preset", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ThemePreset.entries.forEach { preset ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = theme == preset, onClick = { theme = preset })
                            Text(preset.label, fontSize = 13.sp)
                        }
                    }
                }

                Text("Editor Font Size: ${fontSize.toInt()}sp", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 11f..22f, steps = 10)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Tab Width", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4).forEach { size ->
                            FilterChip(selected = tabSize == size, onClick = { tabSize = size }, label = { Text("$size spaces") })
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Word Wrap", fontSize = 13.sp)
                    Switch(checked = wordWrap, onCheckedChange = { wordWrap = it })
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Auto-Save & Live Reload", fontSize = 13.sp)
                    Switch(checked = autoSave, onCheckedChange = { autoSave = it })
                }

                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Localhost Port (1024-65535)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val port = portText.toIntOrNull()?.coerceIn(1024, 65535) ?: 8080
                onSave(
                    IdeSettings(
                        themePreset = theme,
                        fontSizeSp = fontSize.toInt(),
                        tabSize = tabSize,
                        wordWrap = wordWrap,
                        autoSave = autoSave,
                        localhostPort = port
                    )
                )
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
