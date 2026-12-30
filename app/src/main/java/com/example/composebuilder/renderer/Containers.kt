@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.renderer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.*

private fun tinted(hex: String?, fallback: Color) = parseHex(hex)?.let { Color(it) } ?: fallback

@Composable
internal fun RenderAdvanced(node: UiNode, modifier: Modifier) {
    val designer = LocalDesigner.current
    val gap = Arrangement.spacedBy(node.spacing.dp)
    val padding = PaddingValues(node.contentPadding.dp)
    val child: @Composable (UiNode) -> Unit = { key(it.id) { RenderNode(it) } }
    when (node.type) {
        NodeType.Scaffold -> {
            val top = node.children.filter { it.type == NodeType.TopAppBar }
            val bottom = node.children.filter { it.type == NodeType.NavigationBar }
            val fab = node.children.filter { it.type.name.endsWith("FloatingActionButton") }
            val body = node.children - (top + bottom + fab).toSet()
            Scaffold(
                modifier = modifier.heightIn(max = node.maxSize.dp).widthIn(max = 800.dp),
                topBar = { Column { top.forEach { child(it) } } },
                bottomBar = { Column { bottom.forEach { child(it) } } },
                floatingActionButton = { Column { fab.forEach { child(it) } } },
                floatingActionButtonPosition =
                    listOf(FabPosition.Start, FabPosition.Center, FabPosition.End)[node.fabPosition],
                containerColor = tinted(node.containerColor, MaterialTheme.colorScheme.background),
                contentColor = tinted(node.contentColor, MaterialTheme.colorScheme.onBackground),
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { inner ->
                Column(
                    Modifier.padding(inner).fillMaxSize().padding(node.contentPadding.dp),
                    verticalArrangement = gap
                ) { body.forEach { child(it) } }
            }
        }
        NodeType.LazyVerticalGrid -> LazyVerticalGrid(
            columns = GridCells.Fixed(node.cells),
            modifier = modifier.heightIn(max = node.maxSize.dp).widthIn(max = 800.dp),
            contentPadding = padding, reverseLayout = node.reverse,
            verticalArrangement = gap, horizontalArrangement = gap
        ) { items(node.children, key = { it.id }) { RenderNode(it) } }
        NodeType.LazyHorizontalGrid -> LazyHorizontalGrid(
            rows = GridCells.Fixed(node.cells),
            modifier = modifier.heightIn(max = node.maxSize.dp).widthIn(max = 800.dp),
            contentPadding = padding, reverseLayout = node.reverse,
            verticalArrangement = gap, horizontalArrangement = gap
        ) { items(node.children, key = { it.id }) { RenderNode(it) } }
        NodeType.HorizontalPager, NodeType.VerticalPager -> {
            val count by rememberUpdatedState(node.children.size)
            val state = rememberPagerState(
                initialPage = node.selected.coerceIn(0, (node.children.size - 1).coerceAtLeast(0))
            ) { count }
            val bounded = modifier.heightIn(max = node.maxSize.dp).widthIn(max = 800.dp)
            val page: @Composable (Int) -> Unit = { i ->
                node.children.getOrNull(i)?.let { child(it) }
            }
            if (node.type == NodeType.HorizontalPager) HorizontalPager(
                state, bounded, contentPadding = padding, pageSpacing = node.spacing.dp,
                userScrollEnabled = !node.noSwipe
            ) { page(it) } else VerticalPager(
                state, bounded, contentPadding = padding, pageSpacing = node.spacing.dp,
                userScrollEnabled = !node.noSwipe
            ) { page(it) }
        }
        NodeType.ModalBottomSheet -> {
            val container = tinted(node.containerColor, MaterialTheme.colorScheme.surfaceContainerLow)
            val content: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = gap) {
                    node.children.forEach { child(it) }
                }
            }
            if (designer != null) {
                // Drawn inline on the canvas so its content can be edited
                Surface(modifier.fillMaxWidth(), color = container,
                    shape = MaterialTheme.shapes.large, shadowElevation = 6.dp) {
                    Column {
                        if (!node.hideHandle) Text("━━", Modifier.padding(8.dp))
                        content()
                    }
                }
            } else {
                var show by remember(node.id) { mutableStateOf(false) }
                Button(onClick = { show = true }, modifier = modifier) { Text(node.text) }
                if (show) ModalBottomSheet(
                    onDismissRequest = { show = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = node.fullSheet),
                    containerColor = container,
                    dragHandle = if (node.hideHandle) null else {
                        { BottomSheetDefaults.DragHandle() }
                    }
                ) { content() }
            }
        }
        else -> Unit
    }
}
