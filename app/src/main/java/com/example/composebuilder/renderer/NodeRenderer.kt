package com.example.composebuilder.renderer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composebuilder.model.ModifierOp
import com.example.composebuilder.model.NodeType
import com.example.composebuilder.model.UiNode
import com.example.composebuilder.model.parseHex

private fun buildModifier(node: UiNode, weigh: ((Modifier, Float) -> Modifier)?): Modifier {
    var m: Modifier = Modifier
    node.modifiers.forEach { op ->
        m = when (op) {
            is ModifierOp.Padding -> m.padding(op.dp.dp)
            is ModifierOp.Background ->
                parseHex(op.hex)?.let { m.background(Color(it)) } ?: m
            ModifierOp.FillMaxWidth -> m.fillMaxWidth()
            ModifierOp.FillMaxSize -> m.fillMaxSize()
            is ModifierOp.Width -> m.width(op.dp.dp)
            is ModifierOp.Height -> m.height(op.dp.dp)
            is ModifierOp.Weight -> weigh?.invoke(m, op.value) ?: m
        }
    }
    val hasBackground = node.modifiers.any {
        it is ModifierOp.Background && parseHex(it.hex) != null
    }
    if (node.type == NodeType.Image && !hasBackground) {
        m = m.background(Color(0xFFCCCCCC))
    }
    return m
}

@Composable
private fun NodeText(node: UiNode, modifier: Modifier = Modifier) {
    Text(
        text = node.text,
        modifier = modifier,
        fontSize = node.fontSize.sp,
        color = parseHex(node.textColor)?.let { Color(it) } ?: Color.Unspecified
    )
}

@Composable
private fun ColumnScope.ColumnChildren(node: UiNode, weighted: Boolean) {
    val weigh: ((Modifier, Float) -> Modifier)? =
        if (weighted) ({ m, w -> m.weight(w) }) else null
    node.children.forEach { child ->
        key(child.id) { RenderNode(child, weigh) }
    }
}

@Composable
fun RenderNode(node: UiNode, weigh: ((Modifier, Float) -> Modifier)? = null) {
    val modifier = buildModifier(node, weigh)
    val gap = Arrangement.spacedBy(node.spacing.dp)
    when (node.type) {
        NodeType.Column -> Column(modifier, verticalArrangement = gap) {
            ColumnChildren(node, weighted = true)
        }
        NodeType.Row -> Row(modifier, horizontalArrangement = gap) {
            node.children.forEach { child ->
                key(child.id) { RenderNode(child) { m, w -> m.weight(w) } }
            }
        }
        NodeType.Box -> Box(modifier) {
            node.children.forEach { key(it.id) { RenderNode(it) } }
        }
        NodeType.Card -> Card(modifier) {
            Column(verticalArrangement = gap) { ColumnChildren(node, weighted = false) }
        }
        NodeType.Text -> NodeText(node, modifier)
        NodeType.Button -> Button(onClick = {}, modifier = modifier) { NodeText(node) }
        NodeType.Spacer -> Spacer(modifier)
        NodeType.Image -> Box(modifier, contentAlignment = Alignment.Center) { Text("Image") }
    }
}
