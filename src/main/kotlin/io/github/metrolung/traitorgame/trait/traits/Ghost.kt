package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class Ghost(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun canVote(sessionPlayer: SessionPlayer): Boolean {
        return false
    }

    companion object {
        val SETTINGS = Trait.Settings(
            key = key("ghost"),
            name = "Ghost",
            isVisible = false,
            traitColor = Colors.LIGHT_GRAY,
            itemProvider = ItemBuilder(Material.WIND_CHARGE),
            descriptionProvider = { "You are dead. RIP." },
            provider = ::Ghost
        )
    }
}