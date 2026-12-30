package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.Log
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class NecromancerArmy(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer,
    val necromancer: SessionPlayer? = null
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        if (necromancer != null) {
            println("${event.player.name}: i am now a necromancer army!")
            event.player.data[NECROMANCER_ARMY_KEY] = necromancer.uniqueId
            println("${event.player.name}: data is now ${event.player.data}")
        } else {
            Log.logger.warn("NecromancerArmy trait has no specified necromancer!")
            println("${event.player.name}: i am a necromancer army but no necromancer :(")
        }
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        event.player.data.remove(NECROMANCER_ARMY_KEY)
    }

    companion object {
        val NECROMANCER_ARMY_KEY = PersistentDataKey.of(key("necromancer_army"), UUIDDataType)

        val SETTINGS = Trait.Settings(
            key = key("necromancer_army"),
            name = "Necromancer Army",
            isVisible = false,
            traitColor = Colors.NECROMANCER_GREEN,
            itemProvider = ItemBuilder(Material.ROTTEN_FLESH),
            descriptionProvider = { "You are a part of a necromancer's army." },
            provider = ::NecromancerArmy
        )
    }
}