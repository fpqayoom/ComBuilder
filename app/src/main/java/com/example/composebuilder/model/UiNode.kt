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
    Divider(false),
    Slider(false),
    RadioButton(false),
    LinearProgressIndicator(false),
    CircularProgressIndicator(false),
    FloatingActionButton(false),
    OutlinedButton(false),
    TextButton(false),
    AssistChip(false),
    ElevatedButton(false),
    FilledTonalButton(false),
    SmallFloatingActionButton(false),
    LargeFloatingActionButton(false),
    ExtendedFloatingActionButton(false),
    SuggestionChip(false),
    FilterChip(false),
    Badge(false),
    VerticalDivider(false),
    FilledTextField(false),
    ElevatedCard(true),
    OutlinedCard(true),
    Surface(true),
    FlowRow(true),
    FlowColumn(true),
    IconButton(false),
    LazyColumn(true),
    LazyRow(true),
    TopAppBar(false),
    NavigationBar(false),
    TabRow(false),
    Scaffold(true),
    LazyVerticalGrid(true),
    LazyHorizontalGrid(true),
    HorizontalPager(true),
    VerticalPager(true),
    ModalBottomSheet(true),
    AlertDialog(false),
    DropdownMenu(false),
    Snackbar(false),
    SegmentedButtons(false),
    FilledIconButton(false),
    FilledTonalIconButton(false),
    OutlinedIconButton(false),
    ElevatedAssistChip(false),
    ElevatedSuggestionChip(false),
    ElevatedFilterChip(false),
    InputChip(false),
    ListItem(false),
    RangeSlider(false)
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

    @Serializable @SerialName("alpha")
    data class Alpha(val percent: Int = 50) : ModifierOp
    @Serializable @SerialName("rotate")
    data class Rotate(val degrees: Int = 45) : ModifierOp
    @Serializable @SerialName("shadow")
    data class Shadow(val dp: Int = 8) : ModifierOp
    @Serializable @SerialName("size")
    data class Size(val dp: Int = 96) : ModifierOp
    @Serializable @SerialName("offset")
    data class Offset(val x: Int = 8, val y: Int = 8) : ModifierOp
    @Serializable @SerialName("aspect")
    data class AspectRatio(val ratio: Float = 1.5f) : ModifierOp
    @Serializable @SerialName("fillMaxHeight")
    data object FillMaxHeight : ModifierOp

    @Serializable @SerialName("scale")
    data class Scale(val percent: Int = 120) : ModifierOp
    @Serializable @SerialName("widthFraction")
    data class WidthFraction(val percent: Int = 50) : ModifierOp
    @Serializable @SerialName("minHeight")
    data class MinHeight(val dp: Int = 64) : ModifierOp
    @Serializable @SerialName("wrapContent")
    data object WrapContent : ModifierOp

    @Serializable @SerialName("paddingHorizontal")
    data class PaddingHorizontal(val dp: Int = 16) : ModifierOp
    @Serializable @SerialName("paddingVertical")
    data class PaddingVertical(val dp: Int = 8) : ModifierOp
    @Serializable @SerialName("circle")
    data object Circle : ModifierOp
    @Serializable @SerialName("gradient")
    data class Gradient(val start: String = "#6750A4", val end: String = "#03A9F4") : ModifierOp
    @Serializable @SerialName("minWidth")
    data class MinWidth(val dp: Int = 120) : ModifierOp
    @Serializable @SerialName("maxWidth")
    data class MaxWidth(val dp: Int = 240) : ModifierOp

    /** A modifier described in the renderer's table, looked up by name. */
    @Serializable @SerialName("extra")
    data class Extra(val name: String, val value: Float = 0f, val hex: String = "#6750A4") : ModifierOp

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
    val bold: Boolean = false,
    val centered: Boolean = false,
    val progress: Int = 50,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val maxLines: Int = 0,
    val arrange: Int = 0,
    /** Screen opened when a button or chip is tapped. */
    val target: String = "",
    val align: Int = 0,
    val disabled: Boolean = false,
    val containerColor: String? = null,
    val contentColor: String? = null,
    val placeholder: String = "",
    val password: Boolean = false,
    val singleLine: Boolean = false,
    val items: String = "",
    val selected: Int = 0,
    val navText: String = "",
    val actionText: String = "",
    val contentPadding: Int = 0,
    val reverse: Boolean = false,
    val maxSize: Int = 400,
    val linkItems: Boolean = false,
    val cells: Int = 2,
    val checked: Boolean = false,
    val steps: Int = 0,
    val thickness: Int = 1,
    val indeterminate: Boolean = false,
    val minLines: Int = 1,
    val noWrap: Boolean = false,
    val rangeStart: Int = 20,
    val noSwipe: Boolean = false,
    val fabPosition: Int = 2,
    val fullSheet: Boolean = false,
    val hideHandle: Boolean = false,
    val weight: Int = 0,
    val family: Int = 0,
    val letterSpacing: Int = 0,
    val lineHeight: Int = 0,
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
    NodeType.FilledIconButton, NodeType.FilledTonalIconButton, NodeType.OutlinedIconButton -> UiNode(type, text = "★", fontSize = 20)
    NodeType.ElevatedAssistChip, NodeType.ElevatedSuggestionChip, NodeType.ElevatedFilterChip, NodeType.InputChip -> UiNode(type, text = "Chip")
    NodeType.ListItem -> UiNode(type, text = "Headline", placeholder = "Supporting text", actionText = "›")
    NodeType.RangeSlider -> UiNode(type, progress = 80)
    NodeType.AlertDialog -> UiNode(type, text = "Delete item?",
        placeholder = "This cannot be undone.", actionText = "Delete", navText = "Cancel")
    NodeType.DropdownMenu -> UiNode(type, text = "Menu", items = "Edit,Share,Delete")
    NodeType.Snackbar -> UiNode(type, text = "Message sent", actionText = "Undo")
    NodeType.SegmentedButtons -> UiNode(type, items = "Day,Week,Month")
    NodeType.Scaffold -> UiNode(type, maxSize = 700)
    NodeType.LazyVerticalGrid, NodeType.LazyHorizontalGrid ->
        UiNode(type, spacing = 8, contentPadding = 8, maxSize = 300)
    NodeType.HorizontalPager, NodeType.VerticalPager -> UiNode(type, maxSize = 240)
    NodeType.ModalBottomSheet -> UiNode(type, text = "Open sheet", spacing = 8)
    NodeType.LazyColumn, NodeType.LazyRow -> UiNode(type, spacing = 8, contentPadding = 8)
    NodeType.TopAppBar -> UiNode(type, text = "Title", navText = "‹", actionText = "⋮")
    NodeType.NavigationBar -> UiNode(type, items = "Home,Search,Profile")
    NodeType.TabRow -> UiNode(type, items = "One,Two,Three")
    NodeType.Surface, NodeType.FlowRow, NodeType.FlowColumn -> UiNode(type, spacing = 8)
    NodeType.IconButton -> UiNode(type, text = "★", fontSize = 20)
    NodeType.ElevatedButton -> UiNode(type, text = "Elevated")
    NodeType.FilledTonalButton -> UiNode(type, text = "Tonal")
    NodeType.SmallFloatingActionButton,
    NodeType.LargeFloatingActionButton -> UiNode(type, text = "+", fontSize = 24)
    NodeType.ExtendedFloatingActionButton -> UiNode(type, text = "+ Create")
    NodeType.SuggestionChip -> UiNode(type, text = "Suggestion")
    NodeType.FilterChip -> UiNode(type, text = "Filter")
    NodeType.Badge -> UiNode(type, text = "3", fontSize = 11)
    NodeType.VerticalDivider -> UiNode(type, modifiers = listOf(ModifierOp.Height(48)))
    NodeType.FilledTextField -> UiNode(type, text = "Label")
    NodeType.ElevatedCard, NodeType.OutlinedCard -> UiNode(type, spacing = 8)
    NodeType.FloatingActionButton -> UiNode(type, text = "+", fontSize = 24)
    NodeType.OutlinedButton -> UiNode(type, text = "Outlined")
    NodeType.TextButton -> UiNode(type, text = "Action")
    NodeType.AssistChip -> UiNode(type, text = "Chip")
    NodeType.Slider, NodeType.RadioButton, NodeType.LinearProgressIndicator,
    NodeType.CircularProgressIndicator -> UiNode(type)
    NodeType.TextField -> UiNode(type, text = "Label")
    NodeType.Switch, NodeType.Checkbox, NodeType.Divider -> UiNode(type)
}

@Serializable
data class Page(val name: String, val root: UiNode, val code: String? = null)

fun UiNode.itemList() = items.split(",").map { it.trim() }.filter { it.isNotEmpty() }
