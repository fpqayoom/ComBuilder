@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.ui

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
import com.example.composebuilder.codegen.CodeGenerator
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

    val exportCode = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { write(it, vm.generatedCode.ifEmpty { CodeGenerator.generate(vm.draftRoot) }) }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Builder") },
                actions = {
                    TextButton(onClick = { openProject.launch(arrayOf("*/*")) }) { Text("Open") }
                    TextButton(onClick = { saveProject.launch("design.json") }) { Text("Save") }
                    Button(onClick = { vm.generatePreview(); tab = 1 }) {
                        Text("Generate Preview")
                    }
                }
            )
        }
    ) { insets ->
        Column(Modifier.padding(insets).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tab) {
                listOf("Canvas", "Preview", "Code").forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                }
            }
            val preview = vm.previewRoot
            when {
                tab == 0 -> CanvasScreen(vm) { inspecting = true }
                preview == null -> Text("Tap Generate Preview first.", Modifier.padding(16.dp))
                tab == 1 -> Box(Modifier.fillMaxSize()) { RenderNode(preview) }
                else -> Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(8.dp)) {
                        Button(onClick = {
                            context.getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("kt", vm.generatedCode))
                            toast("Copied")
                        }) { Text("Copy") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { exportCode.launch("GeneratedScreen.kt") }) {
                            Text("Export .kt")
                        }
                    }
                    SelectionContainer(
                        Modifier.weight(1f)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            vm.generatedCode,
                            Modifier.padding(12.dp),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
    if (inspecting) InspectorSheet(vm) { inspecting = false }
}
