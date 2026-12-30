package com.example.composebuilder.ui

import com.example.composebuilder.model.*
import com.example.composebuilder.model.NodeType.*

private val wide = ModifierOp.FillMaxWidth
private fun pad(dp: Int = 16) = ModifierOp.Padding(dp)

private fun t(text: String, size: Int = 16, bold: Boolean = false) =
    UiNode(Text, text = text, fontSize = size, bold = bold)
private fun w(type: NodeType, text: String = "") = UiNode(type, text = text, modifiers = listOf(wide))
private fun n(type: NodeType, text: String = "") = UiNode(type, text = text)
private fun grow(node: UiNode) = node.copy(modifiers = listOf(ModifierOp.Weight()) + node.modifiers)
private fun col(vararg c: UiNode) =
    UiNode(Column, spacing = 8, modifiers = listOf(wide), children = c.toList())
private fun row(vararg c: UiNode) =
    UiNode(Row, spacing = 8, centered = true, modifiers = listOf(wide), children = c.toList())
private fun card(vararg c: UiNode, type: NodeType = Card) = UiNode(
    type, spacing = 8, modifiers = listOf(wide),
    children = listOf(col(*c).copy(modifiers = listOf(wide, pad())))
)
private fun pic(height: Int, width: Int = 0, radius: Int = 16) = UiNode(
    Image, modifiers = listOf(
        if (width == 0) wide else ModifierOp.Width(width),
        ModifierOp.Height(height), ModifierOp.CornerRadius(radius))
)
private fun stat(value: String, label: String) =
    grow(card(t(value, 28, true), t(label, 12)))
private fun option(label: String, control: NodeType) = row(grow(t(label)), n(control))
private fun person(name: String, detail: String) =
    row(pic(48, 48, 24), grow(col(t(name, bold = true), t(detail, 13))))

val blocks: Map<String, () -> UiNode> = mapOf(
    "Page header" to { col(t("Title", 28, true), t("Supporting text")) },
    "Toolbar" to { row(n(TextButton, "Back"), grow(t("Title", 20, true)), n(TextButton, "Done")) },
    "Search bar" to { row(grow(n(TextField, "Search")), n(Button, "Go")) },
    "Login form" to { col(w(TextField, "Email"), w(TextField, "Password"), w(Button, "Sign in")) },
    "Sign-up form" to { col(w(TextField, "Name"), w(TextField, "Email"),
        w(TextField, "Password"), w(Button, "Create account")) },
    "Forgot password" to { card(t("Reset password", 20, true), w(TextField, "Email"),
        w(Button, "Send link")) },
    "Code entry" to { card(t("Enter your code", 20, true), w(TextField, "6-digit code"),
        w(Button, "Verify"), w(TextButton, "Resend")) },
    "Contact form" to { col(w(TextField, "Name"), w(TextField, "Email"),
        w(TextField, "Message"), w(Button, "Send")) },
    "Address form" to { col(w(TextField, "Street"), w(TextField, "City"),
        row(grow(n(TextField, "State")), grow(n(TextField, "ZIP")))) },
    "Payment form" to { card(t("Payment", 20, true), w(TextField, "Card number"),
        row(grow(n(TextField, "MM/YY")), grow(n(TextField, "CVC"))), w(Button, "Pay")) },
    "Profile header" to { col(pic(96, 96, 48), t("Your name", 22, true), t("Short bio"))
        .copy(centered = true) },
    "User row" to { person("Alex Morgan", "Online") },
    "Contact list" to { col(person("Sam", "Designer"), n(Divider), person("Ria", "Developer"),
        n(Divider), person("Lee", "Manager")) },
    "Comment" to { card(person("Sam", "2 hours ago"), t("This looks great.")) },
    "Social post" to { card(person("Ria", "Today"), pic(180), t("A new update."),
        row(n(TextButton, "Like"), n(TextButton, "Comment"), n(TextButton, "Share"))) },
    "Chat input" to { row(grow(n(FilledTextField, "Message")), n(Button, "Send")) },
    "Notification" to { card(t("New message", bold = true), t("You have 1 unread message."),
        type = OutlinedCard) },
    "Alert banner" to { card(t("Connection lost", bold = true),
        row(n(TextButton, "Retry"), n(TextButton, "Dismiss"))) },
    "Confirm dialog card" to { card(t("Delete item?", 20, true), t("This cannot be undone."),
        row(grow(n(OutlinedButton, "Cancel")), grow(n(Button, "Delete"))), type = ElevatedCard) },
    "Empty state" to { col(pic(120, 120, 60), t("Nothing here yet", 20, true),
        n(FilledTonalButton, "Add item")).copy(centered = true) },
    "Loading state" to { col(n(CircularProgressIndicator), t("Loading")).copy(centered = true) },
    "Error state" to { col(t("Something went wrong", 20, true), n(OutlinedButton, "Try again"))
        .copy(centered = true) },
    "Stat cards" to { row(stat("128", "Orders"), stat("42", "Users")) },
    "Progress card" to { card(t("Weekly goal", bold = true), w(LinearProgressIndicator),
        t("Half way there", 13)) },
    "Product card" to { card(pic(160), t("Product name", 18, true), t("Price"),
        w(Button, "Add to cart"), type = ElevatedCard) },
    "Cart item" to { card(row(pic(64, 64, 8), grow(col(t("Item"), t("Qty 1", 13))),
        n(TextButton, "Remove"))) },
    "Order summary" to { card(row(grow(t("Subtotal")), t("0.00")),
        row(grow(t("Delivery")), t("0.00")), n(Divider),
        row(grow(t("Total", bold = true)), t("0.00", bold = true)), w(Button, "Checkout")) },
    "Pricing plan" to { card(t("Pro", 22, true), t("Price per month"), t("All features"),
        w(Button, "Choose plan"), type = OutlinedCard) },
    "Article card" to { card(pic(140), t("Headline", 20, true), t("A short summary."),
        n(TextButton, "Read more")) },
    "Event card" to { card(t("Team meeting", 18, true), t("Date and time"),
        row(n(Button, "Join"), n(OutlinedButton, "Later"))) },
    "Media player" to { card(pic(200), t("Track title", bold = true), w(Slider),
        row(n(TextButton, "Previous"), n(Button, "Play"), n(TextButton, "Next"))) },
    "File row" to { card(t("report.pdf", bold = true), w(LinearProgressIndicator),
        n(TextButton, "Cancel upload"), type = OutlinedCard) },
    "Switch settings" to { card(option("Notifications", Switch), option("Dark mode", Switch),
        option("Sync", Switch)) },
    "Checklist" to { card(option("First task", Checkbox), option("Second task", Checkbox),
        option("Third task", Checkbox)) },
    "Radio question" to { card(t("Choose one", bold = true), option("Option A", RadioButton),
        option("Option B", RadioButton)) },
    "Filter chips" to { row(n(FilterChip, "All"), n(FilterChip, "New"), n(FilterChip, "Saved")) },
    "Rating" to { card(t("How was it?", bold = true), w(Slider), w(Button, "Submit rating")) },
    "Bottom actions" to { row(grow(n(OutlinedButton, "Back")), grow(n(Button, "Next"))) },
    "Bottom navigation" to { row(grow(n(TextButton, "Home")), grow(n(TextButton, "Search")),
        grow(n(TextButton, "Profile"))) },
    "Floating action corner" to { UiNode(Box, centered = false, modifiers = listOf(wide),
        children = listOf(n(ExtendedFloatingActionButton, "+ New"))) }
)
