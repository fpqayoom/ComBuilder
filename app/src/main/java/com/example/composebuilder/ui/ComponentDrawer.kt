package com.example.composebuilder.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.NodeType
import com.example.composebuilder.model.UiNode

private fun category(type: NodeType): String = when {
    type.isContainer -> "Layouts"
    type.name.endsWith("Button") -> "Buttons"
    type.name.endsWith("Chip") || type.name == "Badge" -> "Chips and badges"
    type.name.contains("TextField") || type.name in
        listOf("Switch", "Checkbox", "RadioButton", "Slider") -> "Inputs"
    else -> "Display"
}

@Composable
internal fun ComponentDrawer(
    drag: CanvasDrag, onBlock: (UiNode) -> Unit, onPick: (NodeType) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var closed by remember { mutableStateOf(emptySet<String>()) }
    Surface(
        Modifier.width(320.dp).fillMaxHeight().alpha(if (drag.type != null) 0f else 1f),
        shadowElevation = 12.dp
    ) {
     Column {
        Text("Tap to add, hold to drag", Modifier.padding(20.dp), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Search") }, singleLine = true
        )
        val groups = NodeType.entries
            .filter { it.name.contains(query, ignoreCase = true) }
            .groupBy { category(it) }
        val found = blocks.keys.filter { it.contains(query, ignoreCase = true) }
        LazyColumn {
            item(key = "Blocks") {
                TextButton(
                    onClick = {
                        closed = if ("Blocks" in closed) closed - "Blocks" else closed + "Blocks"
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) { Text((if ("Blocks" in closed) "▸ " else "▾ ") + "Blocks (${found.size})") }
                HorizontalDivider()
            }
            if ("Blocks" !in closed) items(found, key = { "block:$it" }) { name ->
                NavigationDrawerItem(
                    label = { Text(name) },
                    selected = false,
                    onClick = { blocks[name]?.let { onBlock(it()) } },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
            groups.forEach { (group, types) ->
                item(key = group) {
                    TextButton(
                        onClick = { closed = if (group in closed) closed - group else closed + group },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) { Text((if (group in closed) "▸ " else "▾ ") + group) }
                    HorizontalDivider()
                }
                if (group !in closed) items(types, key = { it.name }) { type ->
                    NavigationDrawerItem(
                        label = { Text(type.name) },
                        selected = false,
                        onClick = { onPick(type) },
                        modifier = Modifier.padding(horizontal = 12.dp).canvasDrag(drag, type)
                    )
                }
            }
        }
     }
    }
}
