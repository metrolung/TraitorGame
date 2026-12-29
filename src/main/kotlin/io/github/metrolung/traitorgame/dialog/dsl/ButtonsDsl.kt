package io.github.metrolung.traitorgame.dialog.dsl

import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import org.bukkit.command.CommandSender

class ButtonsDsl(
    var columns: Int = 1,
) {
    val buttons: List<ActionButton>
        field: MutableList<ActionButton> = mutableListOf()

    fun commandButton(label: Component, command: String, tooltip: Component? = null, width: Int? = null) {
        button(label, tooltip, width) { _, audience ->
            audience.forEachAudience { audience ->
                if (audience is CommandSender) {
                    audience.server.dispatchCommand(audience, command)
                }
            }
        }
    }

    fun button(label: Component, tooltip: Component? = null, width: Int? = null, action: DialogActionCallback) {
        val builder = ActionButton.builder(label)

        if (width != null)
            builder.width(width)

        if (tooltip != null)
            builder.tooltip(tooltip)

        val action = builder.action(DialogAction.customClick(action, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build())).build()

        buttons.add(action)
    }
}