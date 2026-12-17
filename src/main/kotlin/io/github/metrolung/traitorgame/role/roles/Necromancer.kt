package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.NecromancerTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

class Necromancer : Neutral {

    override fun getDefaultTraits(): List<(SessionPlayer?) -> Trait>
        = super.getDefaultTraits() + { NecromancerTrait() }

    override val settings: Role.Settings get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = TraitorGamePlugin.key("necromancer"),
            name = "Necromancer",
            roleColor = Colors.NECROMANCER_GREEN,
            alignment = RoleAlignment.EVIL_NEUTRAL,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "Rise an army of undead soldiers and be the last ones standing." },
            provider = { Necromancer() }
        )
    }
}