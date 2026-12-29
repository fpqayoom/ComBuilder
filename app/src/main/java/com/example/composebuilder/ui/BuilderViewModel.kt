package com.example.composebuilder.ui

import androidx.compose.runtime.getValue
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

    private fun commit(root: UiNode) {
        draftRoot = root.sanitized()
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
