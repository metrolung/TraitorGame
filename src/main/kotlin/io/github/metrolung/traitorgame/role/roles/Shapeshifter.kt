package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.ShapeshifterTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

class Shapeshifter : Traitor {

    override fun getDefaultTraits(): List<(SessionPlayer?) -> Trait>
        = super.getDefaultTraits() + { ShapeshifterTrait() }

    override val settings: Role.Settings get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = TraitorGamePlugin.key("shapeshifter"),
            name = "Shapeshifter",
            roleColor = Colors.TRAITOR_RED,
            alignment = RoleAlignment.TRAITOR,
            itemProvider = ItemBuilder(Material.PARROT_SPAWN_EGG),
            descriptionProvider = { "Shapeshift into other players and backstab their friends. Careful not to fool your team!" },
            provider = { Shapeshifter() }
        )
    }
}