@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.composebuilder.renderer.extraModifiers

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
            if (node.type in listOf(NodeType.Text, NodeType.Button, NodeType.OutlinedButton,
                    NodeType.TextButton, NodeType.FloatingActionButton, NodeType.AssistChip,
                    NodeType.SuggestionChip, NodeType.FilterChip, NodeType.Badge, NodeType.IconButton,
                    NodeType.FilledIconButton, NodeType.FilledTonalIconButton, NodeType.OutlinedIconButton, NodeType.ElevatedAssistChip, NodeType.ElevatedSuggestionChip, NodeType.ElevatedFilterChip, NodeType.InputChip, NodeType.ListItem,
                    NodeType.ElevatedButton,
                    NodeType.FilledTonalButton,
                    NodeType.SmallFloatingActionButton,
                    NodeType.LargeFloatingActionButton,
                    NodeType.ExtendedFloatingActionButton)) {
                if (node.type !in listOf(NodeType.Text, NodeType.Badge, NodeType.FilterChip)) {
                    val targets = listOf("") + vm.pages.map { it.name }
                    FilledTonalButton(onClick = {
                        edit { it.copy(target = targets[(targets.indexOf(it.target) + 1) % targets.size]) }
                    }) { Text("On tap: ${node.target.ifEmpty { "nothing" }}") }
                }
                Toggle("Bold", node.bold) { v -> edit { it.copy(bold = v) } }
                Cycle("Align", listOf("Default", "Start", "Center", "End"), node.align) { v ->
                    edit { it.copy(align = v) }
                }
                Cycle("Font", listOf("Default", "Serif", "Monospace", "Cursive"), node.family) { v ->
                    edit { it.copy(family = v) }
                }
                val weights = listOf(0, 100, 300, 400, 500, 600, 700, 900)
                Cycle("Weight", listOf("Default") + weights.drop(1).map { "$it" },
                    weights.indexOf(node.weight).coerceAtLeast(0)) { v ->
                    edit { it.copy(weight = weights[v]) }
                }
                Field("Letter spacing sp", "${node.letterSpacing}", node.id, isInt) { v ->
                    edit { it.copy(letterSpacing = v.toInt()) }
                }
                Field("Line height sp (0 = default)", "${node.lineHeight}", node.id, isInt) { v ->
                    edit { it.copy(lineHeight = v.toInt()) }
                }
                Toggle("Italic", node.italic) { v -> edit { it.copy(italic = v) } }
                Toggle("Underline", node.underline) { v -> edit { it.copy(underline = v) } }
                Field("Max lines (0 = no limit)", "${node.maxLines}", node.id, isInt) { v ->
                    edit { it.copy(maxLines = v.toInt()) }
                }
                Swatches { hex -> revision++; edit { it.copy(textColor = hex) } }
                Field("Text", node.text, node.id) { v -> edit { it.copy(text = v) } }
                Field("Font size (8-96)", "${node.fontSize}", node.id, isInt) { v ->
                    edit { it.copy(fontSize = v.toInt()) }
                }
                Field("Text color (#RRGGBB)", node.textColor.orEmpty(), "${node.id}-$revision", isColor) { v ->
                    edit { it.copy(textColor = v.ifEmpty { null }) }
                }
            }
            if (node.type == NodeType.Column || node.type == NodeType.Row) {
                val names = listOf("Spaced", "Space between", "Space around", "Space evenly")
                TextButton(onClick = { edit { it.copy(arrange = (it.arrange + 1) % 4) } }) {
                    Text("Arrangement: ${names[node.arrange]}")
                }
            }
            if (node.type.isContainer && node.type !in listOf(NodeType.Scaffold, NodeType.LazyVerticalGrid, NodeType.LazyHorizontalGrid, NodeType.HorizontalPager, NodeType.VerticalPager, NodeType.ModalBottomSheet)) {
                Toggle("Center children", node.centered) { v -> edit { it.copy(centered = v) } }
            }
            if (node.type in listOf(NodeType.Slider, NodeType.LinearProgressIndicator,
                    NodeType.CircularProgressIndicator)) {
                Field("Value (0-100)", "${node.progress}", node.id, isInt) { v ->
                    edit { it.copy(progress = v.toInt()) }
                }
            }
            if (node.type == NodeType.TextField || node.type == NodeType.FilledTextField) {
                Field("Label", node.text, node.id) { v -> edit { it.copy(text = v) } }
            }
            if (node.type in listOf(NodeType.Column, NodeType.Row, NodeType.Card,
                    NodeType.ElevatedCard, NodeType.OutlinedCard, NodeType.Surface,
                    NodeType.FlowRow, NodeType.FlowColumn)) {
                Field("Child spacing (dp)", "${node.spacing}", node.id, isInt) { v ->
                    edit { it.copy(spacing = v.toInt()) }
                }
            }

            if (node.type.name.endsWith("Button") && !node.type.name.endsWith("FloatingActionButton")
                && node.type != NodeType.RadioButton || node.type.name.endsWith("Chip")) {
                Toggle("Enabled", !node.disabled) { v -> edit { it.copy(disabled = !v) } }
            }
            if (node.type == NodeType.Button || node.type == NodeType.Surface) {
                Text("Container color ${node.containerColor ?: "default"}")
                Swatches { hex -> edit { it.copy(containerColor = hex) } }
                Text("Content color ${node.contentColor ?: "default"}")
                Swatches { hex -> edit { it.copy(contentColor = hex) } }
                TextButton(onClick = { edit { it.copy(containerColor = null, contentColor = null) } }) {
                    Text("Reset colors")
                }
            }
            if (node.type == NodeType.TextField || node.type == NodeType.FilledTextField) {
                Field("Placeholder", node.placeholder, node.id) { v -> edit { it.copy(placeholder = v) } }
                Toggle("Single line", node.singleLine) { v -> edit { it.copy(singleLine = v) } }
                Toggle("Password", node.password) { v -> edit { it.copy(password = v) } }
            }

            if (node.type == NodeType.LazyColumn || node.type == NodeType.LazyRow) {
                Field("Child spacing (dp)", "${node.spacing}", "${node.id}-s", isInt) { v ->
                    edit { it.copy(spacing = v.toInt()) }
                }
                Field("Content padding (dp)", "${node.contentPadding}", node.id, isInt) { v ->
                    edit { it.copy(contentPadding = v.toInt()) }
                }
                Field("Max ${if (node.type == NodeType.LazyColumn) "height" else "width"} (dp)",
                    "${node.maxSize}", node.id, isInt) { v -> edit { it.copy(maxSize = v.toInt()) } }
                Toggle("Reverse order", node.reverse) { v -> edit { it.copy(reverse = v) } }
            }
            if (node.type == NodeType.TopAppBar) {
                Field("Title", node.text, node.id) { v -> edit { it.copy(text = v) } }
                Field("Navigation button text", node.navText, node.id) { v -> edit { it.copy(navText = v) } }
                Field("Action button text", node.actionText, node.id) { v -> edit { it.copy(actionText = v) } }
                Toggle("Center title", node.centered) { v -> edit { it.copy(centered = v) } }
                val targets = listOf("") + vm.pages.map { it.name }
                Cycle("Action opens", listOf("nothing") + targets.drop(1),
                    targets.indexOf(node.target).coerceAtLeast(0)) { v -> edit { it.copy(target = targets[v]) } }
            }
            if (node.type == NodeType.NavigationBar || node.type == NodeType.TabRow) {
                Field("Items, separated by commas", node.items, node.id) { v -> edit { it.copy(items = v) } }
                Field("Selected item (0 = first)", "${node.selected}", node.id, isInt) { v ->
                    edit { it.copy(selected = v.toInt()) }
                }
                Toggle("Open screen with same name", node.linkItems) { v -> edit { it.copy(linkItems = v) } }
                Toggle("Enabled", !node.disabled) { v -> edit { it.copy(disabled = !v) } }
            }
            if (node.type in listOf(NodeType.TopAppBar, NodeType.NavigationBar, NodeType.TabRow)) {
                Text("Container color ${node.containerColor ?: "default"}")
                Swatches { hex -> edit { it.copy(containerColor = hex) } }
                if (node.type != NodeType.NavigationBar) {
                    Text("Content color ${node.contentColor ?: "default"}")
                    Swatches { hex -> edit { it.copy(contentColor = hex) } }
                }
                TextButton(onClick = { edit { it.copy(containerColor = null, contentColor = null) } }) {
                    Text("Reset colors")
                }
            }

            if (node.type in listOf(NodeType.Scaffold, NodeType.LazyVerticalGrid, NodeType.LazyHorizontalGrid, NodeType.HorizontalPager, NodeType.VerticalPager, NodeType.ModalBottomSheet)) {
                @Composable
                fun number(label: String, value: Int, change: (UiNode, Int) -> UiNode) {
                    Field(label, "$value", "${node.id}-$label", isInt) { v ->
                        edit { change(it, v.toInt()) }
                    }
                }
                val sheet = node.type == NodeType.ModalBottomSheet
                val pager = node.type.name.endsWith("Pager")
                val grid = node.type.name.endsWith("Grid")
                number("Spacing (dp)", node.spacing) { n, v -> n.copy(spacing = v) }
                if (!sheet) {
                    number("Content padding (dp)", node.contentPadding) { n, v -> n.copy(contentPadding = v) }
                    number("Max height (dp)", node.maxSize) { n, v -> n.copy(maxSize = v) }
                }
                if (grid) {
                    number("Columns or rows (1-6)", node.cells) { n, v -> n.copy(cells = v) }
                    Toggle("Reverse order", node.reverse) { v -> edit { it.copy(reverse = v) } }
                }
                if (pager) {
                    number("Start page (0 = first)", node.selected) { n, v -> n.copy(selected = v) }
                    Toggle("Swipe to change page", !node.noSwipe) { v -> edit { it.copy(noSwipe = !v) } }
                }
                if (sheet) {
                    Field("Open button text", node.text, node.id) { v -> edit { it.copy(text = v) } }
                    Toggle("Open fully", node.fullSheet) { v -> edit { it.copy(fullSheet = v) } }
                    Toggle("Drag handle", !node.hideHandle) { v -> edit { it.copy(hideHandle = !v) } }
                }
                if (node.type == NodeType.Scaffold) {
                    Cycle("Floating button", listOf("Start", "Center", "End"), node.fabPosition) { v ->
                        edit { it.copy(fabPosition = v) }
                    }
                }
                if (sheet || node.type == NodeType.Scaffold) {
                    Text("Container color ${node.containerColor ?: "default"}")
                    Swatches { hex -> edit { it.copy(containerColor = hex) } }
                    if (!sheet) {
                        Text("Content color ${node.contentColor ?: "default"}")
                        Swatches { hex -> edit { it.copy(contentColor = hex) } }
                    }
                    TextButton(onClick = { edit { it.copy(containerColor = null, contentColor = null) } }) {
                        Text("Reset colors")
                    }
                }
            }

            if (node.type in listOf(NodeType.Switch, NodeType.Checkbox, NodeType.RadioButton,
                    NodeType.FilterChip, NodeType.ElevatedFilterChip, NodeType.InputChip)) {
                Toggle("Checked at start", node.checked) { v -> edit { it.copy(checked = v) } }
            }
            if (node.type == NodeType.Slider) {
                Field("Steps (0 = smooth)", "${node.steps}", node.id, isInt) { v ->
                    edit { it.copy(steps = v.toInt()) }
                }
            }
            if (node.type.name.endsWith("ProgressIndicator")) {
                Toggle("Indeterminate", node.indeterminate) { v -> edit { it.copy(indeterminate = v) } }
            }
            if (node.type == NodeType.Divider || node.type == NodeType.VerticalDivider) {
                Field("Thickness (dp)", "${node.thickness}", node.id, isInt) { v ->
                    edit { it.copy(thickness = v.toInt()) }
                }
                Text("Line color ${node.containerColor ?: "default"}")
                Swatches { hex -> edit { it.copy(containerColor = hex) } }
            }
            if (node.type in listOf(NodeType.AlertDialog, NodeType.DropdownMenu, NodeType.Snackbar, NodeType.SegmentedButtons)) {
                val dialog = node.type == NodeType.AlertDialog
                val list = node.type == NodeType.DropdownMenu || node.type == NodeType.SegmentedButtons
                if (node.type != NodeType.SegmentedButtons) {
                    Field("Title or label", node.text, node.id) { v -> edit { it.copy(text = v) } }
                }
                if (list) Field("Items, separated by commas", node.items, "${node.id}-i") { v ->
                    edit { it.copy(items = v) }
                }
                if (dialog) {
                    Field("Message", node.placeholder, "${node.id}-m") { v -> edit { it.copy(placeholder = v) } }
                    Field("Dismiss text", node.navText, "${node.id}-d") { v -> edit { it.copy(navText = v) } }
                    val targets = listOf("") + vm.pages.map { it.name }
                    Cycle("Confirm opens", listOf("nothing") + targets.drop(1),
                        targets.indexOf(node.target).coerceAtLeast(0)) { v ->
                        edit { it.copy(target = targets[v]) }
                    }
                }
                if (dialog || node.type == NodeType.Snackbar) {
                    Field("Action text", node.actionText, "${node.id}-a") { v -> edit { it.copy(actionText = v) } }
                }
                if (node.type == NodeType.DropdownMenu) {
                    Toggle("Items open screens with same name", node.linkItems) { v ->
                        edit { it.copy(linkItems = v) }
                    }
                }
                if (node.type == NodeType.SegmentedButtons) {
                    Field("Selected (0 = first)", "${node.selected}", node.id, isInt) { v ->
                        edit { it.copy(selected = v.toInt()) }
                    }
                    Toggle("Enabled", !node.disabled) { v -> edit { it.copy(disabled = !v) } }
                }
            }

            if (node.type == NodeType.ListItem) {
                Field("Overline", node.navText, "${node.id}-o") { v -> edit { it.copy(navText = v) } }
                Field("Supporting text", node.placeholder, "${node.id}-p") { v -> edit { it.copy(placeholder = v) } }
                Field("Trailing text", node.actionText, "${node.id}-t") { v -> edit { it.copy(actionText = v) } }
            }
            if (node.type == NodeType.RangeSlider) {
                Field("Start (0-100)", "${node.rangeStart}", "${node.id}-a", isInt) { v ->
                    edit { it.copy(rangeStart = v.toInt()) }
                }
                Field("End (0-100)", "${node.progress}", "${node.id}-b", isInt) { v ->
                    edit { it.copy(progress = v.toInt()) }
                }
                Field("Steps", "${node.steps}", "${node.id}-c", isInt) { v -> edit { it.copy(steps = v.toInt()) } }
                Toggle("Enabled", !node.disabled) { v -> edit { it.copy(disabled = !v) } }
            }
            if (node.type == NodeType.Text) {
                Field("Minimum lines", "${node.minLines}", "${node.id}-min", isInt) { v ->
                    edit { it.copy(minLines = v.toInt()) }
                }
                Toggle("Wrap words", !node.noWrap) { v -> edit { it.copy(noWrap = !v) } }
            }

            Text("Modifiers (applied top to bottom)", Modifier.padding(top = 16.dp))
            node.modifiers.forEachIndexed { i, op ->
                key(node.id, revision, i) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            title(op), Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        fun swap(j: Int) {
                            revision++
                            setOps(node.modifiers.toMutableList().also {
                                it[i] = node.modifiers[j]
                                it[j] = op
                            })
                        }
                        TextButton(modifier = Modifier.width(40.dp), contentPadding = PaddingValues(0.dp), enabled = i > 0, onClick = { swap(i - 1) }) { Text("↑") }
                        TextButton(modifier = Modifier.width(40.dp), contentPadding = PaddingValues(0.dp), 
                            enabled = i < node.modifiers.lastIndex,
                            onClick = { swap(i + 1) }
                        ) { Text("↓") }
                        TextButton(modifier = Modifier.width(40.dp), contentPadding = PaddingValues(0.dp), onClick = {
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
                        is ModifierOp.Scale -> Field("Scale %", "${op.percent}", id, isInt) {
                            setOp(i, ModifierOp.Scale(it.toInt()))
                        }
                        is ModifierOp.WidthFraction -> Field("Width %", "${op.percent}", id, isInt) {
                            setOp(i, ModifierOp.WidthFraction(it.toInt()))
                        }
                        is ModifierOp.MinHeight -> Field("Min height dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.MinHeight(it.toInt()))
                        }
                        is ModifierOp.PaddingHorizontal -> Field("dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.PaddingHorizontal(it.toInt()))
                        }
                        is ModifierOp.PaddingVertical -> Field("dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.PaddingVertical(it.toInt()))
                        }
                        is ModifierOp.MinWidth -> Field("Min width dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.MinWidth(it.toInt()))
                        }
                        is ModifierOp.MaxWidth -> Field("Max width dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.MaxWidth(it.toInt()))
                        }
                        is ModifierOp.Gradient -> {
                            Field("Start hex", op.start, id, { parseHex(it) != null }) {
                                setOp(i, op.copy(start = it))
                            }
                            Field("End hex", op.end, "$id-end", { parseHex(it) != null }) {
                                setOp(i, op.copy(end = it))
                            }
                        }
                        is ModifierOp.Extra -> {
                            val spec = extraModifiers[op.name]
                            if (spec?.default != null) Field("Value", "${op.value}", id,
                                { it.toFloatOrNull() != null }) { setOp(i, op.copy(value = it.toFloat())) }
                            if (spec?.colored == true) {
                                Swatches { hex -> setOp(i, op.copy(hex = hex)) }
                            }
                        }
                        is ModifierOp.Alpha -> Field("Opacity %", "${op.percent}", id, isInt) {
                            setOp(i, ModifierOp.Alpha(it.toInt()))
                        }
                        is ModifierOp.Rotate -> Field("Degrees", "${op.degrees}", id, isInt) {
                            setOp(i, ModifierOp.Rotate(it.toInt()))
                        }
                        is ModifierOp.Shadow -> Field("Elevation dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.Shadow(it.toInt()))
                        }
                        is ModifierOp.Size -> Field("Size dp", "${op.dp}", id, isInt) {
                            setOp(i, ModifierOp.Size(it.toInt()))
                        }
                        is ModifierOp.Offset -> {
                            Field("X dp", "${op.x}", id, isInt) { setOp(i, op.copy(x = it.toInt())) }
                            Field("Y dp", "${op.y}", "$id-y", isInt) { setOp(i, op.copy(y = it.toInt())) }
                        }
                        is ModifierOp.AspectRatio -> Field(
                            "Width / height", "${op.ratio}", id,
                            { (it.toFloatOrNull() ?: 0f) > 0f }
                        ) { setOp(i, ModifierOp.AspectRatio(it.toFloat())) }
                        is ModifierOp.Background ->
                            {
                                Swatches { hex -> revision++; setOp(i, ModifierOp.Background(hex)) }
                                Field("Hex", op.hex, id, { parseHex(it) != null }) {
                                    setOp(i, ModifierOp.Background(it))
                                }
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
                        ModifierOp.FillMaxWidth, ModifierOp.FillMaxSize,
                        ModifierOp.FillMaxHeight, ModifierOp.WrapContent,
                        ModifierOp.Circle -> Unit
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
                add(ModifierOp.Alpha())
                add(ModifierOp.Rotate())
                add(ModifierOp.Shadow())
                add(ModifierOp.Size())
                add(ModifierOp.Offset())
                add(ModifierOp.AspectRatio())
                add(ModifierOp.FillMaxHeight)
                add(ModifierOp.Scale())
                add(ModifierOp.WidthFraction())
                add(ModifierOp.MinHeight())
                add(ModifierOp.WrapContent)
                add(ModifierOp.PaddingHorizontal())
                add(ModifierOp.PaddingVertical())
                add(ModifierOp.Circle)
                add(ModifierOp.Gradient())
                add(ModifierOp.MinWidth())
                add(ModifierOp.MaxWidth())
                extraModifiers.forEach { (name, spec) -> add(ModifierOp.Extra(name, spec.default ?: 0f)) }
                if (allowsWeight(vm.draftRoot.parentOf(node.id)?.type)) add(ModifierOp.Weight())
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Add modifier", style = MaterialTheme.typography.titleMedium)
            var query by remember { mutableStateOf("") }
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(),
                label = { Text("Search modifiers") }, singleLine = true
            )
            choices.filter { title(it).contains(query, ignoreCase = true) }
                .chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { op ->
                            OutlinedButton(
                                onClick = { setOps(node.modifiers + op) },
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Text(title(op),
                                    style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
        }
}

@Composable
fun InspectorSheet(vm: BuilderViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) { InspectorContent(vm) }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun Cycle(label: String, names: List<String>, index: Int, onChange: (Int) -> Unit) {
    OutlinedButton(onClick = { onChange((index + 1) % names.size) }) {
        Text("$label: ${names[index]}")
    }
}

private fun title(op: ModifierOp) =
    if (op is ModifierOp.Extra) op.name else op::class.simpleName.orEmpty()
