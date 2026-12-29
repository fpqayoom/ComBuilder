package com.example.composebuilder.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val tokens = Regex(
    """("(?:\\.|[^"\\])*")|(@\w+)|\b(package|import|private|fun|var|by)\b|\b(\d[\w.]*)"""
)

internal fun highlight(code: String) = buildAnnotatedString {
    append(code)
    val colors = listOf(0xFF2E7D32, 0xFF8D6E00, 0xFF7B1FA2, 0xFF1565C0)
    tokens.findAll(code).forEach { match ->
        val group = (1..4).first { match.groups[it] != null }
        addStyle(
            SpanStyle(color = Color(colors[group - 1])),
            match.range.first, match.range.last + 1
        )
    }
}

@Composable
fun CodeView(code: String, modifier: Modifier = Modifier) {
    val styled = remember(code) { highlight(code) }
    val numbers = remember(code) { (1..code.lines().size).joinToString("\n") }
    Row(modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
        Text(
            numbers,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.End
        )
        Spacer(Modifier.width(12.dp))
        SelectionContainer(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            Text(styled, fontFamily = FontFamily.Monospace, softWrap = false)
        }
    }
}
