package com.example.composebuilder.model

import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class NodeType(val isContainer: Boolean) {
    Column(true),
    Row(true),
    Box(true),
    Card(true),
    Text(false),
    Button(false),
    Spacer(false),
    Image(false),
    TextField(false),
    Switch(false),
    Checkbox(false),
    Divider(false)
}

/** Applied strictly in list order by both the renderer and the code generator. */
@Serializable
sealed interface ModifierOp {
    @Serializable @SerialName("padding")
    data class Padding(val dp: Int = 8) : ModifierOp

    @Serializable @SerialName("background")
    data class Background(val hex: String = "#E8DEF8") : ModifierOp

    @Serializable @SerialName("fillMaxWidth")
    data object FillMaxWidth : ModifierOp

    @Serializable @SerialName("fillMaxSize")
    data object FillMaxSize : ModifierOp

    @Serializable @SerialName("width")
    data class Width(val dp: Int = 120) : ModifierOp

    @Serializable @SerialName("height")
    data class Height(val dp: Int = 48) : ModifierOp

    @Serializable @SerialName("corner")
    data class CornerRadius(val dp: Int = 12) : ModifierOp

    @Serializable @SerialName("border")
    data class Border(val dp: Int = 1, val hex: String = "#6750A4") : ModifierOp

    /** Valid only when the parent is a Row or Column. */
    @Serializable @SerialName("weight")
    data class Weight(val value: Float = 1f) : ModifierOp
}

@Serializable
data class UiNode(
    val type: NodeType,
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val fontSize: Int = 16,
    val textColor: String? = null,
    val spacing: Int = 0,
    val modifiers: List<ModifierOp> = emptyList(),
    val children: List<UiNode> = emptyList()
)

fun newNode(type: NodeType): UiNode = when (type) {
    NodeType.Text -> UiNode(type, text = "Text")
    NodeType.Button -> UiNode(type, text = "Button")
    NodeType.Spacer -> UiNode(type, modifiers = listOf(ModifierOp.Height(16)))
    NodeType.Image -> UiNode(
        type,
        modifiers = listOf(ModifierOp.Width(120), ModifierOp.Height(80))
    )
    NodeType.Column, NodeType.Card -> UiNode(type, spacing = 8)
    NodeType.Row -> UiNode(type, spacing = 8)
    NodeType.Box -> UiNode(type)
    NodeType.TextField -> UiNode(type, text = "Label")
    NodeType.Switch, NodeType.Checkbox, NodeType.Divider -> UiNode(type)
}
