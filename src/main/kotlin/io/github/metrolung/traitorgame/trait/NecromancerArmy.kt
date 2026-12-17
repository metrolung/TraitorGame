package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.ClassKey
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.EndGameReason
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

class NecromancerArmy(val necromancer: SessionPlayer? = null) : Trait {

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        if (necromancer != null) {
            event.player.data[NECROMANCER_ARMY_KEY] = necromancer
        }
    }

    override fun isVisible(sessionPlayer: SessionPlayer, cause: Trait.TraitCause): Boolean {
        return false
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        event.player.data.remove(NECROMANCER_ARMY_KEY)
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val NECROMANCER_ARMY_KEY = ClassKey<SessionPlayer>(TraitorGamePlugin.key("necromancer_army"))

        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("necromancer_army"),
            name = "Necromancer Army",
            traitColor = Colors.NECROMANCER_GREEN,
            itemProvider = ItemBuilder(Material.ROTTEN_FLESH),
            descriptionProvider = { "You may are a part of a necromancer's army." },
            provider = { NecromancerArmy() }
        )
    }
}