@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.ui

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
fun BuilderApp(vm: BuilderViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var inspecting by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val drawer = rememberDrawerState(DrawerValue.Closed)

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

    
    Autosave(vm)

    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen,
        drawerContent = {
            ComponentDrawer { type ->
                vm.add(type)
                tab = 0
                scope.launch { drawer.close() }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(vm.pages[vm.current].name, maxLines = 1) },
                    navigationIcon = {
                        TextButton(onClick = { scope.launch { drawer.open() } }) { Text("☰") }
                    },
                    actions = {
                        TextButton(onClick = vm::undo, enabled = vm.canUndo) { Text("↶") }
                        TextButton(onClick = vm::redo, enabled = vm.canRedo) { Text("↷") }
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
                                    "Export all screens (.zip)" to { exportZip.launch("screens.zip") }
                                )
                                actions.forEach { (label, action) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = { menu = false; action() }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        ) { insets ->
            Column(Modifier.padding(insets).fillMaxSize()) {
                PrimaryTabRow(selectedTabIndex = tab) {
                    listOf("Design", "Tree", "Code", "Preview").forEachIndexed { i, title ->
                        Tab(
                            selected = tab == i,
                            onClick = { if (i == 3) vm.generatePreview(); tab = i },
                            text = { Text(title) }
                        )
                    }
                }
                when (tab) {
                    0, 1 -> DesignScreen(vm, tree = tab == 1) { inspecting = true }
                    2 -> {
                        ScreenBar(vm)
                        CodeEditor(vm, Modifier.weight(1f))
                    }
                    else -> PreviewPane(vm.previewPages)
                }
            }
        }
    }
    if (inspecting) InspectorSheet(vm) { inspecting = false }
}
