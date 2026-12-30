@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.composebuilder.renderer

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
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
class Designer(
    val selectedId: String,
    val select: (String) -> Unit,
    val dropId: String? = null,
    val place: (String, LayoutCoordinates) -> Unit = { _, _ -> }
)
/** Set by the interactive preview. */
val LocalNavigate = compositionLocalOf<(String) -> Unit> { {} }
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
            is ModifierOp.Alpha -> m.alpha(op.percent / 100f)
            is ModifierOp.Rotate -> m.rotate(op.degrees.toFloat())
            is ModifierOp.Shadow -> m.shadow(op.dp.dp)
            is ModifierOp.Size -> m.size(op.dp.dp)
            is ModifierOp.Offset -> m.offset(op.x.dp, op.y.dp)
            is ModifierOp.AspectRatio -> m.aspectRatio(op.ratio)
            ModifierOp.FillMaxHeight -> m.fillMaxHeight()
            is ModifierOp.Scale -> m.scale(op.percent / 100f)
            is ModifierOp.WidthFraction -> m.fillMaxWidth(op.percent / 100f)
            is ModifierOp.MinHeight -> m.heightIn(min = op.dp.dp)
            ModifierOp.WrapContent -> m.wrapContentSize()
            is ModifierOp.PaddingHorizontal -> m.padding(horizontal = op.dp.dp)
            is ModifierOp.PaddingVertical -> m.padding(vertical = op.dp.dp)
            ModifierOp.Circle -> m.clip(CircleShape)
            is ModifierOp.Gradient -> {
                val a = parseHex(op.start)
                val b = parseHex(op.end)
                if (a == null || b == null) m
                else m.background(Brush.horizontalGradient(listOf(Color(a), Color(b))))
            }
            is ModifierOp.MinWidth -> m.widthIn(min = op.dp.dp)
            is ModifierOp.MaxWidth -> m.widthIn(max = op.dp.dp)
            is ModifierOp.Extra -> extraModifiers[op.name]?.render?.invoke(
                m, op.value, parseHex(op.hex)?.let { Color(it) } ?: Color.Gray) ?: m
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

private fun tint(hex: String?) = parseHex(hex)?.let { Color(it) } ?: Color.Unspecified

