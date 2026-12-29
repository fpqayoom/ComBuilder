package com.example.composebuilder.codegen

import com.example.composebuilder.model.ModifierOp
import com.example.composebuilder.model.NodeType
import com.example.composebuilder.model.UiNode
import com.example.composebuilder.model.parseHex
import java.util.Locale

object CodeGenerator {
    fun generate(root: UiNode): String = Writer().file(root)

    private class Writer {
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

        fun file(root: UiNode): String {
            use(
                "runtime.Composable", "material3.MaterialTheme",
                "ui.tooling.preview.Preview"
            )
            node(root, 1)
            val body = out.toString()
            return buildString {
                append("package com.example.generated\n\n")
                imports.forEach { append("import $it\n") }
                append("\n@Composable\nfun GeneratedScreen() {\n")
                append(body)
                append("}\n\n@Preview(showBackground = true)\n@Composable\n")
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
                parseHex(node.textColor)?.let { "color = ${color(it)}" }
            )
        }

        fun spacing(node: UiNode, parameter: String): String? {
            if (node.spacing == 0) return null
            use("foundation.layout.Arrangement")
            return "$parameter = Arrangement.spacedBy(${dp(node.spacing)})"
        }

        fun node(node: UiNode, level: Int) {
            val modifier = modifierArg(node)
            val children = { depth: Int -> node.children.forEach { node(it, depth) } }
            when (node.type) {
                NodeType.Column -> {
                    use("foundation.layout.Column")
                    val args = listOfNotNull(modifier, spacing(node, "verticalArrangement"))
                    call("Column", args, level) { children(level + 1) }
                }
                NodeType.Row -> {
                    use("foundation.layout.Row")
                    val args = listOfNotNull(modifier, spacing(node, "horizontalArrangement"))
                    call("Row", args, level) { children(level + 1) }
                }
                NodeType.Box -> {
                    use("foundation.layout.Box")
                    call("Box", listOfNotNull(modifier), level) { children(level + 1) }
                }
                NodeType.Card -> {
                    use("material3.Card", "foundation.layout.Column")
                    call("Card", listOfNotNull(modifier), level) {
                        val args = listOfNotNull(spacing(node, "verticalArrangement"))
                        call("Column", args, level + 1) { children(level + 2) }
                    }
                }
                NodeType.Text -> {
                    val args = textArgs(node) + listOfNotNull(modifier)
                    call("Text", args, level)
                }
                NodeType.Button -> {
                    use("material3.Button")
                    val args = listOfNotNull("onClick = {}", modifier)
                    call("Button", args, level) { call("Text", textArgs(node), level + 1) }
                }
                NodeType.Spacer -> {
                    use("foundation.layout.Spacer")
                    if (modifier == null) use("ui.Modifier")
                    call("Spacer", listOf(modifier ?: "modifier = Modifier"), level)
                }
                NodeType.Divider -> {
                    use("material3.HorizontalDivider")
                    call("HorizontalDivider", listOfNotNull(modifier), level)
                }
                NodeType.TextField -> {
                    use("material3.OutlinedTextField", "material3.Text")
                    val v = state(level, "value", "\"\"")
                    val args = listOfNotNull(
                        "value = $v", "onValueChange = { $v = it }",
                        "label = { Text(\"${escape(node.text)}\") }", modifier
                    )
                    call("OutlinedTextField", args, level)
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
