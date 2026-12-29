package com.example.composebuilder.ui

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.composebuilder.codegen.CodeGenerator

@Composable
fun EditMenu(vm: BuilderViewModel) {
    var open by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val child = vm.selected.id != vm.draftRoot.id

    fun share() {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, CodeGenerator.generate(vm.draftRoot))
        context.startActivity(Intent.createChooser(send, "Share code"))
    }

    val actions = listOf<Triple<String, Boolean, () -> Unit>>(
        Triple("Cut", child, { vm.cut() }),
        Triple("Select parent", child, { vm.selectParent() }),
        Triple("Move to first", child, { vm.moveToEdge(true) }),
        Triple("Move to last", child, { vm.moveToEdge(false) }),
        Triple("New blank design", true, { vm.newDesign() }),
        Triple("Share code", true, { share() })
    )
    Box {
        TextButton(onClick = { open = true }) { Text("Edit") }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            actions.forEach { (label, enabled, action) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    enabled = enabled,
                    onClick = { open = false; action() }
                )
            }
        }
    }
}
