package com.example.composebuilder.renderer

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/** [default] null means the modifier takes no number. */
class ExtraModifier(
    val default: Float?,
    val colored: Boolean,
    val imports: List<String>,
    val render: (Modifier, Float, Color) -> Modifier,
    val code: (Float, String) -> String
)

private fun d(v: Float) = "${v.toInt()}.dp"

private fun plain(call: String, import: String, render: (Modifier) -> Modifier) =
    ExtraModifier(null, false, listOf(import), { m, _, _ -> render(m) }, { _, _ -> ".$call" })

private fun size(default: Float, import: String, render: (Modifier, Float) -> Modifier, code: (String) -> String) =
    ExtraModifier(default, false, listOf(import, "ui.unit.dp"), { m, v, _ -> render(m, v) }, { v, _ -> code(d(v)) })

private fun layer(default: Float, property: String, render: (Modifier, Float) -> Modifier) =
    ExtraModifier(default, false, listOf("ui.graphics.graphicsLayer"), { m, v, _ -> render(m, v) },
        { v, _ -> ".graphicsLayer { $property = ${v}f }" })

private fun painted(default: Float, imports: List<String>, render: (Modifier, Float, Color) -> Modifier,
    code: (String, String) -> String) =
    ExtraModifier(default, true, imports + "ui.unit.dp", render, { v, c -> code(d(v), c) })

private const val L = "foundation.layout."
private const val S = "foundation.shape."

