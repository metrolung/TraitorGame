package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Neutral
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.trait.traits.MogulTrait
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

data class Mogul(
    override val data: MutableDataContainer,
    override val player: SessionPlayer,
    val mogulMoneyGoal: Long =
        ((SETTINGS.configs?.getDouble("money-goal", 500.0) ?: 500.0) * 100).toLong()
) : Neutral {
    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + { uniqueId, causes, data, player -> MogulTrait(uniqueId, causes, data, player, mogulMoneyGoal) }

    override val settings: Role.Settings
        get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("mogul"),
            name = "Mogul",
            roleColor = Colors.NEUTRAL_YELLOW,
            alignment = RoleAlignment.PASSIVE_NEUTRAL,
            itemProvider = ItemBuilder(Material.GOLD_INGOT),
            descriptionProvider = { "Mogul description" },
            provider = ::Mogul
        )
    }
}
