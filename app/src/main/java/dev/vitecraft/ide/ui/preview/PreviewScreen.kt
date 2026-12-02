package dev.vitecraft.ide.ui.preview

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.vitecraft.ide.data.ConsoleEntry
import dev.vitecraft.ide.data.DomNodeInfo
import dev.vitecraft.ide.data.PreviewViewport
import dev.vitecraft.ide.server.ServerForegroundService
import dev.vitecraft.ide.ui.theme.ElectricCyan
import dev.vitecraft.ide.ui.theme.NeonViolet
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    url: String,
    projectName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val serverState by ServerForegroundService.state.collectAsState()

    var viewport by remember { mutableStateOf(PreviewViewport.MOBILE) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var consoleLogs by remember { mutableStateOf<List<ConsoleEntry>>(emptyList()) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var showDomSheet by remember { mutableStateOf(false) }
    var domNodes by remember { mutableStateOf<List<DomNodeInfo>>(emptyList()) }
    var selectedDomId by remember { mutableStateOf<String?>(null) }

    val errorCount = remember(consoleLogs) { consoleLogs.count { it.level == "error" } }

    fun fetchDomTree() {
        webViewRef?.evaluateJavascript("window.__vitecraftGetDomTree && window.__vitecraftGetDomTree()") { raw ->
            if (raw.isNullOrBlank() || raw == "null") return@evaluateJavascript
            runCatching {
                val unescaped = org.json.JSONTokener(raw).nextValue() as String
                val arr = JSONArray(unescaped)
                val parsed = mutableListOf<DomNodeInfo>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsed.add(
                        DomNodeInfo(
                            id = o.optString("id"),
                            depth = o.optInt("depth"),
                            tag = o.optString("tag"),
                            domId = o.optString("domId"),
                            classes = o.optString("classes"),
                            text = o.optString("text"),
                            size = o.optString("size"),
                            color = o.optString("color"),
                            bg = o.optString("bg"),
                            fontSize = o.optString("fontSize")
                        )
                    )
                }
                domNodes = parsed
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Editor")
                    }
                },
                title = {
                    Column {
                        Text(projectName, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            text = if (serverState.isRunning) url else "Starting localhost...",
                            fontSize = 11.sp,
                            color = ElectricCyan,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload")
                    }
                    IconButton(onClick = {
                        fetchDomTree()
                        showDomSheet = true
                    }) {
                        Icon(Icons.Default.AccountTree, contentDescription = "DOM Inspector")
                    }
                    IconButton(onClick = { showConsoleSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (errorCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text("$errorCount", fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = "JS Console")
                        }
                    }
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in Chrome", tint = ElectricCyan)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF0A0D12))
        ) {
            // Mobile / Tablet / Desktop Viewport Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewViewport.entries.forEach { mode ->
                    FilterChip(
                        selected = viewport == mode,
                        onClick = { viewport = mode },
                        label = { Text(mode.label, fontSize = 12.sp) }
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (serverState.isRunning) "LIVE" else "OFFLINE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (serverState.isRunning) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                )
            }

            // WebView Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                val frameModifier = when (viewport) {
                    PreviewViewport.MOBILE -> Modifier.fillMaxHeight().widthIn(max = 390.dp).fillMaxWidth()
                    PreviewViewport.TABLET -> Modifier.fillMaxHeight().widthIn(max = 768.dp).fillMaxWidth()
                    PreviewViewport.DESKTOP -> Modifier.fillMaxSize()
                }

                AndroidView(
                    modifier = frameModifier,
                    factory = { ctx ->
                        WebView(ctx).apply {
                            @SuppressLint("SetJavaScriptEnabled")
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onConsole(level: String, message: String) {
                                    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                                    val entry = ConsoleEntry(System.nanoTime(), level, message, time)
                                    post { consoleLogs = (consoleLogs + entry).takeLast(300) }
                                }
                            }, "ViteCraftBridge")
                            loadUrl(url)
                            webViewRef = this
                        }
                    },
                    update = { wv ->
                        wv.settings.userAgentString = if (viewport == PreviewViewport.DESKTOP) {
                            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36"
                        } else null
                    }
                )
            }
        }
    }

    // Live JS Console & Error Viewer Sheet
    if (showConsoleSheet) {
        ModalBottomSheet(onDismissRequest = { showConsoleSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 460.dp).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("JS Console (${consoleLogs.size})", fontWeight = FontWeight.Bold, color = ElectricCyan)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        val allText = consoleLogs.joinToString("\n") { "[${it.timestamp}] ${it.level.uppercase()}: ${it.message}" }
                        clipboard.setText(AnnotatedString(allText))
                    }) { Text("Copy") }
                    TextButton(onClick = { consoleLogs = emptyList() }) { Text("Clear") }
                }
                HorizontalDivider()
                if (consoleLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No console logs yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(consoleLogs, key = { it.id }) { item ->
                            val color = when (item.level) {
                                "error" -> Color(0xFFFF6B81)
                                "warn" -> Color(0xFFFBBF24)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = "[${item.timestamp}] ${item.level.uppercase()}: ${item.message}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }

    // In-App DOM / HTML Element Inspector Sheet
    if (showDomSheet) {
        ModalBottomSheet(onDismissRequest = { showDomSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 480.dp).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("DOM Element Inspector (${domNodes.size})", fontWeight = FontWeight.Bold, color = NeonViolet)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { fetchDomTree() }) { Text("Refresh") }
                }
                HorizontalDivider()
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(domNodes, key = { it.id }) { node ->
                        val isSel = node.id == selectedDomId
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) ElectricCyan.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    selectedDomId = node.id
                                    webViewRef?.evaluateJavascript("window.__vitecraftHighlight && window.__vitecraftHighlight('${node.id}')", null)
                                }
                                .padding(start = (8 + node.depth * 12).dp, top = 6.dp, bottom = 6.dp, end = 8.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append("<${node.tag}")
                                    if (node.domId.isNotBlank()) append(" #${node.domId}")
                                    if (node.classes.isNotBlank()) append(" .${node.classes.take(36)}")
                                    append(">")
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = ElectricCyan
                            )
                            Text(
                                text = "${node.size} • ${node.fontSize}" + if (node.text.isNotBlank()) " • '${node.text}'" else "",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
