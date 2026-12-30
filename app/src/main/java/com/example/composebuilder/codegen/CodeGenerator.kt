package com.example.composebuilder.codegen

import com.example.composebuilder.model.ModifierOp
import com.example.composebuilder.model.NodeType
import com.example.composebuilder.model.Page
import com.example.composebuilder.model.UiNode
import com.example.composebuilder.model.parseHex
import com.example.composebuilder.renderer.extraModifiers
import com.example.composebuilder.model.itemList
import java.util.Locale

object CodeGenerator {
    fun generate(pages: List<Page>): String = optIn(Writer(pages.size > 1).file(pages))

    /** One self-contained file for a single screen. */
    fun screen(page: Page): String = optIn(Writer(true).screenFile(page))

    private fun optIn(code: String) =
        if ("TopAppBar(" !in code && "ModalBottomSheet(" !in code &&
            "SegmentedButton" !in code) code
        else "@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)\n\n$code"

    fun navigation(pages: List<Page>): String = buildString {
        append("package com.example.generated\n\n")
        listOf("Composable", "getValue", "mutableStateOf", "remember", "setValue")
            .forEach { append("import androidx.compose.runtime.$it\n") }
        append("\n@Composable\nfun AppNavigation() {\n")
        append("    var screen by remember { mutableStateOf(\"${pages[0].name}\") }\n")
        append("    val navigate: (String) -> Unit = { screen = it }\n    when (screen) {\n")
        pages.forEach { append("        \"${it.name}\" -> ${it.name}Screen(navigate)\n") }
        append("    }\n}\n")
    }

    private class Writer(private val multi: Boolean) {
        fun click(node: UiNode) =
            if (multi && node.target.isNotEmpty()) "onClick = { navigate(\"${node.target}\") }"
            else "onClick = {}"

        val imports = sortedSetOf<String>()
        val out = StringBuilder()
        var states = 0

        fun state(level: Int, prefix: String, initial: String): String {
            use("runtime.getValue", "runtime.setValue", "runtime.mutableStateOf", "runtime.remember")
            val name = "$prefix${++states}"
            line(level, "var $name by remember { mutableStateOf($initial) }")
            return name
        }

        fun use(vararg names: String) {
            names.forEach { imports.add("androidx.compose.$it") }
        }

        fun line(level: Int, text: String) {
            out.append("    ".repeat(level)).append(text).append('\n')
        }

        fun screenFile(page: Page): String {
            use("runtime.Composable", "material3.MaterialTheme", "ui.tooling.preview.Preview")
            line(0, "@Composable")
            line(0, "fun ${page.name}Screen(navigate: (String) -> Unit = {}) {")
            node(page.root, 1)
            line(0, "}")
            line(0, "")
            line(0, "@Preview(showBackground = true)")
            line(0, "@Composable")
            line(0, "private fun ${page.name}ScreenPreview() {")
            line(1, "MaterialTheme { ${page.name}Screen() }")
            line(0, "}")
            val body = out.toString()
            return "package com.example.generated\n\n" +
                imports.joinToString("") { "import $it\n" } + "\n" + body
        }

        fun file(pages: List<Page>): String {
            use("runtime.Composable", "material3.MaterialTheme", "ui.tooling.preview.Preview")
            if (multi) {
                use("runtime.getValue", "runtime.setValue",
                    "runtime.mutableStateOf", "runtime.remember")
                line(0, "@Composable")
                line(0, "fun GeneratedScreen() {")
                line(1, "var screen by remember { mutableStateOf(\"${pages[0].name}\") }")
                line(1, "val navigate: (String) -> Unit = { screen = it }")
                line(1, "when (screen) {")
                pages.forEach { line(2, "\"${it.name}\" -> ${it.name}Screen(navigate)") }
                line(1, "}")
                line(0, "}")
                pages.forEach {
                    line(0, "")
                    line(0, "@Composable")
                    line(0, "private fun ${it.name}Screen(navigate: (String) -> Unit) {")
                    node(it.root, 1)
                    line(0, "}")
                }
            } else {
                line(0, "@Composable")
                line(0, "fun GeneratedScreen() {")
                node(pages[0].root, 1)
                line(0, "}")
            }
            val body = out.toString()
            return buildString {
                append("package com.example.generated\n\n")
                imports.forEach { append("import $it\n") }
                append("\n").append(body)
                append("\n@Preview(showBackground = true)\n@Composable\n")
                append("private fun GeneratedScreenPreview() {\n")
                append("    MaterialTheme {\n        GeneratedScreen()\n    }\n}\n")
            }
        }

