package com.example.composebuilder.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.composebuilder.model.*

internal class DropTarget(val parent: UiNode, val index: Int)

/** Drag and drop on the rendered phone preview. */
internal class CanvasDrag(private val vm: BuilderViewModel) {
    val bounds = HashMap<String, LayoutCoordinates>()
    var type by mutableStateOf<NodeType?>(null)
    var nodeId by mutableStateOf<String?>(null)
    var point by mutableStateOf(Offset.Zero)

    private fun rect(id: String) = bounds[id]?.takeIf { it.isAttached }?.boundsInRoot()

    private fun deepest(node: UiNode, accept: (UiNode) -> Boolean): UiNode? {
        if (node.id == nodeId) return null
        for (child in node.children.asReversed()) {
            deepest(child, accept)?.let { return it }
        }
        return node.takeIf { accept(it) && rect(it.id)?.contains(point) == true }
    }

    fun grab() {
        nodeId = null
        val hit = deepest(vm.draftRoot) { true } ?: return
        if (hit.id != vm.draftRoot.id) {
            vm.select(hit.id)
            nodeId = hit.id
        }
    }

    fun target(): DropTarget? {
        if (type == null && nodeId == null) return null
        val parent = deepest(vm.draftRoot) { it.type.isContainer } ?: return null
        val index = if (parent.type == NodeType.Box) parent.children.size
        else parent.children.count { child ->
            rect(child.id)?.let {
                if (parent.type == NodeType.Row || parent.type == NodeType.LazyRow) it.center.x < point.x
                else it.center.y < point.y
            } == true
        }
        return DropTarget(parent, index)
    }

    fun drop() {
        val target = target()
        val newType = type
        val moved = nodeId
        cancel()
        if (target == null) return
        if (newType != null) vm.insertNew(newType, target.parent.id, target.index)
        else if (moved != null) vm.move(moved, target.parent.id, target.index)
    }

    fun cancel() {
        type = null
        nodeId = null
    }
}

/** [newType] is null on the preview itself, where the touched component is picked up. */
@Composable
internal fun Modifier.canvasDrag(drag: CanvasDrag, newType: NodeType? = null): Modifier {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onGloballyPositioned { coords = it }.pointerInput(drag, newType) {
        detectDragGesturesAfterLongPress(
            onDragStart = { local ->
                coords?.let {
                    drag.point = it.localToRoot(local)
                    if (newType != null) drag.type = newType else drag.grab()
                }
            },
            onDrag = { change, amount -> change.consume(); drag.point += amount },
            onDragEnd = { drag.drop() },
            onDragCancel = { drag.cancel() }
        )
    }
}
