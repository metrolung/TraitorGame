package io.github.metrolung.traitorgame.role.roles

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder

interface Survivor : Role {
    override val settings: Role.Settings
        get() = SETTINGS

    companion object {
        @JvmField
        val SETTINGS: Role.Settings = Role.Settings(
            key = key("survivor"),
            name = "Survivor",
            roleColor = Colors.SURVIVOR_TEAL,
            alignment = RoleAlignment.SURVIVOR,
            itemProvider = ItemBuilder(Material.DIAMOND),
            descriptionProvider = { "Defeat the Ender Dragon and don't die!" },
            provider = Survivor::invoke
        )

        operator fun invoke(data: MutableDataContainer, player: SessionPlayer): Survivor {
            return object : Survivor {
                override val data: MutableDataContainer = data
                override val player: SessionPlayer = player
            }
        }
    }
}