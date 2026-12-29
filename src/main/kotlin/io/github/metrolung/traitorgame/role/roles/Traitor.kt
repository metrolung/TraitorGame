package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.traits.Intel
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder


interface Traitor : Role {
    override val settings: Role.Settings
        get() = SETTINGS

    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + Intel.SETTINGS.provider

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("traitor"),
            name = "Traitor",
            roleColor = Colors.TRAITOR_RED,
            alignment = RoleAlignment.TRAITOR,
            itemProvider = ItemBuilder(Material.REDSTONE),
            descriptionProvider = { "Kill all the survivors and win with your team." },
            provider = Traitor::invoke
        )

        @JvmStatic
        operator fun invoke(data: MutableDataContainer, player: SessionPlayer): Traitor {
            return object : Traitor {
                override val data: MutableDataContainer = data
                override val player: SessionPlayer = player
            }
        }
    }
}