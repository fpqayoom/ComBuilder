@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.composebuilder.renderer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.*

private fun color(hex: String?, fallback: Color) = parseHex(hex)?.let { Color(it) } ?: fallback

/** Lists and bars. */
@Composable
internal fun RenderListOrBar(node: UiNode, modifier: Modifier) {
    val designer = LocalDesigner.current
    val navigate = LocalNavigate.current
    val gap = Arrangement.spacedBy(node.spacing.dp)
    val padding = PaddingValues(node.contentPadding.dp)
    val labels = node.itemList()
    var current by remember(node.id, node.selected) { mutableIntStateOf(node.selected) }
    val index = current.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
    fun pick(i: Int) {
        if (designer != null) designer.select(node.id)
        else {
            current = i
            if (node.linkItems) navigate(labels[i])
        }
    }
    when (node.type) {
        NodeType.LazyColumn -> LazyColumn(
            modifier.heightIn(max = node.maxSize.dp), contentPadding = padding,
            reverseLayout = node.reverse, verticalArrangement = gap,
            horizontalAlignment = if (node.centered) Alignment.CenterHorizontally else Alignment.Start
        ) { items(node.children, key = { it.id }) { RenderNode(it) } }
        NodeType.LazyRow -> LazyRow(
            modifier.widthIn(max = node.maxSize.dp), contentPadding = padding,
            reverseLayout = node.reverse, horizontalArrangement = gap,
            verticalAlignment = if (node.centered) Alignment.CenterVertically else Alignment.Top
        ) { items(node.children, key = { it.id }) { RenderNode(it) } }
        NodeType.TopAppBar -> {
            val content = color(node.contentColor, MaterialTheme.colorScheme.onSurface)
            val colors = TopAppBarDefaults.topAppBarColors(
                containerColor = color(node.containerColor, MaterialTheme.colorScheme.surface),
                titleContentColor = content
            )
            val title: @Composable () -> Unit = { Text(node.text) }
            val nav: @Composable () -> Unit = {
                if (node.navText.isNotEmpty()) {
                    TextButton(onClick = { designer?.select?.invoke(node.id) }) { Text(node.navText) }
                }
            }
            val actions: @Composable RowScope.() -> Unit = {
                if (node.actionText.isNotEmpty()) TextButton(onClick = {
                    if (designer != null) designer.select(node.id)
                    else if (node.target.isNotEmpty()) navigate(node.target)
                }) { Text(node.actionText) }
            }
            if (node.centered) CenterAlignedTopAppBar(
                title = title, modifier = modifier, navigationIcon = nav, actions = actions,
                windowInsets = WindowInsets(0, 0, 0, 0), colors = colors
            ) else TopAppBar(
                title = title, modifier = modifier, navigationIcon = nav, actions = actions,
                windowInsets = WindowInsets(0, 0, 0, 0), colors = colors
            )
        }
        NodeType.NavigationBar -> NavigationBar(
            modifier,
            containerColor = color(node.containerColor, NavigationBarDefaults.containerColor),
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            labels.forEachIndexed { i, label ->
                NavigationBarItem(
                    selected = i == index, onClick = { pick(i) },
                    icon = { Text("●") }, label = { Text(label) }, enabled = !node.disabled
                )
            }
        }
        NodeType.TabRow -> if (labels.isNotEmpty()) PrimaryTabRow(
            selectedTabIndex = index, modifier = modifier.widthIn(max = 800.dp),
            containerColor = color(node.containerColor, TabRowDefaults.primaryContainerColor),
            contentColor = color(node.contentColor, TabRowDefaults.primaryContentColor)
        ) {
            labels.forEachIndexed { i, label ->
                Tab(selected = i == index, onClick = { pick(i) },
                    enabled = !node.disabled, text = { Text(label) })
            }
        }
        else -> Unit
    }
}
