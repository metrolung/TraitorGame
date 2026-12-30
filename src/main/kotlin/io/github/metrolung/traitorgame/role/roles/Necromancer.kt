package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.traits.NecromancerTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

data class Necromancer(
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Neutral {

    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + NecromancerTrait.SETTINGS.provider

    override val settings: Role.Settings get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("necromancer"),
            name = "Necromancer",
            roleColor = Colors.NECROMANCER_GREEN,
            alignment = RoleAlignment.EVIL_NEUTRAL,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "Rise an army of undead soldiers and be the last ones standing." },
            provider = ::Necromancer
        )
    }
}