package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class Forensic(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.data.addFlag(FORENSIC_FLAG_KEY)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        event.player.data.remove(FORENSIC_FLAG_KEY)
    }

    companion object {
        val FORENSIC_FLAG_KEY = PersistentDataKey.of(key("forensic_key"), PersistentDataType.BOOLEAN)

        val SETTINGS = Trait.Settings(
            key = key("forensic"),
            name = "Forensic",
            isVisible = false,
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.LIGHT_BLUE_DYE),
            descriptionProvider = { "Touching bodies does not contaminate them." },
            provider = ::Forensic
        )
    }
}