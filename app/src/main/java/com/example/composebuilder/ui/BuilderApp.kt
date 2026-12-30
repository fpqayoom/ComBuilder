@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.ui

import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import androidx.compose.foundation.layout.Box
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.composebuilder.renderer.RenderNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BuilderApp(vm: BuilderViewModel, settings: AppSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun write(uri: Uri?, content: String) {
        if (uri == null) return
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!
                        .bufferedWriter().use { it.write(content) }
                }
            }
            toast(if (result.isSuccess) "Saved" else "Could not save file")
        }
    }

    val saveProject = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { write(it, vm.toJson()) }

    val exportScreen = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { write(it, vm.screenCode()) }

    val exportZip = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val files = vm.exportFiles()
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        ZipOutputStream(context.contentResolver.openOutputStream(uri, "wt")!!).use { zip ->
                            files.forEach { (name, code) ->
                                zip.putNextEntry(ZipEntry(name))
                                zip.write(code.toByteArray())
                                zip.closeEntry()
                            }
                        }
                    }
                }
                toast(if (result.isSuccess) "Exported" else "Could not export")
            }
        }
    }

    val openProject = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!
                        .bufferedReader().use { it.readText() }
                }.getOrNull()
            }
            if (text != null && vm.load(text)) tab = 0 else toast("Invalid project file")
        }
    }

    
    var nodes by remember { mutableStateOf(false) }
    var props by rememberSaveable { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableFloatStateOf(320f) }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var configure by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density
    val drag = remember(vm) { CanvasDrag(vm) }
    var dragged by remember { mutableStateOf(false) }
    LaunchedEffect(drag.type) {
        if (drag.type != null) { dragged = true; tab = 0 }
        else if (dragged) { dragged = false; nodes = false }
    }
    Autosave(vm)

    Scaffold(
        topBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    Modifier.statusBarsPadding().fillMaxWidth().padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { nodes = !nodes }) { Text("☰") }
                    Row(
                        Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Design", "Tree", "Code", "Preview").forEachIndexed { i, title ->
                            FilterChip(tab == i, {
                                if (i == 3) vm.generatePreview()
                                tab = i
                            }, { Text(title) }, Modifier.padding(end = 4.dp))
                        }
                        if (tab < 2) ToolActions(vm, mode) { mode = (mode + 1) % 3 }
                    }
                    TextButton(onClick = vm::undo, enabled = vm.canUndo) { Text("↶") }
                    TextButton(onClick = vm::redo, enabled = vm.canRedo) { Text("↷") }
                    TextButton(onClick = { props = !props; full = false }) { Text("Props") }
                    Button(onClick = { vm.generatePreview(); tab = 3 }) { Text("▶ Run") }
                    Box {
                        TextButton(onClick = { menu = true }) { Text("⋮") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            val actions = listOf<Pair<String, () -> Unit>>(
                                "Open project" to { openProject.launch(arrayOf("*/*")) },
                                "Save project" to { saveProject.launch("design.json") },
                                "Export this screen (.kt)" to {
                                    exportScreen.launch("${vm.pages[vm.current].name}Screen.kt")
                                },
                                "Export all screens (.zip)" to { exportZip.launch("screens.zip") },
                                "Settings" to { configure = true }
                            )
                            actions.forEach { (label, action) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; action() })
                            }
                        }
                    }
                }
            }
        }
    ) { insets ->
        Box(Modifier.padding(insets).fillMaxSize()) {
            val panelView: @Composable (Modifier, ((Float) -> Unit)?) -> Unit = { modifier, onDrag ->
                PropertiesPanel(vm, modifier, full, { full = !full }, onDrag, { props = false; full = false })
            }
            if (props && full) panelView(Modifier.fillMaxSize(), null)
            else Row {
                Column(Modifier.weight(1f)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            0, 1 -> DesignScreen(vm, tab == 1, mode, drag) { props = true }
                            2 -> Column {
                                ScreenBar(vm)
                                CodeEditor(vm, Modifier.weight(1f))
                            }
                            else -> PreviewPane(vm.previewPages)
                        }
                    }
                    if (props && !settings.panelRight) {
                        panelView(Modifier.fillMaxWidth().height(panel.dp)) { delta ->
                            panel = (panel - delta / density).coerceIn(120f, 600f)
                        }
                    }
                }
                if (props && settings.panelRight) panelView(Modifier.width(320.dp).fillMaxHeight(), null)
            }
            if (nodes) {
                ComponentDrawer(
                    drag,
                    onBlock = { node -> vm.insertBlock(node); tab = 0; nodes = false }
                ) { type -> vm.add(type); tab = 0; nodes = false }
            }
        }
    }
    if (configure) SettingsDialog(settings) { configure = false }
}
