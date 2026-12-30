package com.example.composebuilder.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp

/** App settings, saved on the device. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var theme by mutableStateOf(prefs.getInt("theme", 0))
        private set
    var panelRight by mutableStateOf(prefs.getBoolean("panelRight", false))
        private set

    fun chooseTheme(value: Int) {
        theme = value
        prefs.edit().putInt("theme", value).apply()
    }

    fun choosePanelRight(value: Boolean) {
        panelRight = value
        prefs.edit().putBoolean("panelRight", value).apply()
    }
}

@Composable
fun SettingsDialog(settings: AppSettings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("App theme")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("System", "Light", "Dark").forEachIndexed { i, name ->
                        FilterChip(settings.theme == i, { settings.chooseTheme(i) }, { Text(name) })
                    }
                }
                Text("Properties panel")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!settings.panelRight, { settings.choosePanelRight(false) }, { Text("Bottom") })
                    FilterChip(settings.panelRight, { settings.choosePanelRight(true) }, { Text("Right") })
                }
            }
        }
    )
}