        fun call(name: String, args: List<String>, level: Int, body: (() -> Unit)? = null) {
            if (args.isEmpty()) {
                line(level, if (body == null) "$name()" else "$name {")
            } else {
                line(level, "$name(")
                args.forEachIndexed { i, arg ->
                    val comma = if (i < args.lastIndex) "," else ""
                    line(level + 1, arg.replace("\n", "\n" + "    ".repeat(level + 1)) + comma)
                }
                line(level, if (body == null) ")" else ") {")
            }
            if (body != null) {
                body()
                line(level, "}")
            }
        }

        fun color(argb: Long): String {
            use("ui.graphics.Color")
            return "Color(0x%08X)".format(Locale.ROOT, argb)
        }

        fun dp(value: Int): String {
            use("ui.unit.dp")
            return "$value.dp"
        }

        fun chain(node: UiNode): List<String> {
            val parts = node.modifiers.mapNotNull { op ->
                when (op) {
                    is ModifierOp.Padding -> {
                        use("foundation.layout.padding"); ".padding(${dp(op.dp)})"
                    }
                    is ModifierOp.Background -> parseHex(op.hex)?.let {
                        use("foundation.background"); ".background(${color(it)})"
                    }
                    ModifierOp.FillMaxWidth -> {
                        use("foundation.layout.fillMaxWidth"); ".fillMaxWidth()"
                    }
                    ModifierOp.FillMaxSize -> {
                        use("foundation.layout.fillMaxSize"); ".fillMaxSize()"
                    }
                    is ModifierOp.Width -> {
                        use("foundation.layout.width"); ".width(${dp(op.dp)})"
                    }
                    is ModifierOp.Height -> {
                        use("foundation.layout.height"); ".height(${dp(op.dp)})"
                    }
                    is ModifierOp.CornerRadius -> {
                        use("ui.draw.clip", "foundation.shape.RoundedCornerShape")
                        ".clip(RoundedCornerShape(${dp(op.dp)}))"
                    }
                    is ModifierOp.Border -> parseHex(op.hex)?.let {
                        use("foundation.border"); ".border(${dp(op.dp)}, ${color(it)})"
                    }
                    is ModifierOp.Alpha -> {
                        use("ui.draw.alpha"); ".alpha(${op.percent / 100f}f)"
                    }
                    is ModifierOp.Rotate -> {
                        use("ui.draw.rotate"); ".rotate(${op.degrees}f)"
                    }
                    is ModifierOp.Shadow -> {
                        use("ui.draw.shadow"); ".shadow(${dp(op.dp)})"
                    }
                    is ModifierOp.Size -> {
                        use("foundation.layout.size"); ".size(${dp(op.dp)})"
                    }
                    is ModifierOp.Offset -> {
                        use("foundation.layout.offset"); ".offset(${dp(op.x)}, ${dp(op.y)})"
                    }
                    is ModifierOp.AspectRatio -> {
                        use("foundation.layout.aspectRatio"); ".aspectRatio(${op.ratio}f)"
                    }
                    ModifierOp.FillMaxHeight -> {
                        use("foundation.layout.fillMaxHeight"); ".fillMaxHeight()"
                    }
                    is ModifierOp.Scale -> {
                        use("ui.draw.scale"); ".scale(${op.percent / 100f}f)"
                    }
                    is ModifierOp.WidthFraction -> {
                        use("foundation.layout.fillMaxWidth"); ".fillMaxWidth(${op.percent / 100f}f)"
                    }
                    is ModifierOp.MinHeight -> {
                        use("foundation.layout.heightIn"); ".heightIn(min = ${dp(op.dp)})"
                    }
                    ModifierOp.WrapContent -> {
                        use("foundation.layout.wrapContentSize"); ".wrapContentSize()"
                    }
                    is ModifierOp.PaddingHorizontal -> {
                        use("foundation.layout.padding"); ".padding(horizontal = ${dp(op.dp)})"
                    }
                    is ModifierOp.PaddingVertical -> {
                        use("foundation.layout.padding"); ".padding(vertical = ${dp(op.dp)})"
                    }
                    ModifierOp.Circle -> {
                        use("ui.draw.clip", "foundation.shape.CircleShape"); ".clip(CircleShape)"
                    }
                    is ModifierOp.Gradient -> {
                        val a = parseHex(op.start)
                        val b = parseHex(op.end)
                        if (a == null || b == null) null else {
                            use("foundation.background", "ui.graphics.Brush")
                            ".background(Brush.horizontalGradient(listOf(${color(a)}, ${color(b)})))"
                        }
                    }
                    is ModifierOp.MinWidth -> {
                        use("foundation.layout.widthIn"); ".widthIn(min = ${dp(op.dp)})"
                    }
                    is ModifierOp.MaxWidth -> {
                        use("foundation.layout.widthIn"); ".widthIn(max = ${dp(op.dp)})"
                    }
                    is ModifierOp.Extra -> extraModifiers[op.name]?.let { spec ->
                        use(*spec.imports.toTypedArray())
                        val paint = if (spec.colored) color(parseHex(op.hex) ?: 0xFF888888) else ""
                        spec.code(op.value, paint)
                    }
                    is ModifierOp.Weight -> ".weight(${op.value}f)"
                }
            }.toMutableList()
            val hasBackground = node.modifiers.any {
                it is ModifierOp.Background && parseHex(it.hex) != null
            }
            if (node.type == NodeType.Image && !hasBackground) {
                use("foundation.background")
                parts.add(".background(${color(0xFFCCCCCC)})")
            }
            return parts
        }

