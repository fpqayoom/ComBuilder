package com.example.composebuilder.model

fun UiNode.find(id: String): UiNode? =
    if (this.id == id) this else children.firstNotNullOfOrNull { it.find(id) }

/** Root-to-node path, used for breadcrumbs. Empty if the id is missing. */
fun UiNode.pathTo(id: String): List<UiNode> {
    if (this.id == id) return listOf(this)
    for (child in children) {
        val path = child.pathTo(id)
        if (path.isNotEmpty()) return listOf(this) + path
    }
    return emptyList()
}

fun UiNode.parentOf(id: String): UiNode? = pathTo(id).dropLast(1).lastOrNull()

fun UiNode.update(id: String, transform: (UiNode) -> UiNode): UiNode =
    if (this.id == id) transform(this)
    else copy(children = children.map { it.update(id, transform) })

fun UiNode.remove(id: String): UiNode =
    copy(children = children.filter { it.id != id }.map { it.remove(id) })

fun UiNode.insert(parentId: String, index: Int, node: UiNode): UiNode =
    update(parentId) { parent ->
        if (!parent.type.isContainer) parent
        else parent.copy(children = parent.children.toMutableList().apply {
            add(index.coerceIn(0, size), node)
        })
    }

fun UiNode.canMove(nodeId: String, parentId: String): Boolean {
    if (nodeId == id) return false
    val node = find(nodeId) ?: return false
    val parent = find(parentId) ?: return false
    return parent.type.isContainer && node.find(parentId) == null
}

/** [index] is a slot position in the target's children BEFORE the move. */
fun UiNode.move(nodeId: String, parentId: String, index: Int): UiNode {
    if (!canMove(nodeId, parentId)) return this
    val node = find(nodeId) ?: return this
    val oldParent = parentOf(nodeId) ?: return this
    val oldIndex = oldParent.children.indexOfFirst { it.id == nodeId }
    val target = if (oldParent.id == parentId && oldIndex < index) index - 1 else index
    return remove(nodeId).insert(parentId, target, node)
}

fun allowsWeight(parent: NodeType?) = parent == NodeType.Row || parent == NodeType.Column

/** Enforces scope rules and safe numeric ranges. */
fun UiNode.sanitized(parent: NodeType? = null): UiNode = copy(
    fontSize = fontSize.coerceIn(8, 96),
    spacing = spacing.coerceIn(0, 200),
    progress = progress.coerceIn(0, 100),
    maxLines = if (maxLines > 0) maxLines.coerceIn(minLines.coerceIn(1, 20), 100) else 0,
    arrange = arrange.coerceIn(0, 3),
    align = align.coerceIn(0, 3),
    cells = cells.coerceIn(1, 6),
    minLines = minLines.coerceIn(1, 20),
    rangeStart = rangeStart.coerceIn(0, 100),
    steps = steps.coerceIn(0, 50),
    thickness = thickness.coerceIn(1, 32),
    fabPosition = fabPosition.coerceIn(0, 2),
    selected = selected.coerceIn(0, 20),
    contentPadding = contentPadding.coerceIn(0, 200),
    maxSize = maxSize.coerceIn(48, 2000),
    weight = weight.coerceIn(0, 900),
    family = family.coerceIn(0, 3),
    letterSpacing = letterSpacing.coerceIn(0, 50),
    lineHeight = lineHeight.coerceIn(0, 200),
    modifiers = modifiers.mapNotNull { op ->
        when (op) {
            is ModifierOp.Weight ->
                if (!allowsWeight(parent)) null
                else op.copy(value = if (op.value > 0f) op.value.coerceAtMost(100f) else 1f)
            is ModifierOp.Padding -> op.copy(dp = op.dp.coerceIn(0, 500))
            is ModifierOp.Width -> op.copy(dp = op.dp.coerceIn(0, 2000))
            is ModifierOp.Height -> op.copy(dp = op.dp.coerceIn(0, 2000))
            is ModifierOp.CornerRadius -> op.copy(dp = op.dp.coerceIn(0, 200))
            is ModifierOp.Border -> op.copy(dp = op.dp.coerceIn(1, 50))
            is ModifierOp.Alpha -> op.copy(percent = op.percent.coerceIn(0, 100))
            is ModifierOp.Shadow -> op.copy(dp = op.dp.coerceIn(0, 50))
            is ModifierOp.Size -> op.copy(dp = op.dp.coerceIn(0, 2000))
            is ModifierOp.AspectRatio ->
                op.copy(ratio = if (op.ratio > 0f) op.ratio.coerceIn(0.1f, 10f) else 1f)
            is ModifierOp.Scale -> op.copy(percent = op.percent.coerceIn(10, 500))
            is ModifierOp.WidthFraction -> op.copy(percent = op.percent.coerceIn(1, 100))
            is ModifierOp.MinHeight -> op.copy(dp = op.dp.coerceIn(0, 2000))
            is ModifierOp.PaddingHorizontal -> op.copy(dp = op.dp.coerceIn(0, 500))
            is ModifierOp.PaddingVertical -> op.copy(dp = op.dp.coerceIn(0, 500))
            is ModifierOp.MinWidth -> op.copy(dp = op.dp.coerceIn(0, 2000))
            is ModifierOp.MaxWidth -> op.copy(dp = op.dp.coerceIn(0, 2000))
            is ModifierOp.Extra -> op.copy(value = op.value.coerceIn(-1000f, 2000f))
            else -> op
        }
    },
    children = children.map { it.sanitized(type) }
)

/** Throws IllegalArgumentException for a structurally invalid project. */
fun validate(root: UiNode) {
    require(root.type.isContainer) { "Root must be a container" }
    val ids = mutableSetOf<String>()
    fun walk(node: UiNode, depth: Int) {
        require(depth <= 30) { "Tree is too deep" }
        require(ids.add(node.id)) { "Duplicate node id" }
        require(node.type.isContainer || node.children.isEmpty()) {
            "${node.type} cannot have children"
        }
        node.children.forEach { walk(it, depth + 1) }
    }
    walk(root, 0)
}

/** Accepts #RRGGBB or #AARRGGBB and returns ARGB, or null if invalid. */
fun parseHex(hex: String?): Long? {
    val raw = hex?.trim()?.removePrefix("#") ?: return null
    if (raw.length != 6 && raw.length != 8) return null
    if (!raw.all { it in "0123456789abcdefABCDEF" }) return null
    return (if (raw.length == 6) "FF$raw" else raw).toLong(16)
}
