package com.example.composebuilder.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.NodeType

private fun category(type: NodeType): String = when {
    type.isContainer -> "Layouts"
    type.name.endsWith("Button") -> "Buttons"
    type.name.endsWith("Chip") || type.name == "Badge" -> "Chips and badges"
    type.name.contains("TextField") || type.name in
        listOf("Switch", "Checkbox", "RadioButton", "Slider") -> "Inputs"
    else -> "Display"
}

@Composable
fun ComponentDrawer(onPick: (NodeType) -> Unit) {
    var query by remember { mutableStateOf("") }
    var closed by remember { mutableStateOf(emptySet<String>()) }
    ModalDrawerSheet(Modifier.width(320.dp)) {
        Text("Components", Modifier.padding(20.dp), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Search") }, singleLine = true
        )
        val groups = NodeType.entries
            .filter { it.name.contains(query, ignoreCase = true) }
            .groupBy { category(it) }
        LazyColumn {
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
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}
