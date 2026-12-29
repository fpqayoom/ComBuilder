package com.example.composebuilder.ui

import com.example.composebuilder.model.*

private fun page(vararg children: UiNode) = UiNode(
    NodeType.Column, id = "root", spacing = 12,
    modifiers = listOf(ModifierOp.FillMaxWidth, ModifierOp.Padding(24)),
    children = children.toList()
)

private fun title(text: String) = UiNode(NodeType.Text, text = text, fontSize = 28)
private fun wide(type: NodeType, text: String) =
    UiNode(type, text = text, modifiers = listOf(ModifierOp.FillMaxWidth))
private fun setting(text: String) = UiNode(
    NodeType.Row, spacing = 12, modifiers = listOf(ModifierOp.FillMaxWidth),
    children = listOf(
        UiNode(NodeType.Text, text = text, modifiers = listOf(ModifierOp.Weight())),
        newNode(NodeType.Switch)
    )
)

val templates: Map<String, () -> UiNode> = mapOf(
    "Sign up" to {
        page(
            title("Create account"),
            wide(NodeType.TextField, "Name"),
            wide(NodeType.TextField, "Email"),
            wide(NodeType.TextField, "Password"),
            wide(NodeType.Button, "Sign up"),
            wide(NodeType.TextButton, "I already have an account")
        )
    },
    "Dashboard" to {
        fun stat(label: String) = UiNode(
            NodeType.Card, modifiers = listOf(ModifierOp.Weight()),
            children = listOf(
                UiNode(NodeType.Text, text = label,
                    modifiers = listOf(ModifierOp.Padding(12))),
                UiNode(NodeType.LinearProgressIndicator,
                    modifiers = listOf(ModifierOp.Padding(12)))
            )
        )
        page(title("Dashboard"), UiNode(
            NodeType.Row, spacing = 12, modifiers = listOf(ModifierOp.FillMaxWidth),
            children = listOf(stat("Tasks"), stat("Goals"))
        ))
    },
    "Onboarding" to {
        page(
            UiNode(NodeType.Image, modifiers = listOf(
                ModifierOp.FillMaxWidth, ModifierOp.Height(200), ModifierOp.CornerRadius(24))),
            title("Get started"),
            UiNode(NodeType.Text, text = "Tell people what your app does."),
            wide(NodeType.Button, "Continue"),
            wide(NodeType.TextButton, "Skip")
        )
    },
    "Chat" to {
        fun bubble(text: String, type: NodeType) = UiNode(
            type, children = listOf(UiNode(
                NodeType.Text, text = text, modifiers = listOf(ModifierOp.Padding(12))))
        )
        page(
            title("Chat"),
            bubble("Hi there!", NodeType.Card),
            bubble("Hello, how can I help?", NodeType.OutlinedCard),
            wide(NodeType.FilledTextField, "Message"),
            wide(NodeType.Button, "Send")
        )
    },
    "Login" to {
        page(
            title("Welcome back"),
            wide(NodeType.TextField, "Email"),
            wide(NodeType.TextField, "Password"),
            wide(NodeType.Button, "Sign in")
        )
    },
    "Settings" to {
        page(title("Settings"), setting("Notifications"),
            newNode(NodeType.Divider), setting("Sync"))
    },
    "Profile" to {
        page(
            UiNode(NodeType.Image, modifiers = listOf(
                ModifierOp.Width(96), ModifierOp.Height(96), ModifierOp.CornerRadius(48))),
            title("Your name"),
            UiNode(NodeType.Text, text = "Short bio"),
            wide(NodeType.Button, "Edit profile")
        )
    }
)
