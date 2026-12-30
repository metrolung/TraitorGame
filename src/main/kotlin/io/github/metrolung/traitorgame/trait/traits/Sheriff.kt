package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class Sheriff(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(SHERIFF_CROSSBOW)
            player.entity.give(ItemStack.of(Material.ARROW).apply { amount = 32 })
        }
    }


    companion object {
        val SHERIFF_CROSSBOW: ItemStack
            get() = ItemStack.of(Material.CROSSBOW).apply {
                this.editMeta { meta ->
                    meta.addEnchant(Enchantment.QUICK_CHARGE, 2, true)
                }
            }

        val SETTINGS = Trait.Settings(
            key = key("sheriff"),
            name = "Sheriff",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.CROSSBOW),
            descriptionProvider = { "You get a gun." },
            provider = ::Sheriff
        )
    }
}