package io.github.metrolung.traitorgame.dialog.dsl

import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback

class ButtonsDsl(
    var columns: Int = 1,
    internal val buttons: MutableList<ActionButton> = mutableListOf()
) {
    fun button(label: Component, tooltip: Component? = null, width: Int? = null, action: DialogActionCallback) {
        val builder = ActionButton.builder(label)

        if (width != null)
            builder.width(width)

        if (tooltip != null)
            builder.tooltip(tooltip)

        builder.action(DialogAction.customClick(action, ClickCallback.Options.builder().build()))
    }
}