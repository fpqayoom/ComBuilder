package com.example.composebuilder.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.composebuilder.renderer.Designer
import com.example.composebuilder.renderer.LocalDesigner
import com.example.composebuilder.renderer.RenderNode

@Composable
fun DesignScreen(vm: BuilderViewModel, onInspect: () -> Unit) {
    var visual by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val width = maxWidth
        Column {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                Box {
                    TextButton(onClick = { menu = true }) { Text("Templates") }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        templates.forEach { (name, build) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = { menu = false; vm.applyTemplate(build()) }
                            )
                        }
                    }
                }
                TextButton(onClick = { mode = (mode + 1) % 3 }) { Text("View: ${listOf("Light", "Dark", "Blueprint")[mode]}") }
                TextButton(onClick = vm::undo, enabled = vm.canUndo) { Text("Undo") }
                TextButton(onClick = vm::redo, enabled = vm.canRedo) { Text("Redo") }
                TextButton(
                    onClick = vm::duplicate,
                    enabled = vm.selected.id != vm.draftRoot.id
                ) { Text("Duplicate") }
                if (!wide) TextButton(onClick = { visual = !visual }) {
                    Text(if (visual) "Show structure" else "Show visual")
                }
            }
            Row(Modifier.weight(1f)) {
                if (wide || !visual) Box(Modifier.weight(1f)) { CanvasScreen(vm, onInspect) }
                if (wide || visual) Box(Modifier.weight(1f)) { PhoneCanvas(vm, mode, onInspect) }
                if (width >= 1100.dp) key(vm.selected.id, vm.stamp) {
                    InspectorContent(vm, Modifier.width(300.dp).fillMaxHeight())
                }
            }
        }
    }
}

private val devices = listOf(
    Triple("Phone", 360, 760),
    Triple("Small", 320, 640),
    Triple("Tablet", 800, 1200)
)

@Composable
private fun PhoneCanvas(vm: BuilderViewModel, mode: Int, onInspect: () -> Unit) {
    var device by rememberSaveable { mutableIntStateOf(0) }
    var landscape by rememberSaveable { mutableStateOf(false) }
    var zoom by rememberSaveable { mutableFloatStateOf(0.75f) }
    val (name, w, h) = devices[device]
    val width = if (landscape) h else w
    val height = if (landscape) w else h
    val colors = when (mode) {
        0 -> lightColorScheme()
        1 -> darkColorScheme()
        else -> darkColorScheme(
            surface = Color(0xFF17406D), onSurface = Color.White,
            primary = Color(0xFF90CAF9), surfaceContainerHighest = Color(0xFF235A91)
        )
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TextButton(onClick = { device = (device + 1) % devices.size }) {
                Text("$name ${width}x$height")
            }
            TextButton(onClick = { landscape = !landscape }) { Text("Rotate") }
            TextButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.25f) }) { Text("-") }
            TextButton(onClick = { zoom = 1f }) { Text("${(zoom * 100).toInt()}%") }
            TextButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2f) }) { Text("+") }
            TextButton(onClick = onInspect) { Text("Properties") }
        }
        Box(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Box(
                Modifier.size((width * zoom).dp, (height * zoom).dp),
                contentAlignment = Alignment.Center
            ) {
                MaterialTheme(colorScheme = colors) {
                    Surface(
                        Modifier.requiredSize(width.dp, height.dp)
                            .graphicsLayer { scaleX = zoom; scaleY = zoom },
                        shadowElevation = 4.dp
                    ) {
                        Box {
                            CompositionLocalProvider(
                                LocalDesigner provides Designer(vm.selected.id, vm::select)
                            ) { RenderNode(vm.draftRoot) }
                        }
                    }
                }
            }
        }
    }
}
