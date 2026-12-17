package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.ClassKey
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

object Forensic : Trait {
    override fun isVisible(sessionPlayer: SessionPlayer, cause: Trait.TraitCause): Boolean {
        if (cause is Trait.TraitCause.CausedByTraits) {
            return false
        }
        return super.isVisible(sessionPlayer, cause)
    }

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.data.addFlag(FORENSIC_FLAG_KEY)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        event.player.data.remove(FORENSIC_FLAG_KEY)
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    val FORENSIC_FLAG_KEY = ClassKey<Boolean>(TraitorGamePlugin.key("forensic_key"))

    val SETTINGS = Trait.Settings(
        key = TraitorGamePlugin.key("forensic"),
        name = "Forensic",
        traitColor = Colors.DETECTIVE_BLUE,
        itemProvider = ItemBuilder(Material.LIGHT_BLUE_DYE),
        descriptionProvider = { "Touching bodies does not contaminate them." },
        provider = { Forensic }
    )
}