        fun modifierArg(node: UiNode): String? {
            val parts = chain(node)
            if (parts.isEmpty()) return null
            use("ui.Modifier")
            return "modifier = Modifier" + parts.joinToString("") { "\n    $it" }
        }

        fun textArgs(node: UiNode): List<String> {
            use("material3.Text", "ui.unit.sp")
            return listOfNotNull(
                "text = \"${escape(node.text)}\"",
                "fontSize = ${node.fontSize}.sp",
                parseHex(node.textColor)?.let { "color = ${color(it)}" },
                if (node.bold && node.weight == 0) {
                    use("ui.text.font.FontWeight"); "fontWeight = FontWeight.Bold"
                } else null,
                if (node.weight > 0) {
                    use("ui.text.font.FontWeight"); "fontWeight = FontWeight(${node.weight})"
                } else null,
                if (node.align > 0) {
                    use("ui.text.style.TextAlign")
                    "textAlign = TextAlign.${listOf("Start", "Center", "End")[node.align - 1]}"
                } else null,
                if (node.family > 0) {
                    use("ui.text.font.FontFamily")
                    "fontFamily = FontFamily.${listOf("Serif", "Monospace", "Cursive")[node.family - 1]}"
                } else null,
                if (node.letterSpacing > 0) "letterSpacing = ${node.letterSpacing}.sp" else null,
                if (node.lineHeight > 0) "lineHeight = ${node.lineHeight}.sp" else null,
                if (node.minLines > 1) "minLines = ${node.minLines}" else null,
                if (node.noWrap) "softWrap = false" else null,
                if (node.italic) {
                    use("ui.text.font.FontStyle"); "fontStyle = FontStyle.Italic"
                } else null,
                if (node.underline) {
                    use("ui.text.style.TextDecoration"); "textDecoration = TextDecoration.Underline"
                } else null,
                if (node.maxLines > 0) "maxLines = ${node.maxLines}" else null,
                if (node.maxLines > 0) {
                    use("ui.text.style.TextOverflow"); "overflow = TextOverflow.Ellipsis"
                } else null
            )
        }

        fun spacing(node: UiNode, parameter: String): String? {
            if (node.arrange > 0 && (node.type == NodeType.Column || node.type == NodeType.Row)) {
                use("foundation.layout.Arrangement")
                val name = listOf("SpaceBetween", "SpaceAround", "SpaceEvenly")[node.arrange - 1]
                return "$parameter = Arrangement.$name"
            }
            if (node.spacing == 0) return null
            use("foundation.layout.Arrangement")
            return "$parameter = Arrangement.spacedBy(${dp(node.spacing)})"
        }

        fun align(node: UiNode, argument: String): String? {
            if (!node.centered) return null
            use("ui.Alignment")
            return argument
        }

        /** Modifier argument with a size limit appended, so scrolling content stays bounded. */
        fun bounded(node: UiNode, vararg limits: Pair<String, Int>): String {
            use("ui.Modifier")
            val extra = limits.map { (name, value) ->
                use("foundation.layout.$name"); ".$name(max = ${dp(value)})"
            }
            return "modifier = Modifier" + (chain(node) + extra).joinToString("") { "\n    $it" }
        }

