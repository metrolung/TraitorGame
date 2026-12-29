package io.github.metrolung.traitorgame.dialog.dsl

import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.body.PlainMessageDialogBody
import net.kyori.adventure.text.Component
import org.bukkit.inventory.ItemStack

class ItemDsl(
    var item: ItemStack,
    var width: Int? = null,
    var height: Int? = null,
    var showDecorations: Boolean? = null,
    var showTooltip: Boolean? = null
) {
    var description: PlainMessageDialogBody? = null
        private set

    fun description(text: Component?, width: Int? = null) {
        description = if (text == null) {
            null
        } else if (width == null) {
            DialogBody.plainMessage(text)
        } else {
            DialogBody.plainMessage(text, width)
        }
    }
}