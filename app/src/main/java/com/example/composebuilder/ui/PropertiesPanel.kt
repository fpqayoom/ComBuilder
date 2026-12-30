package com.example.composebuilder.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PropertiesPanel(
    vm: BuilderViewModel, modifier: Modifier, full: Boolean,
    onFull: () -> Unit, onDrag: ((Float) -> Unit)?, onClose: () -> Unit
) {
    val drag = rememberDraggableState { onDrag?.invoke(it) }
    Surface(modifier, tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .draggable(drag, Orientation.Vertical, enabled = onDrag != null && !full)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (onDrag != null) "═  Properties" else "Properties", Modifier.weight(1f))
                TextButton(onClick = onFull) { Text(if (full) "Exit full screen" else "Full screen") }
                TextButton(onClick = onClose) { Text("✕") }
            }
            key(vm.selected.id, vm.stamp) { InspectorContent(vm, Modifier.weight(1f)) }
        }
    }
}
