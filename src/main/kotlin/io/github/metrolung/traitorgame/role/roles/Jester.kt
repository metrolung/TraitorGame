package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.traits.JesterTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

data class Jester(
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Neutral {
    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + JesterTrait.SETTINGS.provider

    override val settings: Role.Settings get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("jester"),
            name = "Jester",
            roleColor = Colors.JESTER_PEACH,
            alignment = RoleAlignment.EVIL_NEUTRAL,
            itemProvider = ItemBuilder(Material.CROSSBOW),
            descriptionProvider = { "Trick a passive player into killing you without attacking them." },
            provider = ::Jester
        )
    }
}