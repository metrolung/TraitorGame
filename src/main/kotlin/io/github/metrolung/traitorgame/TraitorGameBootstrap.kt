package io.github.metrolung.traitorgame

import io.papermc.paper.plugin.bootstrap.BootstrapContext
import io.papermc.paper.plugin.bootstrap.PluginBootstrap
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import io.papermc.paper.registry.data.EnchantmentRegistryEntry
import io.papermc.paper.registry.event.RegistryEvents
import io.papermc.paper.registry.keys.EnchantmentKeys
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys
import io.papermc.paper.registry.set.RegistryKeySet
import net.minecraft.world.item.enchantment.EnchantmentHelper
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.EquipmentSlotGroup

class TraitorGameBootstrap : PluginBootstrap {
    override fun bootstrap(context: BootstrapContext) {

        context.lifecycleManager.registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY) { event ->
            val packUri = this.javaClass.getResource("/datapack")!!.toURI()

            event.registrar().discoverPack(packUri, "provided")
        }

        context.lifecycleManager.registerEventHandler(RegistryEvents.ENCHANTMENT.compose()) { event ->
            event.registry().register(
                EnchantmentKeys.create(key("inventory_binding_curse"))
            ) { b ->
                b.description("Curse of Inventory Binding".component)
                    .supportedItems(event.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_DURABILITY))
                    .anvilCost(1)
                    .maxLevel(1)
                    .weight(1)
                    .minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(1, 1))
                    .maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(3, 1))
                    .activeSlots(EquipmentSlotGroup.ANY)
            }
        }
    }

}