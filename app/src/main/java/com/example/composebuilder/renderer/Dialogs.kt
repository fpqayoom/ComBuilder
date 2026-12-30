@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.renderer

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.*

@Composable
internal fun RenderDialog(node: UiNode, modifier: Modifier) {
    val designer = LocalDesigner.current
    val navigate = LocalNavigate.current
    var open by remember(node.id) { mutableStateOf(false) }
    var picked by remember(node.id, node.selected) { mutableIntStateOf(node.selected) }
    val labels = node.itemList()
    val select = { designer?.select?.invoke(node.id) }
    when (node.type) {
        NodeType.AlertDialog -> {
            val confirm: @Composable () -> Unit = {
                TextButton(onClick = {
                    if (designer != null) select()
                    else {
                        open = false
                        if (node.target.isNotEmpty()) navigate(node.target)
                    }
                }) { Text(node.actionText) }
            }
            val dismiss: @Composable () -> Unit = {
                TextButton(onClick = { open = false; select() }) { Text(node.navText) }
            }
            if (designer != null) {
                Surface(modifier, shape = MaterialTheme.shapes.large, shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(24.dp)) {
                        Text(node.text, style = MaterialTheme.typography.headlineSmall)
                        Text(node.placeholder, Modifier.padding(vertical = 16.dp))
                        Row { dismiss(); confirm() }
                    }
                }
            } else {
                Button(onClick = { open = true }, modifier = modifier) { Text(node.text) }
                if (open) AlertDialog(
                    onDismissRequest = { open = false },
                    confirmButton = confirm, dismissButton = dismiss,
                    title = { Text(node.text) }, text = { Text(node.placeholder) }
                )
            }
        }
        NodeType.DropdownMenu -> Box(modifier) {
            OutlinedButton(onClick = { if (designer != null) select() else open = true }) {
                Text(node.text + " ▾")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                labels.forEach { label ->
                    DropdownMenuItem(text = { Text(label) }, onClick = {
                        open = false
                        if (node.linkItems) navigate(label)
                    })
                }
            }
        }
        NodeType.Snackbar -> Snackbar(
            modifier,
            action = {
                if (node.actionText.isNotEmpty()) {
                    TextButton(onClick = { select() }) {
                        Text(node.actionText, color = MaterialTheme.colorScheme.inversePrimary)
                    }
                }
            }
        ) { Text(node.text) }
        NodeType.SegmentedButtons -> SingleChoiceSegmentedButtonRow(modifier) {
            labels.forEachIndexed { i, label ->
                SegmentedButton(
                    selected = i == picked,
                    onClick = { if (designer != null) select() else picked = i },
                    shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                    enabled = !node.disabled
                ) { Text(label) }
            }
        }
        else -> Unit
    }
}
