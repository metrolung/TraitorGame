package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.FoodProperties
import org.bukkit.Material
import org.bukkit.inventory.ItemRarity
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class Baker(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onCraftItem(event: TraitEvent.CraftItem) {
        when (event.resultItem?.type) {
             Material.BREAD -> {
                event.resultItem?.setData(DataComponentTypes.ITEM_NAME, "Superior Bread".component)
                event.resultItem?.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(6).saturation(7f))
                event.resultItem?.setData(DataComponentTypes.RARITY, ItemRarity.UNCOMMON)
            }
            Material.COOKIE -> {
                event.resultItem?.setData(DataComponentTypes.ITEM_NAME, "Superior Cookie".component)
                event.resultItem?.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(0.8f))
                event.resultItem?.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(3).saturation(2f))
                event.resultItem?.setData(DataComponentTypes.RARITY, ItemRarity.UNCOMMON)
            }
            Material.PUMPKIN_PIE -> {
                event.resultItem?.setData(DataComponentTypes.ITEM_NAME, "Superior Pie".component)
                event.resultItem?.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(8).saturation(11f))
                event.resultItem?.setData(DataComponentTypes.RARITY, ItemRarity.UNCOMMON)
            }
            else -> {}
        }
    }

    companion object {
        val SETTINGS = Trait.Settings(
            key = key("baker"),
            name = "Baker",
            traitColor = Colors.SURVIVOR_TEAL,
            itemProvider = ItemBuilder(Material.WHEAT),
            descriptionProvider = { "Your baked foods are significantly more nutritional." },
            provider = ::Baker
        )
    }
}