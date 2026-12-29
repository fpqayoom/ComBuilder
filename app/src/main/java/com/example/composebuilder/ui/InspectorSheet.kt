@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.*

@Composable
private fun Field(
    label: String,
    initial: String,
    stateKey: Any,
    valid: (String) -> Boolean = { true },
    onValid: (String) -> Unit
) {
    var text by remember(stateKey) { mutableStateOf(initial) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; if (valid(it)) onValid(it) },
        label = { Text(label) },
        isError = !valid(text),
        modifier = Modifier.fillMaxWidth()
    )
}

private val isInt: (String) -> Boolean = { it.toIntOrNull() != null }
private val isColor: (String) -> Boolean = { it.isEmpty() || parseHex(it) != null }

@Composable
fun InspectorContent(vm: BuilderViewModel, modifier: Modifier = Modifier) {
    val node = vm.selected
    var revision by remember { mutableIntStateOf(0) }
    fun edit(change: (UiNode) -> UiNode) = vm.edit(node.id, change)
    fun setOps(ops: List<ModifierOp>) = edit { it.copy(modifiers = ops) }
    fun setOp(i: Int, op: ModifierOp) =
        setOps(node.modifiers.toMutableList().also { it[i] = op })

        Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(node.type.name, style = MaterialTheme.typography.titleLarge)
            if (node.type == NodeType.Text || node.type == NodeType.Button) {
                Field("Text", node.text, node.id) { v -> edit { it.copy(text = v) } }
                Field("Font size (8-96)", "${node.fontSize}", node.id, isInt) { v ->
                    edit { it.copy(fontSize = v.toInt()) }
                }
                Field("Text color (#RRGGBB)", node.textColor.orEmpty(), node.id, isColor) { v ->
                    edit { it.copy(textColor = v.ifEmpty { null }) }
                }
            }
            if (node.type == NodeType.TextField) {
                Field("Label", node.text, node.id) { v -> edit { it.copy(text = v) } }
            }
            if (node.type in listOf(NodeType.Column, NodeType.Row, NodeType.Card)) {
                Field("Child spacing (dp)", "${node.spacing}", node.id, isInt) { v ->
                    edit { it.copy(spacing = v.toInt()) }
                }
            }

            Text("Modifiers (applied top to bottom)", Modifier.padding(top = 16.dp))
            node.modifiers.forEachIndexed { i, op ->
                key(node.id, revision, i) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(op::class.simpleName.orEmpty(), Modifier.weight(1f))
                        fun swap(j: Int) {
                            revision++
                            setOps(node.modifiers.toMutableList().also {
                                it[i] = node.modifiers[j]
                                it[j] = op
                            })
                        }
                        TextButton(enabled = i > 0, onClick = { swap(i - 1) }) { Text("↑") }
                        TextButton(
                            enabled = i < node.modifiers.lastIndex,
                            onClick = { swap(i + 1) }
                        ) { Text("↓") }
                        TextButton(onClick = {
                            revision++
                            setOps(node.modifiers.filterIndexed { j, _ -> j != i })
                        }) { Text("✕") }
                    }
                    val id = "$revision-$i-${node.id}"
                    when (op) {
                        is ModifierOp.Padding -> Field("dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.Padding(it.toInt()))
                        }
                        is ModifierOp.Width -> Field("dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.Width(it.toInt()))
                        }
                        is ModifierOp.Height -> Field("dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.Height(it.toInt()))
                        }
                        is ModifierOp.Background ->
                            Field("Hex", op.hex, id, { parseHex(it) != null }) {
                                setOp(i, ModifierOp.Background(it))
                            }
                        is ModifierOp.CornerRadius -> Field("Radius dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.CornerRadius(it.toInt()))
                        }
                        is ModifierOp.Border -> {
                            Field("Width dp", "${op.dp}", id, isInt) {
                                setOp(i, op.copy(dp = it.toInt()))
                            }
                            Field("Hex", op.hex, "$id-hex", { parseHex(it) != null }) {
                                setOp(i, op.copy(hex = it))
                            }
                        }
                        is ModifierOp.Weight -> Field(
                            "Weight", "${op.value}", id,
                            { (it.toFloatOrNull() ?: 0f) > 0f }
                        ) { setOp(i, ModifierOp.Weight(it.toFloat())) }
                        ModifierOp.FillMaxWidth, ModifierOp.FillMaxSize -> Unit
                    }
                }
            }

            val choices = buildList {
                add(ModifierOp.Padding())
                add(ModifierOp.Background())
                add(ModifierOp.FillMaxWidth)
                add(ModifierOp.FillMaxSize)
                add(ModifierOp.Width())
                add(ModifierOp.Height())
                add(ModifierOp.CornerRadius())
                add(ModifierOp.Border())
                if (allowsWeight(vm.draftRoot.parentOf(node.id)?.type)) add(ModifierOp.Weight())
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                choices.forEach { op ->
                    TextButton(onClick = { setOps(node.modifiers + op) }) {
                        Text("+ ${op::class.simpleName}")
                    }
                }
            }
        }
}

@Composable
fun InspectorSheet(vm: BuilderViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) { InspectorContent(vm) }
}
