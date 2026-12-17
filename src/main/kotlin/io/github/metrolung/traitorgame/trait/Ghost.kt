package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

object Ghost : Trait {
    override fun canVote(sessionPlayer: SessionPlayer): Boolean {
        return false
    }

    override fun isVisible(sessionPlayer: SessionPlayer, cause: Trait.TraitCause): Boolean {
        return false
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    val SETTINGS = Trait.Settings(
        key = TraitorGamePlugin.key("ghost"),
        name = "Ghost",
        traitColor = Colors.LIGHT_GRAY,
        itemProvider = ItemBuilder(Material.WIND_CHARGE),
        descriptionProvider = { "You are dead. RIP." },
        provider = { Ghost }
    )
}