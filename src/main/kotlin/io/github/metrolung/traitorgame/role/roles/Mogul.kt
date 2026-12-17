package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.MogulTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

class Mogul(
    val mogulMoneyGoal: Long = ((MogulTrait.SETTINGS.configs?.getDouble("money-goal") ?: 500.0) * 100).toLong()
) : Neutral {
    override fun getDefaultTraits(): List<(SessionPlayer?) -> Trait>
        = super.getDefaultTraits() + { MogulTrait(mogulMoneyGoal) }

    override val settings: Role.Settings
        get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = TraitorGamePlugin.key("mogul"),
            name = "Mogul",
            roleColor = Colors.NEUTRAL_YELLOW,
            alignment = RoleAlignment.PASSIVE_NEUTRAL,
            itemProvider = ItemBuilder(Material.GOLD_INGOT),
            descriptionProvider = { "Mogul description" },
            provider = { Mogul() }
        )
    }
}
