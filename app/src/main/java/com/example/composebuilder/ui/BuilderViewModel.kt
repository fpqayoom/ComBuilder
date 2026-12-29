package com.example.composebuilder.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.composebuilder.codegen.CodeGenerator
import com.example.composebuilder.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Project(val version: Int = 1, val root: UiNode)

private val json = Json {
    prettyPrint = true
    encodeDefaults = true
    ignoreUnknownKeys = true
}

private fun emptyRoot() = UiNode(
    type = NodeType.Column,
    id = "root",
    spacing = 8,
    modifiers = listOf(ModifierOp.FillMaxWidth, ModifierOp.Padding(16))
)

private fun decode(text: String): UiNode {
    val project = json.decodeFromString<Project>(text)
    require(project.version == 1) { "Unsupported project version" }
    validate(project.root)
    return project.root.sanitized()
}

class BuilderViewModel(private val saved: SavedStateHandle) : ViewModel() {
    var draftRoot by mutableStateOf(
        saved.get<String>("draft")?.let { runCatching { decode(it) }.getOrNull() }
            ?: emptyRoot()
    )
        private set
    var previewRoot by mutableStateOf<UiNode?>(null)
        private set
    var generatedCode by mutableStateOf("")
        private set
    var selectedId by mutableStateOf(draftRoot.id)
        private set

    val selected: UiNode get() = draftRoot.find(selectedId) ?: draftRoot

    private val undoStack = mutableStateListOf<UiNode>()
    private val redoStack = mutableStateListOf<UiNode>()
    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()

    /** Bumped on undo/redo so property fields reload. */
    var stamp by mutableStateOf(0)
        private set

    fun undo() {
        stamp++
        if (!canUndo) return
        redoStack.add(draftRoot)
        restore(undoStack.removeAt(undoStack.lastIndex))
    }

    fun redo() {
        stamp++
        if (!canRedo) return
        undoStack.add(draftRoot)
        restore(redoStack.removeAt(redoStack.lastIndex))
    }

    fun duplicate() {
        val node = selected
        val parent = draftRoot.parentOf(node.id) ?: return
        fun fresh(n: UiNode): UiNode = n.copy(
            id = java.util.UUID.randomUUID().toString(),
            children = n.children.map { fresh(it) }
        )
        val copy = fresh(node)
        val index = parent.children.indexOfFirst { it.id == node.id } + 1
        commit(draftRoot.insert(parent.id, index, copy))
        selectedId = copy.id
    }

    private fun commit(root: UiNode) {
        val next = root.sanitized()
        if (next == draftRoot) return
        undoStack.add(draftRoot)
        if (undoStack.size > 100) undoStack.removeAt(0)
        redoStack.clear()
        restore(next)
    }

    private fun restore(root: UiNode) {
        draftRoot = root
        if (draftRoot.find(selectedId) == null) selectedId = draftRoot.id
        saved["draft"] = toJson()
    }

    fun select(id: String) { selectedId = id }

    fun insertNew(type: NodeType, parentId: String, index: Int) {
        val node = newNode(type)
        commit(draftRoot.insert(parentId, index, node))
        if (draftRoot.find(node.id) != null) selectedId = node.id
    }

    /** Tap-to-add: inside a selected container, otherwise after the selection. */
    fun add(type: NodeType) {
        val node = selected
        if (node.type.isContainer) {
            insertNew(type, node.id, node.children.size)
        } else {
            val parent = draftRoot.parentOf(node.id) ?: return
            val index = parent.children.indexOfFirst { it.id == node.id } + 1
            insertNew(type, parent.id, index)
        }
    }

    fun move(nodeId: String, parentId: String, index: Int) =
        commit(draftRoot.move(nodeId, parentId, index))

    fun delete(id: String) {
        val parent = draftRoot.parentOf(id) ?: return
        commit(draftRoot.remove(id))
        selectedId = parent.id
    }

    fun edit(id: String, transform: (UiNode) -> UiNode) =
        commit(draftRoot.update(id, transform))

    var clipboard by mutableStateOf<UiNode?>(null)
        private set

    fun copySelected() { clipboard = selected }

    fun paste() {
        fun fresh(n: UiNode): UiNode = n.copy(
            id = java.util.UUID.randomUUID().toString(),
            children = n.children.map { fresh(it) }
        )
        val node = fresh(clipboard ?: return)
        val target = selected
        val parent = if (target.type.isContainer) target else draftRoot.parentOf(target.id) ?: return
        val index = if (parent.id == target.id) parent.children.size
        else parent.children.indexOfFirst { it.id == target.id } + 1
        commit(draftRoot.insert(parent.id, index, node))
        selectedId = node.id
    }

    fun wrap(type: NodeType) {
        val node = selected
        if (node.id == draftRoot.id || !type.isContainer) return
        val wrapper = newNode(type).copy(children = listOf(node))
        commit(draftRoot.update(node.id) { wrapper })
        selectedId = wrapper.id
    }

    fun cut() {
        if (selected.id == draftRoot.id) return
        copySelected()
        delete(selected.id)
    }

    fun newDesign() {
        commit(emptyRoot())
        selectedId = draftRoot.id
    }

    fun selectParent() {
        draftRoot.parentOf(selected.id)?.let { selectedId = it.id }
    }

    fun moveToEdge(first: Boolean) {
        val id = selected.id
        val parent = draftRoot.parentOf(id) ?: return
        move(id, parent.id, if (first) 0 else parent.children.size)
    }

    fun applyTemplate(root: UiNode) {
        commit(root)
        selectedId = draftRoot.id
    }

    fun generatePreview() {
        previewRoot = draftRoot
        generatedCode = CodeGenerator.generate(draftRoot)
    }

    fun toJson(): String = json.encodeToString(Project(root = draftRoot))

    /** Returns false and keeps the current draft if the file is invalid. */
    fun load(text: String): Boolean {
        val root = runCatching { decode(text) }.getOrNull() ?: return false
        commit(root)
        selectedId = root.id
        previewRoot = null
        generatedCode = ""
        return true
    }
}
