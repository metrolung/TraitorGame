package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.traits.InfectorTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

data class Infector(
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Traitor {
    override val settings: Role.Settings get() = SETTINGS

    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + InfectorTrait.SETTINGS.provider

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("infector"),
            name = "Infector",
            roleColor = Colors.TRAITOR_RED,
            alignment = RoleAlignment.TRAITOR,
            itemProvider = ItemBuilder(Material.BLACK_DYE),
            descriptionProvider = { "You can infect players. Post-infected players gain immunity." },
            provider = ::Infector
        )
    }
}