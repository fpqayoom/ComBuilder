package com.example.composebuilder.codegen

import com.example.composebuilder.model.ModifierOp
import com.example.composebuilder.model.NodeType
import com.example.composebuilder.model.Page
import com.example.composebuilder.model.UiNode
import com.example.composebuilder.model.parseHex
import java.util.Locale

object CodeGenerator {
    fun generate(pages: List<Page>): String = Writer(pages.size > 1).file(pages)

    /** One self-contained file for a single screen. */
    fun screen(page: Page): String = Writer(true).screenFile(page)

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
                    val args = listOfNotNull(click(node), modifier)
                    call(node.type.name, args, level) { call("Text", textArgs(node), level + 1) }
                }
                NodeType.FilterChip -> {
                    use("material3.FilterChip")
                    val v = state(level, "filter", "false")
                    val label = "label = { Text(${textArgs(node).joinToString()}) }"
                    call("FilterChip", listOfNotNull(
                        "selected = $v", "onClick = { $v = !$v }", label, modifier), level)
                }
                NodeType.Badge -> {
                    use("material3.Badge")
                    call("Badge", listOfNotNull(modifier), level) {
                        call("Text", textArgs(node), level + 1)
                    }
                }
                NodeType.AssistChip, NodeType.SuggestionChip -> {
                    use("material3.${node.type.name}")
                    val label = "label = { Text(${textArgs(node).joinToString()}) }"
                    call(node.type.name, listOfNotNull(click(node), label, modifier), level)
                }
                NodeType.Slider -> {
                    use("material3.Slider")
                    val v = state(level, "slider", "${node.progress / 100f}f")
                    call("Slider", listOfNotNull("value = $v", "onValueChange = { $v = it }", modifier), level)
                }
                NodeType.RadioButton -> {
                    use("material3.RadioButton")
                    val v = state(level, "selected", "false")
                    call("RadioButton", listOfNotNull("selected = $v", "onClick = { $v = !$v }", modifier), level)
                }
                NodeType.LinearProgressIndicator, NodeType.CircularProgressIndicator -> {
                    use("material3.${node.type.name}")
                    val value = "progress = { ${node.progress / 100f}f }"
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
                    call(name, listOfNotNull(modifier), level)
                }
                NodeType.TextField, NodeType.FilledTextField -> {
                    val field = if (node.type == NodeType.TextField) "OutlinedTextField" else "TextField"
                    use("material3.$field", "material3.Text")
                    val v = state(level, "value", "\"\"")
                    val args = listOfNotNull(
                        "value = $v", "onValueChange = { $v = it }",
                        "label = { Text(\"${escape(node.text)}\") }", modifier
                    )
                    call(field, args, level)
                }
                NodeType.Switch, NodeType.Checkbox -> {
                    use("material3.${node.type.name}")
                    val v = state(level, "checked", "false")
                    val args = listOfNotNull("checked = $v", "onCheckedChange = { $v = it }", modifier)
                    call(node.type.name, args, level)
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
