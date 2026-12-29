package com.example.composebuilder.ui

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

@Composable
fun Autosave(vm: BuilderViewModel) {
    val dir = LocalContext.current.filesDir
    LaunchedEffect(vm) {
        val file = File(dir, "autosave.json")
        if (vm.isBlank) {
            val text = withContext(Dispatchers.IO) { runCatching { file.readText() }.getOrNull() }
            if (text != null) vm.load(text)
        }
        snapshotFlow { vm.toJson() }.collectLatest { json ->
            delay(500)
            withContext(Dispatchers.IO) {
                runCatching {
                    val temp = File(dir, "autosave.tmp")
                    temp.writeText(json)
                    temp.renameTo(file)
                }
            }
        }
    }
}