        fun argument(level: Int, text: String) {
            line(level, text.replace("\n", "\n" + "    ".repeat(level)) + ",")
        }

        fun paddingArg(node: UiNode): String? {
            if (node.contentPadding == 0) return null
            use("foundation.layout.PaddingValues")
            return "contentPadding = PaddingValues(${dp(node.contentPadding)})"
        }

        fun advanced(node: UiNode, level: Int) {
            val colors = listOfNotNull(
                parseHex(node.containerColor)?.let { "containerColor = ${color(it)}" },
                parseHex(node.contentColor)?.let { "contentColor = ${color(it)}" })
            when (node.type) {
                NodeType.Scaffold -> {
                    use("material3.Scaffold", "foundation.layout.Column", "foundation.layout.padding",
                        "foundation.layout.fillMaxSize")
                    val top = node.children.filter { it.type == NodeType.TopAppBar }
                    val bottom = node.children.filter { it.type == NodeType.NavigationBar }
                    val fab = node.children.filter { it.type.name.endsWith("FloatingActionButton") }
                    val body = node.children - (top + bottom + fab).toSet()
                    line(level, "Scaffold(")
                    argument(level + 1, bounded(node, "heightIn" to node.maxSize, "widthIn" to 800))
                    colors.forEach { argument(level + 1, it) }
                    if (node.fabPosition != 2) {
                        use("material3.FabPosition")
                        argument(level + 1, "floatingActionButtonPosition = FabPosition." +
                            if (node.fabPosition == 0) "Start" else "Center")
                    }
                    listOf("topBar" to top, "bottomBar" to bottom, "floatingActionButton" to fab)
                        .filter { it.second.isNotEmpty() }.forEach { (slot, list) ->
                            line(level + 1, "$slot = {")
                            list.forEach { node(it, level + 2) }
                            line(level + 1, "},")
                        }
                    line(level, ") { innerPadding ->")
                    val inner = if (node.contentPadding > 0) ".padding(${dp(node.contentPadding)})" else ""
                    val args = listOfNotNull(
                        "modifier = Modifier.padding(innerPadding).fillMaxSize()$inner",
                        spacing(node, "verticalArrangement"))
                    call("Column", args, level + 1) { body.forEach { node(it, level + 2) } }
                    line(level, "}")
                }
                NodeType.LazyVerticalGrid, NodeType.LazyHorizontalGrid -> {
                    val vertical = node.type == NodeType.LazyVerticalGrid
                    use("foundation.lazy.grid.${node.type.name}", "foundation.lazy.grid.GridCells")
                    val size = bounded(node, "heightIn" to node.maxSize, "widthIn" to 800)
                    val args = listOfNotNull(
                        "${if (vertical) "columns" else "rows"} = GridCells.Fixed(${node.cells})",
                        size, paddingArg(node),
                        if (node.reverse) "reverseLayout = true" else null,
                        spacing(node, "verticalArrangement"), spacing(node, "horizontalArrangement"))
                    call(node.type.name, args, level) {
                        node.children.forEach {
                            line(level + 1, "item {")
                            node(it, level + 2)
                            line(level + 1, "}")
                        }
                    }
                }
                NodeType.HorizontalPager, NodeType.VerticalPager -> {
                    use("foundation.pager.${node.type.name}", "foundation.pager.rememberPagerState")
                    val name = "pager${++states}"
                    val start = node.selected.coerceIn(0, (node.children.size - 1).coerceAtLeast(0))
                    line(level, "val $name = rememberPagerState(initialPage = $start) { ${node.children.size} }")
                    val args = listOfNotNull(
                        "state = $name",
                        bounded(node, "heightIn" to node.maxSize, "widthIn" to 800),
                        paddingArg(node),
                        if (node.spacing > 0) "pageSpacing = ${dp(node.spacing)}" else null,
                        if (node.noSwipe) "userScrollEnabled = false" else null)
                    line(level, "${node.type.name}(")
                    args.forEach { argument(level + 1, it) }
                    line(level, ") { page ->")
                    line(level + 1, "when (page) {")
                    node.children.forEachIndexed { i, item ->
                        line(level + 2, "$i -> {")
                        node(item, level + 3)
                        line(level + 2, "}")
                    }
                    line(level + 1, "}")
                    line(level, "}")
                }
                NodeType.ModalBottomSheet -> {
                    use("material3.ModalBottomSheet", "material3.Button", "material3.Text",
                        "foundation.layout.Column", "foundation.layout.fillMaxWidth",
                        "foundation.layout.padding", "ui.Modifier")
                    val show = state(level, "showSheet", "false")
                    call("Button", listOfNotNull("onClick = { $show = true }", modifierArg(node)), level) {
                        line(level + 1, "Text(\"${escape(node.text)}\")")
                    }
                    line(level, "if ($show) {")
                    val full = if (node.fullSheet) {
                        use("material3.rememberModalBottomSheetState")
                        "sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)"
                    } else null
                    val args = listOfNotNull(
                        "onDismissRequest = { $show = false }", full,
                        parseHex(node.containerColor)?.let { "containerColor = ${color(it)}" },
                        if (node.hideHandle) "dragHandle = null" else null)
                    call("ModalBottomSheet", args, level + 1) {
                        val column = listOfNotNull(
                            "modifier = Modifier.fillMaxWidth().padding(${dp(16)})",
                            spacing(node, "verticalArrangement"))
                        call("Column", column, level + 2) { node.children.forEach { node(it, level + 3) } }
                    }
                    line(level, "}")
                }
                else -> Unit
            }
        }

