package com.example.composebuilder.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CodeEditor(vm: BuilderViewModel, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (vm.isCodeEdited) {
            Text(
                "Edited by hand. Canvas changes are not merged into this screen's code.",
                Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = { vm.setCode(null) }) { Text("Discard edits and regenerate") }
        }
        Box(
            Modifier.fillMaxSize().imePadding()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            BasicTextField(
                value = vm.screenCode(),
                onValueChange = { if (it != vm.screenCode()) vm.setCode(it) },
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = FontFamily.Monospace, fontSize = 13.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = VisualTransformation {
                    TransformedText(highlight(it.text), OffsetMapping.Identity)
                }
            )
        }
    }
}