@Composable
private fun NodeText(node: UiNode, modifier: Modifier = Modifier) {
    Text(
        text = node.text,
        modifier = modifier,
        fontSize = node.fontSize.sp,
        fontStyle = if (node.italic) FontStyle.Italic else null,
        textDecoration = if (node.underline) TextDecoration.Underline else null,
        maxLines = if (node.maxLines == 0) Int.MAX_VALUE else node.maxLines,
        overflow = TextOverflow.Ellipsis,
        minLines = node.minLines,
        softWrap = !node.noWrap,
        fontWeight = if (node.weight > 0) FontWeight(node.weight)
        else if (node.bold) FontWeight.Bold else null,
        textAlign = listOf(null, TextAlign.Start, TextAlign.Center, TextAlign.End)[node.align],
        fontFamily = listOf(null, FontFamily.Serif, FontFamily.Monospace, FontFamily.Cursive)[node.family],
        letterSpacing = if (node.letterSpacing > 0) node.letterSpacing.sp else TextUnit.Unspecified,
        lineHeight = if (node.lineHeight > 0) node.lineHeight.sp else TextUnit.Unspecified,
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
    val navigate = LocalNavigate.current
    val tap: () -> Unit = {
        if (designer != null) designer.select(node.id)
        else if (node.target.isNotEmpty()) navigate(node.target)
    }
    var base: Modifier = Modifier
    if (designer != null) {
        val selected = designer.selectedId == node.id
        val drop = designer.dropId == node.id
        base = base
            .onGloballyPositioned { designer.place(node.id, it) }
            .border(
                if (drop) 3.dp else if (selected) 2.dp else 1.dp,
                if (drop) Color(0xFF00C853) else if (selected) Color(0xFF1565C0) else Color(0x33000000)
            )
            .clickable { designer.select(node.id) }
        if (node.type.isContainer) base = base.defaultMinSize(48.dp, 48.dp)
    }
    val modifier = buildModifier(node, weigh, base)
    val gap = Arrangement.spacedBy(node.spacing.dp)
    val vertical: Arrangement.Vertical = when (node.arrange) {
        1 -> Arrangement.SpaceBetween
        2 -> Arrangement.SpaceAround
        3 -> Arrangement.SpaceEvenly
        else -> gap
    }
    val horizontal: Arrangement.Horizontal = when (node.arrange) {
        1 -> Arrangement.SpaceBetween
        2 -> Arrangement.SpaceAround
        3 -> Arrangement.SpaceEvenly
        else -> gap
    }
    when (node.type) {
        NodeType.Column -> Column(
            modifier, verticalArrangement = vertical,
            horizontalAlignment = if (node.centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            ColumnChildren(node, weighted = true)
        }
        NodeType.Row -> Row(
            modifier, horizontalArrangement = horizontal,
            verticalAlignment = if (node.centered) Alignment.CenterVertically else Alignment.Top
        ) {
            node.children.forEach { child ->
                key(child.id) { RenderNode(child) { m, w -> m.weight(w) } }
            }
        }
        NodeType.Box -> Box(
            modifier,
            contentAlignment = if (node.centered) Alignment.Center else Alignment.TopStart
        ) {
            node.children.forEach { key(it.id) { RenderNode(it) } }
        }
        NodeType.Card, NodeType.ElevatedCard, NodeType.OutlinedCard -> {
            val body: @Composable ColumnScope.() -> Unit = {
                Column(
                    verticalArrangement = gap,
                    horizontalAlignment =
                        if (node.centered) Alignment.CenterHorizontally else Alignment.Start
                ) { ColumnChildren(node, weighted = false) }
            }
            when (node.type) {
                NodeType.ElevatedCard -> ElevatedCard(modifier, content = body)
                NodeType.OutlinedCard -> OutlinedCard(modifier, content = body)
                else -> Card(modifier, content = body)
            }
        }
        NodeType.Text -> NodeText(node, modifier)
        NodeType.Button -> Button(onClick = tap, modifier = modifier, enabled = !node.disabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = tint(node.containerColor), contentColor = tint(node.contentColor))) { NodeText(node) }
        NodeType.Spacer -> Spacer(modifier)
        NodeType.FilledIconButton -> FilledIconButton(onClick = tap, modifier = modifier, enabled = !node.disabled) { NodeText(node) }
        NodeType.FilledTonalIconButton -> FilledTonalIconButton(onClick = tap, modifier = modifier, enabled = !node.disabled) { NodeText(node) }
        NodeType.OutlinedIconButton -> OutlinedIconButton(onClick = tap, modifier = modifier, enabled = !node.disabled) { NodeText(node) }
        NodeType.ElevatedAssistChip -> ElevatedAssistChip(
            onClick = tap, label = { NodeText(node) }, modifier = modifier, enabled = !node.disabled)
        NodeType.ElevatedSuggestionChip -> ElevatedSuggestionChip(
            onClick = tap, label = { NodeText(node) }, modifier = modifier, enabled = !node.disabled)
        NodeType.ElevatedFilterChip -> {
            var on by remember(node.id, node.checked) { mutableStateOf(node.checked) }
            ElevatedFilterChip(on, { if (designer != null) designer.select(node.id) else on = !on },
                label = { NodeText(node) }, modifier = modifier, enabled = !node.disabled)
        }
        NodeType.InputChip -> {
            var on by remember(node.id, node.checked) { mutableStateOf(node.checked) }
            InputChip(on, { if (designer != null) designer.select(node.id) else on = !on },
                label = { NodeText(node) }, modifier = modifier, enabled = !node.disabled)
        }
        NodeType.ListItem -> ListItem(
            headlineContent = { NodeText(node) }, modifier = modifier,
            overlineContent = if (node.navText.isEmpty()) null else { { Text(node.navText) } },
            supportingContent = if (node.placeholder.isEmpty()) null else { { Text(node.placeholder) } },
            trailingContent = if (node.actionText.isEmpty()) null else { { Text(node.actionText) } }
        )
        NodeType.RangeSlider -> {
            val start = node.rangeStart.coerceAtMost(node.progress) / 100f
            var range by remember(node.id, start, node.progress) {
                mutableStateOf(start..node.progress / 100f)
            }
            RangeSlider(range, { if (designer != null) designer.select(node.id) else range = it },
                modifier, enabled = !node.disabled, steps = node.steps)
        }
        NodeType.AlertDialog, NodeType.DropdownMenu, NodeType.Snackbar, NodeType.SegmentedButtons ->
            RenderDialog(node, modifier)
        NodeType.Scaffold, NodeType.LazyVerticalGrid, NodeType.LazyHorizontalGrid, NodeType.HorizontalPager, NodeType.VerticalPager, NodeType.ModalBottomSheet ->
            RenderAdvanced(node, modifier)
        NodeType.LazyColumn, NodeType.LazyRow, NodeType.TopAppBar,
        NodeType.NavigationBar, NodeType.TabRow -> RenderListOrBar(node, modifier)
        NodeType.IconButton -> IconButton(onClick = tap, modifier = modifier, enabled = !node.disabled) { NodeText(node) }
        NodeType.Surface -> Surface(
            modifier,
            color = parseHex(node.containerColor)?.let { Color(it) } ?: MaterialTheme.colorScheme.surface,
            contentColor = parseHex(node.contentColor)?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurface
        ) { Column(verticalArrangement = gap) { ColumnChildren(node, weighted = false) } }
        NodeType.FlowRow -> FlowRow(modifier, horizontalArrangement = horizontal) {
            node.children.forEach { key(it.id) { RenderNode(it) } }
        }
        NodeType.FlowColumn -> FlowColumn(modifier, verticalArrangement = vertical) {
            node.children.forEach { key(it.id) { RenderNode(it) } }
        }
        NodeType.ElevatedButton -> ElevatedButton(
            onClick = tap, modifier = modifier, enabled = !node.disabled
        ) { NodeText(node) }
        NodeType.FilledTonalButton -> FilledTonalButton(
            onClick = tap, modifier = modifier, enabled = !node.disabled
        ) { NodeText(node) }
        NodeType.SmallFloatingActionButton -> SmallFloatingActionButton(
            onClick = tap, modifier = modifier
        ) { NodeText(node) }
        NodeType.LargeFloatingActionButton -> LargeFloatingActionButton(
            onClick = tap, modifier = modifier
        ) { NodeText(node) }
        NodeType.ExtendedFloatingActionButton -> ExtendedFloatingActionButton(
            onClick = tap, modifier = modifier
        ) { NodeText(node) }
        NodeType.SuggestionChip -> SuggestionChip(
            onClick = tap,
            label = { NodeText(node) }, modifier = modifier, enabled = !node.disabled
        )
        NodeType.FilterChip -> {
            var on by remember(node.id, node.checked) { mutableStateOf(node.checked) }
            FilterChip(on, {
                if (designer != null) designer.select(node.id) else on = !on
            }, label = { NodeText(node) }, modifier = modifier)
        }
        NodeType.Badge -> Badge(modifier) { NodeText(node) }
        NodeType.VerticalDivider -> VerticalDivider(
            modifier, node.thickness.dp,
            parseHex(node.containerColor)?.let { Color(it) } ?: DividerDefaults.color
        )
        NodeType.Slider -> {
            var value by remember(node.id, node.progress) { mutableStateOf(node.progress / 100f) }
            Slider(value, {
                if (designer != null) designer.select(node.id) else value = it
            }, modifier, steps = node.steps)
        }
        NodeType.RadioButton -> {
            var on by remember(node.id, node.checked) { mutableStateOf(node.checked) }
            RadioButton(on, {
                if (designer != null) designer.select(node.id) else on = !on
            }, modifier)
        }
        NodeType.LinearProgressIndicator ->
            if (node.indeterminate) LinearProgressIndicator(modifier)
            else LinearProgressIndicator({ node.progress / 100f }, modifier)
        NodeType.CircularProgressIndicator ->
            if (node.indeterminate) CircularProgressIndicator(modifier)
            else CircularProgressIndicator({ node.progress / 100f }, modifier)
        NodeType.FloatingActionButton -> FloatingActionButton(
            onClick = tap, modifier = modifier
        ) { NodeText(node) }
        NodeType.OutlinedButton -> OutlinedButton(
            onClick = tap, modifier = modifier, enabled = !node.disabled
        ) { NodeText(node) }
        NodeType.TextButton -> TextButton(
            onClick = tap, modifier = modifier, enabled = !node.disabled
        ) { NodeText(node) }
        NodeType.AssistChip -> AssistChip(
            onClick = tap,
            label = { NodeText(node) }, modifier = modifier, enabled = !node.disabled
        )
        NodeType.Divider -> HorizontalDivider(
            modifier, node.thickness.dp,
            parseHex(node.containerColor)?.let { Color(it) } ?: DividerDefaults.color
        )
        NodeType.TextField, NodeType.FilledTextField ->
            Box(modifier, propagateMinConstraints = true) {
                var value by remember(node.id) { mutableStateOf("") }
                if (node.type == NodeType.FilledTextField) {
                    TextField(value, { value = it }, label = { Text(node.text) },
                        placeholder = { Text(node.placeholder) }, singleLine = node.singleLine,
                        visualTransformation = if (node.password) PasswordVisualTransformation()
                        else VisualTransformation.None)
                } else {
                    OutlinedTextField(value, { value = it }, label = { Text(node.text) },
                        placeholder = { Text(node.placeholder) }, singleLine = node.singleLine,
                        visualTransformation = if (node.password) PasswordVisualTransformation()
                        else VisualTransformation.None)
                }
                if (designer != null) {
                    Box(Modifier.matchParentSize().clickable { designer.select(node.id) })
                }
            }
        NodeType.Switch, NodeType.Checkbox -> {
            var on by remember(node.id, node.checked) { mutableStateOf(node.checked) }
            val change: (Boolean) -> Unit = {
                if (designer != null) designer.select(node.id) else on = it
            }
            if (node.type == NodeType.Switch) Switch(on, change, modifier)
            else Checkbox(on, change, modifier)
        }
        NodeType.Image -> Box(modifier, contentAlignment = Alignment.Center) { Text("Image") }
    }
}
