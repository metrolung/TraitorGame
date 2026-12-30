package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.api.VoiceChat
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.*

data class Muted(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.data.addFlag(MUTED_KEY)
        VoiceChat.setPlayerMuted(event.player.uniqueId, true)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        event.player.data.remove(MUTED_KEY)
        VoiceChat.setPlayerMuted(event.player.uniqueId, false)
    }


    companion object {
        val MUTED_KEY = PersistentDataKey.of(key("muted_key"), PersistentDataType.BOOLEAN)

        val SETTINGS = Trait.Settings(
            key = key("muted"),
            name = "Muted",
//        isVisible = false,
            traitColor = Colors.MID_GRAY,
            itemProvider = ItemBuilder(Material.LIGHT_BLUE_DYE),
            descriptionProvider = { "You may not talk." },
            provider = ::Muted
        )
    }
}