        fun text(value: String) = "Text(\"${escape(value)}\")"

        fun dialog(node: UiNode, level: Int) {
            use("material3.Text")
            val labels = node.itemList()
            when (node.type) {
                NodeType.AlertDialog -> {
                    use("material3.AlertDialog", "material3.Button", "material3.TextButton")
                    val v = state(level, "showDialog", "false")
                    call("Button", listOfNotNull("onClick = { $v = true }", modifierArg(node)), level) {
                        line(level + 1, text(node.text))
                    }
                    line(level, "if ($v) {")
                    val go = if (multi && node.target.isNotEmpty()) "; navigate(\"${node.target}\")" else ""
                    call("AlertDialog", listOf(
                        "onDismissRequest = { $v = false }",
                        "confirmButton = { TextButton(onClick = { $v = false$go }) { ${text(node.actionText)} } }",
                        "dismissButton = { TextButton(onClick = { $v = false }) { ${text(node.navText)} } }",
                        "title = { ${text(node.text)} }",
                        "text = { ${text(node.placeholder)} }"), level + 1)
                    line(level, "}")
                }
                NodeType.DropdownMenu -> {
                    use("material3.DropdownMenu", "material3.DropdownMenuItem",
                        "material3.OutlinedButton", "foundation.layout.Box")
                    val v = state(level, "menuOpen", "false")
                    call("Box", listOfNotNull(modifierArg(node)), level) {
                        call("OutlinedButton", listOf("onClick = { $v = true }"), level + 1) {
                            line(level + 2, text(node.text + " ▾"))
                        }
                        call("DropdownMenu", listOf("expanded = $v", "onDismissRequest = { $v = false }"), level + 1) {
                            labels.forEach { label ->
                                val go = if (multi && node.linkItems) "; navigate(\"${escape(label)}\")" else ""
                                call("DropdownMenuItem", listOf(
                                    "text = { ${text(label)} }", "onClick = { $v = false$go }"), level + 2)
                            }
                        }
                    }
                }
                NodeType.Snackbar -> {
                    use("material3.Snackbar")
                    val action = if (node.actionText.isEmpty()) null else {
                        use("material3.TextButton")
                        "action = { TextButton(onClick = {}) { ${text(node.actionText)} } }"
                    }
                    call("Snackbar", listOfNotNull(modifierArg(node), action), level) {
                        line(level + 1, text(node.text))
                    }
                }
                NodeType.SegmentedButtons -> if (labels.isNotEmpty()) {
                    use("material3.SingleChoiceSegmentedButtonRow", "material3.SegmentedButton",
                        "material3.SegmentedButtonDefaults")
                    val v = state(level, "segment", "${node.selected.coerceIn(0, labels.lastIndex)}")
                    call("SingleChoiceSegmentedButtonRow", listOfNotNull(modifierArg(node)), level) {
                        labels.forEachIndexed { i, label ->
                            call("SegmentedButton", listOfNotNull(
                                "selected = $v == $i", "onClick = { $v = $i }",
                                "shape = SegmentedButtonDefaults.itemShape($i, ${labels.size})",
                                if (node.disabled) "enabled = false" else null), level + 1) {
                                line(level + 2, text(label))
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        fun node(node: UiNode, level: Int) {
            val modifier = modifierArg(node)
            val children = { depth: Int -> node.children.forEach { node(it, depth) } }
            when (node.type) {
                NodeType.Column -> {
                    use("foundation.layout.Column")
                    val args = listOfNotNull(
                        modifier, spacing(node, "verticalArrangement"),
                        align(node, "horizontalAlignment = Alignment.CenterHorizontally"))
                    call("Column", args, level) { children(level + 1) }
                }
                NodeType.Row -> {
                    use("foundation.layout.Row")
                    val args = listOfNotNull(
                        modifier, spacing(node, "horizontalArrangement"),
                        align(node, "verticalAlignment = Alignment.CenterVertically"))
                    call("Row", args, level) { children(level + 1) }
                }
                NodeType.Box -> {
                    use("foundation.layout.Box")
                    call("Box", listOfNotNull(modifier, align(node, "contentAlignment = Alignment.Center")), level) { children(level + 1) }
                }
                NodeType.Card, NodeType.ElevatedCard, NodeType.OutlinedCard -> {
                    use("material3.${node.type.name}", "foundation.layout.Column")
                    call(node.type.name, listOfNotNull(modifier), level) {
                        val args = listOfNotNull(
                            spacing(node, "verticalArrangement"),
                            align(node, "horizontalAlignment = Alignment.CenterHorizontally"))
                        call("Column", args, level + 1) { children(level + 2) }
                    }
                }
                NodeType.Text -> {
                    val args = textArgs(node) + listOfNotNull(modifier)
                    call("Text", args, level)
                }
                NodeType.Button, NodeType.OutlinedButton, NodeType.TextButton,
                NodeType.FloatingActionButton, NodeType.ElevatedButton, NodeType.FilledTonalButton, NodeType.SmallFloatingActionButton, NodeType.LargeFloatingActionButton, NodeType.ExtendedFloatingActionButton -> {
                    use("material3.${node.type.name}")
                    val isButton = !node.type.name.endsWith("FloatingActionButton")
                    val colors = listOfNotNull(
                        parseHex(node.containerColor)?.let { "containerColor = ${color(it)}" },
                        parseHex(node.contentColor)?.let { "contentColor = ${color(it)}" }
                    )
                    val painted = if (node.type == NodeType.Button && colors.isNotEmpty()) {
                        use("material3.ButtonDefaults")
                        "colors = ButtonDefaults.buttonColors(${colors.joinToString()})"
                    } else null
                    val args = listOfNotNull(
                        click(node), if (isButton && node.disabled) "enabled = false" else null,
                        painted, modifier)
                    call(node.type.name, args, level) { call("Text", textArgs(node), level + 1) }
                }
                NodeType.FilterChip, NodeType.ElevatedFilterChip, NodeType.InputChip -> {
                    use("material3.${node.type.name}")
                    val v = state(level, "filter", "${node.checked}")
                    val label = "label = { Text(${textArgs(node).joinToString()}) }"
                    call(node.type.name, listOfNotNull(
                        "selected = $v", "onClick = { $v = !$v }", label, if (node.disabled) "enabled = false" else null, modifier), level)
                }
                NodeType.Badge -> {
                    use("material3.Badge")
                    call("Badge", listOfNotNull(modifier), level) {
                        call("Text", textArgs(node), level + 1)
                    }
                }
                NodeType.AssistChip, NodeType.SuggestionChip, NodeType.ElevatedAssistChip, NodeType.ElevatedSuggestionChip -> {
                    use("material3.${node.type.name}")
                    val label = "label = { Text(${textArgs(node).joinToString()}) }"
                    call(node.type.name, listOfNotNull(click(node), label, if (node.disabled) "enabled = false" else null, modifier), level)
                }
                NodeType.Slider -> {
                    use("material3.Slider")
                    val v = state(level, "slider", "${node.progress / 100f}f")
                    call("Slider", listOfNotNull("value = $v", "onValueChange = { $v = it }",
                        if (node.steps > 0) "steps = ${node.steps}" else null, modifier), level)
                }
                NodeType.RadioButton -> {
                    use("material3.RadioButton")
                    val v = state(level, "selected", "${node.checked}")
                    call("RadioButton", listOfNotNull("selected = $v", "onClick = { $v = !$v }", modifier), level)
                }
                NodeType.LinearProgressIndicator, NodeType.CircularProgressIndicator -> {
                    use("material3.${node.type.name}")
                    val value = if (node.indeterminate) null else "progress = { ${node.progress / 100f}f }"
                    call(node.type.name, listOfNotNull(value, modifier), level)
                }
                NodeType.Spacer -> {
                    use("foundation.layout.Spacer")
                    if (modifier == null) use("ui.Modifier")
                    call("Spacer", listOf(modifier ?: "modifier = Modifier"), level)
                }
                NodeType.Divider, NodeType.VerticalDivider -> {
                    val name = if (node.type == NodeType.Divider) "HorizontalDivider" else "VerticalDivider"
                    use("material3.$name")
                    call(name, listOfNotNull(
                        modifier,
                        if (node.thickness != 1) "thickness = ${dp(node.thickness)}" else null,
                        parseHex(node.containerColor)?.let { "color = ${color(it)}" }), level)
                }
                NodeType.TextField, NodeType.FilledTextField -> {
                    val field = if (node.type == NodeType.TextField) "OutlinedTextField" else "TextField"
                    use("material3.$field", "material3.Text")
                    val v = state(level, "value", "\"\"")
                    val args = listOfNotNull(
                        "value = $v", "onValueChange = { $v = it }",
                        "label = { Text(\"${escape(node.text)}\") }",
                        if (node.placeholder.isNotEmpty())
                            "placeholder = { Text(\"${escape(node.placeholder)}\") }" else null,
                        if (node.singleLine) "singleLine = true" else null,
                        if (node.password) {
                            use("ui.text.input.PasswordVisualTransformation")
                            "visualTransformation = PasswordVisualTransformation()"
                        } else null,
                        modifier
                    )
                    call(field, args, level)
                }
                NodeType.Switch, NodeType.Checkbox -> {
                    use("material3.${node.type.name}")
                    val v = state(level, "checked", "${node.checked}")
                    val args = listOfNotNull("checked = $v", "onCheckedChange = { $v = it }", modifier)
                    call(node.type.name, args, level)
                }
                NodeType.IconButton, NodeType.FilledIconButton, NodeType.FilledTonalIconButton, NodeType.OutlinedIconButton -> {
                    use("material3.${node.type.name}")
                    call(node.type.name, listOfNotNull(click(node), if (node.disabled) "enabled = false" else null, modifier), level) {
                        call("Text", textArgs(node), level + 1)
                    }
                }
                NodeType.Surface -> {
                    use("material3.Surface", "foundation.layout.Column")
                    val args = listOfNotNull(modifier,
                        parseHex(node.containerColor)?.let { "color = ${color(it)}" },
                        parseHex(node.contentColor)?.let { "contentColor = ${color(it)}" })
                    call("Surface", args, level) {
                        call("Column", listOfNotNull(spacing(node, "verticalArrangement")), level + 1) {
                            children(level + 2)
                        }
                    }
                }
                NodeType.FlowRow, NodeType.FlowColumn -> {
                    use("foundation.layout.${node.type.name}")
                    val side = if (node.type == NodeType.FlowRow) "horizontalArrangement"
                    else "verticalArrangement"
                    call(node.type.name, listOfNotNull(modifier, spacing(node, side)), level) {
                        children(level + 1)
                    }
                }
                NodeType.LazyColumn, NodeType.LazyRow -> {
                    val column = node.type == NodeType.LazyColumn
                    use("foundation.lazy.${node.type.name}",
                        "foundation.layout.${if (column) "heightIn" else "widthIn"}", "ui.Modifier")
                    val bound = if (column) "heightIn" else "widthIn"
                    val size = "modifier = Modifier" + (chain(node) + ".$bound(max = ${dp(node.maxSize)})")
                        .joinToString("") { "\n    $it" }
                    if (node.contentPadding > 0) use("foundation.layout.PaddingValues")
                    val args = listOfNotNull(
                        size,
                        if (node.contentPadding > 0)
                            "contentPadding = PaddingValues(${dp(node.contentPadding)})" else null,
                        if (node.reverse) "reverseLayout = true" else null,
                        spacing(node, if (column) "verticalArrangement" else "horizontalArrangement"),
                        align(node, if (column) "horizontalAlignment = Alignment.CenterHorizontally"
                            else "verticalAlignment = Alignment.CenterVertically"))
                    call(node.type.name, args, level) {
                        node.children.forEach {
                            line(level + 1, "item {")
                            node(it, level + 2)
                            line(level + 1, "}")
                        }
                    }
                }
                NodeType.TopAppBar -> {
                    val name = if (node.centered) "CenterAlignedTopAppBar" else "TopAppBar"
                    use("material3.$name", "material3.Text", "material3.TextButton")
                    val container = parseHex(node.containerColor)?.let { "containerColor = ${color(it)}" }
                    val title = parseHex(node.contentColor)?.let { "titleContentColor = ${color(it)}" }
                    val colors = listOfNotNull(container, title)
                    if (colors.isNotEmpty()) use("material3.TopAppBarDefaults")
                    val action = if (multi && node.target.isNotEmpty()) "navigate(\"${node.target}\")" else ""
                    val args = listOfNotNull(
                        "title = { Text(\"${escape(node.text)}\") }",
                        if (node.navText.isNotEmpty())
                            "navigationIcon = { TextButton(onClick = {}) { Text(\"${escape(node.navText)}\") } }"
                        else null,
                        if (node.actionText.isNotEmpty())
                            "actions = { TextButton(onClick = { $action }) { Text(\"${escape(node.actionText)}\") } }"
                        else null,
                        if (colors.isNotEmpty())
                            "colors = TopAppBarDefaults.topAppBarColors(${colors.joinToString()})" else null,
                        modifier)
                    call(name, args, level)
                }
                NodeType.NavigationBar, NodeType.TabRow -> {
                    val bar = node.type == NodeType.NavigationBar
                    val labels = node.itemList()
                    if (labels.isNotEmpty()) {
                        val outer = if (bar) "NavigationBar" else "PrimaryTabRow"
                        val item = if (bar) "NavigationBarItem" else "Tab"
                        use("material3.$outer", "material3.$item", "material3.Text")
                        val index = node.selected.coerceIn(0, labels.lastIndex)
                        val v = state(level, "tab", "$index")
                        val args = listOfNotNull(
                            if (bar) null else "selectedTabIndex = $v",
                            parseHex(node.containerColor)?.let { "containerColor = ${color(it)}" },
                            if (bar) null else parseHex(node.contentColor)?.let { "contentColor = ${color(it)}" },
                            modifier)
                        call(outer, args, level) {
                            labels.forEachIndexed { i, label ->
                                val go = if (multi && node.linkItems) "; navigate(\"${escape(label)}\")" else ""
                                call(item, listOfNotNull(
                                    "selected = $v == $i",
                                    "onClick = { $v = $i$go }",
                                    if (bar) "icon = { Text(\"●\") }" else null,
                                    if (node.disabled) "enabled = false" else null,
                                    "${if (bar) "label" else "text"} = { Text(\"${escape(label)}\") }"
                                ), level + 1)
                            }
                        }
                    }
                }
                NodeType.Scaffold, NodeType.LazyVerticalGrid, NodeType.LazyHorizontalGrid, NodeType.HorizontalPager, NodeType.VerticalPager, NodeType.ModalBottomSheet ->
                    advanced(node, level)
                NodeType.AlertDialog, NodeType.DropdownMenu, NodeType.Snackbar, NodeType.SegmentedButtons ->
                    dialog(node, level)
                NodeType.ListItem -> {
                    use("material3.ListItem", "material3.Text")
                    fun slot(name: String, value: String) =
                        if (value.isEmpty()) null else "$name = { ${text(value)} }"
                    call("ListItem", listOfNotNull(
                        "headlineContent = { Text(${textArgs(node).joinToString()}) }",
                        slot("overlineContent", node.navText),
                        slot("supportingContent", node.placeholder),
                        slot("trailingContent", node.actionText), modifier), level)
                }
                NodeType.RangeSlider -> {
                    use("material3.RangeSlider")
                    val start = node.rangeStart.coerceAtMost(node.progress) / 100f
                    val v = state(level, "range", "${start}f..${node.progress / 100f}f")
                    call("RangeSlider", listOfNotNull("value = $v", "onValueChange = { $v = it }",
                        if (node.steps > 0) "steps = ${node.steps}" else null,
                        if (node.disabled) "enabled = false" else null, modifier), level)
                }
                NodeType.Image -> {
                    use("foundation.layout.Box", "ui.Alignment", "material3.Text")
                    val args = listOfNotNull(modifier, "contentAlignment = Alignment.Center")
                    call("Box", args, level) { line(level + 1, "Text(\"Image\")") }
                }
            }
        }

        fun escape(text: String): String = buildString {
            text.forEach { c ->
                when (c) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '$' -> append("\\$")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(c)
                }
            }
        }
    }
}
