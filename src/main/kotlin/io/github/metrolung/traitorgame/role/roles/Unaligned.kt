package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.traits.UndeadTrait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

data class Unaligned(
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Neutral {
    override val settings: Role.Settings get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("unaligned"),
            name = "Unaligned",
            roleColor = Colors.MID_GRAY,
            alignment = RoleAlignment.PASSIVE_NEUTRAL,
            itemProvider = ItemBuilder(Material.STONE),
            descriptionProvider = { "You are unaligned." },
            provider = ::Unaligned
        )
    }
}