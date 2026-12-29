package io.github.metrolung.traitorgame

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import org.bukkit.Registry
import org.bukkit.enchantments.Enchantment


object TGEnchantments {
    val registry: Registry<Enchantment> = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)

    val INVENTORY_BINDING_CURSE = registry.getOrThrow(
        RegistryKey.ENCHANTMENT.typedKey(key("inventory_binding_curse"))
    )
}