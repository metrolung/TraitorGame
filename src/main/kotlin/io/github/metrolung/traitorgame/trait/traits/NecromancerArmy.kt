package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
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

class NecromancerArmy(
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
            event.player.data[NECROMANCER_ARMY_KEY] = necromancer.uniqueId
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
            descriptionProvider = { "You may are a part of a necromancer's army." },
            provider = ::NecromancerArmy
        )
    }
}