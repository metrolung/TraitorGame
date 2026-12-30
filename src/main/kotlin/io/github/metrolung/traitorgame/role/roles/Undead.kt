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

data class Undead(
    override val data: MutableDataContainer,
    override val player: SessionPlayer,
    val necromancer: SessionPlayer? = null
) : Neutral {
    override val settings: Role.Settings get() = SETTINGS

    override fun getDefaultTraits(): List<Trait.Provider>
        = super.getDefaultTraits() + { uniqueId, causes, data, player -> UndeadTrait(uniqueId, causes, data, player, necromancer) }

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("undead"),
            name = "Undead",
            roleColor = Colors.NECROMANCER_GREEN,
            alignment = RoleAlignment.EVIL_NEUTRAL,
            itemProvider = ItemBuilder(Material.ROTTEN_FLESH),
            descriptionProvider = { "You have been risen from the dead. Help your savior to victory!" },
            provider = ::Undead
        )
    }
}