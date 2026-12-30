package com.example.composebuilder.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.composebuilder.model.parseHex

private fun hexOf(color: Color) = "#%08X".format(java.util.Locale.ROOT, color.toArgb())

/** Returns hue (0-360), saturation and lightness (0-1). */
private fun toHsl(c: Color): Triple<Float, Float, Float> {
    val max = maxOf(c.red, c.green, c.blue)
    val min = minOf(c.red, c.green, c.blue)
    val d = max - min
    val l = (max + min) / 2
    if (d == 0f) return Triple(0f, 0f, l)
    val s = (d / (1 - kotlin.math.abs(2 * l - 1))).coerceIn(0f, 1f)
    val h = 60 * when (max) {
        c.red -> ((c.green - c.blue) / d).mod(6f)
        c.green -> (c.blue - c.red) / d + 2
        else -> (c.red - c.green) / d + 4
    }
    return Triple(h.coerceIn(0f, 360f), s, l)
}

@Composable
private fun Channel(label: String, value: Float, max: Float, onChange: (Float) -> Unit) {
    Text("$label ${value.toInt()}", style = MaterialTheme.typography.labelMedium)
    Slider(value, onChange, valueRange = 0f..max)
}

@Composable
private fun Dots(colors: List<String>, onPick: (Color) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        colors.forEach { hex ->
            parseHex(hex)?.let { argb ->
                Surface(
                    Modifier.padding(4.dp).size(36.dp).clickable { onPick(Color(argb)) },
                    shape = MaterialTheme.shapes.small, color = Color(argb), shadowElevation = 2.dp
                ) {}
            }
        }
    }
}

/** Color picker with hex, RGB, HSL, opacity, presets and recent colors. */
@Composable
internal fun Swatches(onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }) { Text("Pick color") }
    if (!open) return
    val prefs = LocalContext.current.getSharedPreferences("colors", Context.MODE_PRIVATE)
    val recent = remember {
        prefs.getString("recent", "").orEmpty().split(",").filter { it.isNotEmpty() }
    }
    var color by remember { mutableStateOf(Color(parseHex(recent.firstOrNull()) ?: 0xFF6750A4)) }
    var hsl by remember { mutableStateOf(toHsl(color)) }
    var hex by remember { mutableStateOf(hexOf(color)) }
    var useHsl by remember { mutableStateOf(false) }
    fun set(c: Color) { color = c; hsl = toHsl(c); hex = hexOf(c) }
    fun setHsl(h: Float, s: Float, l: Float) {
        hsl = Triple(h, s, l)
        color = Color.hsl(h, s, l, color.alpha)
        hex = hexOf(color)
    }

    AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(onClick = {
                val value = hexOf(color)
                prefs.edit().putString("recent",
                    (listOf(value) + (recent - value)).take(10).joinToString(",")).apply()
                onPick(value)
                open = false
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        title = { Text("Color") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Surface(Modifier.fillMaxWidth().height(48.dp), color = color,
                    shape = MaterialTheme.shapes.medium, shadowElevation = 1.dp) {}
                OutlinedTextField(
                    hex,
                    { text ->
                        hex = text
                        parseHex(text)?.let { color = Color(it); hsl = toHsl(color) }
                    },
                    Modifier.fillMaxWidth(), label = { Text("Hex #RRGGBB or #AARRGGBB") },
                    isError = parseHex(hex) == null, singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!useHsl, { useHsl = false }, { Text("RGB") })
                    FilterChip(useHsl, { useHsl = true }, { Text("HSL") })
                }
                if (useHsl) {
                    val (h, s, l) = hsl
                    Channel("Hue", h, 360f) { setHsl(it, s, l) }
                    Channel("Saturation %", s * 100, 100f) { setHsl(h, it / 100, l) }
                    Channel("Lightness %", l * 100, 100f) { setHsl(h, s, it / 100) }
                } else {
                    Channel("Red", color.red * 255, 255f) { set(color.copy(red = it / 255)) }
                    Channel("Green", color.green * 255, 255f) { set(color.copy(green = it / 255)) }
                    Channel("Blue", color.blue * 255, 255f) { set(color.copy(blue = it / 255)) }
                }
                Channel("Opacity %", color.alpha * 100, 100f) { set(color.copy(alpha = it / 100)) }
                if (recent.isNotEmpty()) {
                    Text("Recent")
                    Dots(recent) { set(it) }
                }
                Text("Presets")
                Dots(listOf("#000000", "#FFFFFF", "#D32F2F", "#F57C00", "#FBC02D",
                    "#388E3C", "#0097A7", "#1976D2", "#6750A4", "#C2185B")) { set(it) }
            }
        }
    )
}
