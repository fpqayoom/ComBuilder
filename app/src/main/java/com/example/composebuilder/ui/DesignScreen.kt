package com.example.composebuilder.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import com.example.composebuilder.model.NodeType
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
internal fun DesignScreen(
    vm: BuilderViewModel, tree: Boolean, mode: Int, drag: CanvasDrag, onInspect: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        ScreenBar(vm)
        Box(Modifier.weight(1f)) {
            if (tree) CanvasScreen(vm, onInspect) else PhoneCanvas(vm, mode, drag)
        }
    }
}

/** Editing actions shown in the top bar. */
@Composable
fun ToolActions(vm: BuilderViewModel, mode: Int, onMode: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var wrapMenu by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menu = true }) { Text("Templates") }
        DropdownMenu(menu, onDismissRequest = { menu = false }) {
            templates.forEach { (name, build) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { menu = false; vm.applyTemplate(build()) })
            }
        }
    }
    TextButton(onClick = onMode) { Text(listOf("Light", "Dark", "Blueprint")[mode]) }
    EditMenu(vm)
    TextButton(onClick = vm::duplicate, enabled = vm.selected.id != vm.draftRoot.id) { Text("Duplicate") }
    TextButton(onClick = vm::copySelected) { Text("Copy") }
    TextButton(onClick = vm::paste, enabled = vm.clipboard != null) { Text("Paste") }
    Box {
        TextButton(onClick = { wrapMenu = true }, enabled = vm.selected.id != vm.draftRoot.id) { Text("Wrap in") }
        DropdownMenu(wrapMenu, onDismissRequest = { wrapMenu = false }) {
            NodeType.entries.filter { it.isContainer }.forEach { type ->
                DropdownMenuItem(text = { Text(type.name) }, onClick = { wrapMenu = false; vm.wrap(type) })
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
private fun PhoneCanvas(vm: BuilderViewModel, mode: Int, drag: CanvasDrag) {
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
    val target = drag.target()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TextButton(onClick = { device = (device + 1) % devices.size }) {
                Text("$name ${width}x$height")
            }
            TextButton(onClick = { landscape = !landscape }) { Text("Rotate") }
            TextButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.25f) }) { Text("-") }
            TextButton(onClick = { zoom = 1f }) { Text("${(zoom * 100).toInt()}%") }
            TextButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2f) }) { Text("+") }
        }
        Text(
            target?.let { "Drop into ${it.parent.type.name}, position ${it.index + 1}" }
                ?: "Long-press a component to drag it",
            Modifier.padding(horizontal = 12.dp),
            style = MaterialTheme.typography.labelMedium
        )
        BoxWithConstraints(
            Modifier.fillMaxSize().pointerInput(Unit) {
                // Two fingers zoom; one finger is left for scrolling and dragging
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            zoom = (zoom * event.calculateZoom()).coerceIn(0.25f, 3f)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
        ) {
          val room = maxWidth
          Box(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
          ) {
           Box(Modifier.widthIn(min = room).padding(12.dp), contentAlignment = Alignment.TopCenter) {
            Box(
                Modifier.size((width * zoom).dp, (height * zoom).dp).canvasDrag(drag),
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
                                LocalDesigner provides Designer(
                                vm.selected.id, vm::select, target?.parent?.id
                            ) { id, c -> drag.bounds[id] = c }
                            ) { RenderNode(vm.draftRoot) }
                        }
                    }
                }
            }
        }
    }
}
}
}
