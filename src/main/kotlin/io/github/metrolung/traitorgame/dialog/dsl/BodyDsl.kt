package io.github.metrolung.traitorgame.dialog.dsl

import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.body.DialogBody
import net.kyori.adventure.text.Component
import org.bukkit.inventory.ItemStack

class BodyDsl(
    var closeAfter: Boolean = false
) {
    val elements: List<DialogBody>
        field: MutableList<DialogBody> = mutableListOf()

    fun text(text: Component, width: Int? = null) {
        if (width == null) {
            elements.add(DialogBody.plainMessage(text))
        } else {
            elements.add(DialogBody.plainMessage(text, width))
        }
    }

    fun element(dialogBody: DialogBody) {
        elements.add(dialogBody)
    }

    fun item(item: ItemStack, configurer: ItemDsl.() -> Unit) {
        val dsl = ItemDsl(item).apply(configurer)
        val builder = DialogBody.item(dsl.item)

        dsl.width?.let { builder.width(it) }
        dsl.height?.let { builder.height(it) }

        dsl.showDecorations?.let { builder.showDecorations(it) }
        dsl.showTooltip?.let { builder.showTooltip(it) }

        builder.description(dsl.description)

        elements.add(builder.build())
    }
}