val extraModifiers: Map<String, ExtraModifier> = mapOf(
    "statusBarsPadding" to plain("statusBarsPadding()", L + "statusBarsPadding") { it.statusBarsPadding() },
    "navigationBarsPadding" to plain("navigationBarsPadding()", L + "navigationBarsPadding") { it.navigationBarsPadding() },
    "systemBarsPadding" to plain("systemBarsPadding()", L + "systemBarsPadding") { it.systemBarsPadding() },
    "safeDrawingPadding" to plain("safeDrawingPadding()", L + "safeDrawingPadding") { it.safeDrawingPadding() },
    "safeContentPadding" to plain("safeContentPadding()", L + "safeContentPadding") { it.safeContentPadding() },
    "imePadding" to plain("imePadding()", L + "imePadding") { it.imePadding() },
    "cutoutPadding" to plain("displayCutoutPadding()", L + "displayCutoutPadding") { it.displayCutoutPadding() },
    "paddingStart" to size(16f, L + "padding", { m, v -> m.padding(start = v.coerceAtLeast(0f).dp) }) { ".padding(start = $it)" },
    "paddingTop" to size(16f, L + "padding", { m, v -> m.padding(top = v.coerceAtLeast(0f).dp) }) { ".padding(top = $it)" },
    "paddingEnd" to size(16f, L + "padding", { m, v -> m.padding(end = v.coerceAtLeast(0f).dp) }) { ".padding(end = $it)" },
    "paddingBottom" to size(16f, L + "padding", { m, v -> m.padding(bottom = v.coerceAtLeast(0f).dp) }) { ".padding(bottom = $it)" },
    "requiredWidth" to size(120f, L + "requiredWidth", { m, v -> m.requiredWidth(v.coerceAtLeast(0f).dp) }) { ".requiredWidth($it)" },
    "requiredHeight" to size(64f, L + "requiredHeight", { m, v -> m.requiredHeight(v.coerceAtLeast(0f).dp) }) { ".requiredHeight($it)" },
    "requiredSize" to size(80f, L + "requiredSize", { m, v -> m.requiredSize(v.coerceAtLeast(0f).dp) }) { ".requiredSize($it)" },
    "maxHeight" to size(200f, L + "heightIn", { m, v -> m.heightIn(max = v.coerceAtLeast(0f).dp) }) { ".heightIn(max = $it)" },
    "wrapContentWidth" to plain("wrapContentWidth()", L + "wrapContentWidth") { it.wrapContentWidth() },
    "wrapContentHeight" to plain("wrapContentHeight()", L + "wrapContentHeight") { it.wrapContentHeight() },
    "zIndex" to ExtraModifier(1f, false, listOf("ui.zIndex"), { m, v, _ -> m.zIndex(v) }, { v, _ -> ".zIndex(${v}f)" }),
    "rotationX" to layer(30f, "rotationX") { m, v -> m.graphicsLayer { rotationX = v } },
    "rotationY" to layer(30f, "rotationY") { m, v -> m.graphicsLayer { rotationY = v } },
    "scaleX" to layer(1.5f, "scaleX") { m, v -> m.graphicsLayer { scaleX = v } },
    "scaleY" to layer(1.5f, "scaleY") { m, v -> m.graphicsLayer { scaleY = v } },
    "translationX" to layer(24f, "translationX") { m, v -> m.graphicsLayer { translationX = v } },
    "translationY" to layer(24f, "translationY") { m, v -> m.graphicsLayer { translationY = v } },
    "blur" to size(4f, "ui.draw.blur", { m, v -> m.blur(v.coerceAtLeast(0f).dp) }) { ".blur($it)" },
    "clipToBounds" to plain("clipToBounds()", "ui.draw.clipToBounds") { it.clipToBounds() },
    "cutCorners" to ExtraModifier(12f, false, listOf("ui.draw.clip", S + "CutCornerShape", "ui.unit.dp"),
        { m, v, _ -> m.clip(CutCornerShape(v.coerceAtLeast(0f).dp)) }, { v, _ -> ".clip(CutCornerShape(${d(v)}))" }),
    "topCorners" to ExtraModifier(24f, false, listOf("ui.draw.clip", S + "RoundedCornerShape", "ui.unit.dp"),
        { m, v, _ -> m.clip(RoundedCornerShape(topStart = v.coerceAtLeast(0f).dp, topEnd = v.coerceAtLeast(0f).dp)) },
        { v, _ -> ".clip(RoundedCornerShape(topStart = ${d(v)}, topEnd = ${d(v)}))" }),
    "bottomCorners" to ExtraModifier(24f, false, listOf("ui.draw.clip", S + "RoundedCornerShape", "ui.unit.dp"),
        { m, v, _ -> m.clip(RoundedCornerShape(bottomStart = v.coerceAtLeast(0f).dp, bottomEnd = v.coerceAtLeast(0f).dp)) },
        { v, _ -> ".clip(RoundedCornerShape(bottomStart = ${d(v)}, bottomEnd = ${d(v)}))" }),
    "marquee" to plain("basicMarquee()", "foundation.basicMarquee") { it.basicMarquee() },
    "animateContentSize" to plain("animateContentSize()", "animation.animateContentSize") { it.animateContentSize() },
    "clickable" to plain("clickable {}", "foundation.clickable") { it.clickable {} },
    "focusable" to plain("focusable()", "foundation.focusable") { it.focusable() },
    "roundedBackground" to painted(16f, listOf("foundation.background", S + "RoundedCornerShape"),
        { m, v, c -> m.background(c, RoundedCornerShape(v.coerceAtLeast(0f).dp)) }) { v, c -> ".background($c, RoundedCornerShape($v))" },
    "circleBackground" to ExtraModifier(null, true, listOf("foundation.background", S + "CircleShape"),
        { m, _, c -> m.background(c, CircleShape) }, { _, c -> ".background($c, CircleShape)" }),
    "roundedBorder" to painted(16f, listOf("foundation.border", S + "RoundedCornerShape"),
        { m, v, c -> m.border(2.dp, c, RoundedCornerShape(v.coerceAtLeast(0f).dp)) }) { v, c -> ".border(2.dp, $c, RoundedCornerShape($v))" },
    "circleBorder" to painted(2f, listOf("foundation.border", S + "CircleShape"),
        { m, v, c -> m.border(v.coerceAtLeast(1f).dp, c, CircleShape) }) { v, c -> ".border($v, $c, CircleShape)" }
)
