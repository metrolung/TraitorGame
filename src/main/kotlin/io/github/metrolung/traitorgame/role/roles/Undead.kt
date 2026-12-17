package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.ShapeshifterTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.UndeadTrait
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

class Undead(val necromancer: SessionPlayer? = null) : Neutral {
    override val settings: Role.Settings get() = SETTINGS

    override fun getDefaultTraits(): List<(SessionPlayer?) -> Trait>
        = super.getDefaultTraits() + { UndeadTrait(necromancer) }

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = TraitorGamePlugin.key("undead"),
            name = "Undead",
            roleColor = Colors.NECROMANCER_GREEN,
            alignment = RoleAlignment.EVIL_NEUTRAL,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "You have been risen from the dead. Help your savior to victory!" },
            provider = { Undead() }
        )
    }
}