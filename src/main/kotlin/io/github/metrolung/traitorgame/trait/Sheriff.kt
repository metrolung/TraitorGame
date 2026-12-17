package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.item.ItemBuilder

class Sheriff : Trait {
    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(SHERIFF_CROSSBOW)
            player.entity.give(ItemStack.of(Material.ARROW).apply { amount = 32 })
        }
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SHERIFF_CROSSBOW: ItemStack
            get() = ItemStack.of(Material.CROSSBOW).apply {
                this.editMeta { meta ->
                    meta.addEnchant(Enchantment.QUICK_CHARGE, 2, true)
                }
            }

        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("sheriff"),
            name = "Sheriff",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.CROSSBOW),
            descriptionProvider = { "You get a gun." },
            provider = { Sheriff() }
        )
    }
}