package com.example.composebuilder.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.Page
import com.example.composebuilder.renderer.LocalNavigate
import com.example.composebuilder.renderer.RenderNode

@Composable
fun ScreenBar(vm: BuilderViewModel) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        vm.pages.forEachIndexed { i, page ->
            FilterChip(
                selected = i == vm.current,
                onClick = { vm.switchTo(i) },
                label = { Text(page.name) }
            )
        }
        AssistChip(onClick = vm::addPage, label = { Text("+ Screen") })
        if (vm.pages.size > 1) {
            AssistChip(onClick = vm::deletePage, label = { Text("Delete screen") })
        }
    }
}

/** Interactive preview: buttons with a target switch screens. */
@Composable
fun PreviewPane(pages: List<Page>) {
    var name by remember(pages) { mutableStateOf(pages.firstOrNull()?.name.orEmpty()) }
    val page = pages.find { it.name == name } ?: return
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalNavigate provides { to: String -> if (pages.any { it.name == to }) name = to }) {
            key(page.name) { RenderNode(page.root) }
        }
    }
}
