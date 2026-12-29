package com.example.composebuilder.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.*
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed interface Payload {
    data class New(val type: NodeType) : Payload
    data class Existing(val id: String) : Payload
}

private data class Slot(val parentId: String, val index: Int)

private class DragState(private val vm: BuilderViewModel) {
    var payload by mutableStateOf<Payload?>(null)
    var position by mutableStateOf(Offset.Zero)
    val slots = HashMap<Slot, LayoutCoordinates>()
    var reach = 0f

    fun target(): Slot? {
        val item = payload ?: return null
        return slots.entries.mapNotNull { (slot, coords) ->
            if (!coords.isAttached) return@mapNotNull null
            val b = coords.boundsInRoot()
            val distance = abs(position.y - b.center.y)
            val allowed = item !is Payload.Existing ||
                vm.draftRoot.canMove(item.id, slot.parentId)
            if (b.isEmpty || !allowed || distance > reach || position.x < b.left - reach) null
            else slot to distance
        }.minByOrNull { it.second }?.first
    }

    fun drop() {
        val slot = target()
        val item = payload
        payload = null
        if (slot == null) return
        when (item) {
            is Payload.New -> vm.insertNew(item.type, slot.parentId, slot.index)
            is Payload.Existing -> vm.move(item.id, slot.parentId, slot.index)
            null -> Unit
        }
    }
}

@Composable
private fun Modifier.dragSource(item: Payload, drag: DragState): Modifier {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onGloballyPositioned { coords = it }.pointerInput(item, drag) {
        detectDragGesturesAfterLongPress(
            onDragStart = { local ->
                coords?.let {
                    drag.position = it.localToRoot(local)
                    drag.payload = item
                }
            },
            onDrag = { change, amount -> change.consume(); drag.position += amount },
            onDragEnd = { drag.drop() },
            onDragCancel = { drag.payload = null }
        )
    }
}

@Composable
fun CanvasScreen(vm: BuilderViewModel, onInspect: () -> Unit) {
    val drag = remember(vm) { DragState(vm) }
    drag.reach = with(LocalDensity.current) { 40.dp.toPx() }
    val scroll = rememberScrollState()
    var origin by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(Rect.Zero) }
    val dragging = drag.payload != null

    LaunchedEffect(dragging) {
        while (dragging) {
            withFrameNanos { }
            if (drag.position.y > viewport.bottom - drag.reach) scroll.scrollBy(14f)
            else if (drag.position.y < viewport.top + drag.reach) scroll.scrollBy(-14f)
        }
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp)) {
                NodeType.entries.forEach { type ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.padding(end = 8.dp)
                            .clickable { vm.add(type) }
                            .dragSource(Payload.New(type), drag)
                    ) { Text(type.name, Modifier.padding(14.dp)) }
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                vm.draftRoot.pathTo(vm.selected.id).forEach { node ->
                    TextButton(onClick = { vm.select(node.id) }) { Text("${node.type.name} ›") }
                }
            }
            Actions(vm, onInspect)
            Column(
                Modifier.weight(1f)
                    .onGloballyPositioned { viewport = it.boundsInRoot() }
                    .verticalScroll(scroll)
                    .padding(8.dp)
            ) {
                TreeNode(vm.draftRoot, vm, drag, drag.target())
            }
        }
        drag.payload?.let { item ->
            val label = when (item) {
                is Payload.New -> item.type.name
                is Payload.Existing -> vm.draftRoot.find(item.id)?.type?.name.orEmpty()
            }
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.offset {
                    val p = drag.position - origin
                    IntOffset(p.x.roundToInt(), p.y.roundToInt() - 120)
                }
            ) { Text(label, Modifier.padding(12.dp)) }
        }
    }
}

@Composable
private fun Actions(vm: BuilderViewModel, onInspect: () -> Unit) {
    val id = vm.selected.id
    val parent = vm.draftRoot.parentOf(id)
    val index = parent?.children?.indexOfFirst { it.id == id } ?: -1
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        TextButton(onClick = onInspect) { Text("Properties") }
        TextButton(
            enabled = index > 0,
            onClick = { parent?.let { vm.move(id, it.id, index - 1) } }
        ) { Text("Move up") }
        TextButton(
            enabled = parent != null && index < parent.children.lastIndex,
            onClick = { parent?.let { vm.move(id, it.id, index + 2) } }
        ) { Text("Move down") }
        TextButton(enabled = parent != null, onClick = { vm.delete(id) }) { Text("Delete") }
    }
}

@Composable
private fun TreeNode(node: UiNode, vm: BuilderViewModel, drag: DragState, target: Slot?) {
    val selected = vm.selected.id == node.id
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(
            if (selected) 3.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(Modifier.padding(start = 8.dp, end = 4.dp)) {
            var header = Modifier.fillMaxWidth().clickable { vm.select(node.id) }
            if (node.id != vm.draftRoot.id) {
                header = header.dragSource(Payload.Existing(node.id), drag)
            }
            Text("${node.type.name}  ${node.text.take(24)}", header.padding(12.dp))
            if (node.type.isContainer) {
                node.children.forEachIndexed { i, child ->
                    key(child.id, i) { DropSlot(Slot(node.id, i), drag, target) }
                    key(child.id) { TreeNode(child, vm, drag, target) }
                }
                key(node.children.size) {
                    DropSlot(Slot(node.id, node.children.size), drag, target)
                }
            }
        }
    }
}

@Composable
private fun DropSlot(slot: Slot, drag: DragState, target: Slot?) {
    DisposableEffect(slot) { onDispose { drag.slots.remove(slot) } }
    Box(
        Modifier.fillMaxWidth().height(20.dp)
            .onGloballyPositioned { drag.slots[slot] = it }
            .padding(vertical = 7.dp)
            .background(
                if (slot == target) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
    )
}
