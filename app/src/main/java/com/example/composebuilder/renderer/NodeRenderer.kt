package com.example.composebuilder.renderer

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.compositionLocalOf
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

/** Provided only by the design canvas; null in the clean Preview tab. */
class Designer(val selectedId: String, val select: (String) -> Unit)
val LocalDesigner = compositionLocalOf<Designer?> { null }

private fun buildModifier(
    node: UiNode,
    weigh: ((Modifier, Float) -> Modifier)?,
    base: Modifier
): Modifier {
    var m: Modifier = base
    node.modifiers.forEach { op ->
        m = when (op) {
            is ModifierOp.Padding -> m.padding(op.dp.dp)
            is ModifierOp.Background ->
                parseHex(op.hex)?.let { m.background(Color(it)) } ?: m
            ModifierOp.FillMaxWidth -> m.fillMaxWidth()
            ModifierOp.FillMaxSize -> m.fillMaxSize()
            is ModifierOp.Width -> m.width(op.dp.dp)
            is ModifierOp.Height -> m.height(op.dp.dp)
            is ModifierOp.CornerRadius -> m.clip(RoundedCornerShape(op.dp.dp))
            is ModifierOp.Border ->
                parseHex(op.hex)?.let { m.border(op.dp.dp, Color(it)) } ?: m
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
    val designer = LocalDesigner.current
    var base: Modifier = Modifier
    if (designer != null) {
        val selected = designer.selectedId == node.id
        base = base
            .border(if (selected) 2.dp else 1.dp, if (selected) Color(0xFF1565C0) else Color(0x33000000))
            .clickable { designer.select(node.id) }
        if (node.type.isContainer) base = base.defaultMinSize(48.dp, 48.dp)
    }
    val modifier = buildModifier(node, weigh, base)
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
        NodeType.Button -> Button(onClick = { designer?.select?.invoke(node.id) }, modifier = modifier) { NodeText(node) }
        NodeType.Spacer -> Spacer(modifier)
        NodeType.Divider -> HorizontalDivider(modifier)
        NodeType.TextField -> Box(modifier, propagateMinConstraints = true) {
            var value by remember(node.id) { mutableStateOf("") }
            OutlinedTextField(value, { value = it }, label = { Text(node.text) })
            if (designer != null) {
                Box(Modifier.matchParentSize().clickable { designer.select(node.id) })
            }
        }
        NodeType.Switch, NodeType.Checkbox -> {
            var on by remember(node.id) { mutableStateOf(false) }
            val change: (Boolean) -> Unit = {
                if (designer != null) designer.select(node.id) else on = it
            }
            if (node.type == NodeType.Switch) Switch(on, change, modifier)
            else Checkbox(on, change, modifier)
        }
        NodeType.Image -> Box(modifier, contentAlignment = Alignment.Center) { Text("Image") }
    }
}
