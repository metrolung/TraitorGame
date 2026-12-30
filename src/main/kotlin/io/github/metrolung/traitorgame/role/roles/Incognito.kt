package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.traits.IncognitoTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

data class Incognito(
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Traitor {

    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + IncognitoTrait.SETTINGS.provider

    override val settings: Role.Settings get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("incognito"),
            name = "Incognito",
            roleColor = Colors.TRAITOR_RED,
            alignment = RoleAlignment.TRAITOR,
            itemProvider = ItemBuilder(Material.PARROT_SPAWN_EGG),
            descriptionProvider = { "Disguise as other players and backstab their friends. Careful not to fool your team!" },
            provider = ::Incognito
        )
    }
}