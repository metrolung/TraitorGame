package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.Intel
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder


interface Traitor : Role {
    override val settings: Role.Settings
        get() = SETTINGS

    override fun getDefaultTraits(): List<(SessionPlayer?) -> Trait>
        = super.getDefaultTraits() + { Intel() }

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = TraitorGamePlugin.key("traitor"),
            name = "Traitor",
            roleColor = Colors.TRAITOR_RED,
            alignment = RoleAlignment.TRAITOR,
            itemProvider = ItemBuilder(Material.REDSTONE),
            descriptionProvider = { "Kill all the survivors and win with your team." },
            provider = { Traitor() }
        )
    }
}

fun Traitor() = object : Traitor {}