package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.ticksAsText
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

class Pacifist : Trait {
    /**
     * This trait discourages hostility. Currently, it gives you a 60 second debuff of being unable to win.
     */
    var punishmentIncrease = 0
    var punishmentTime = 0

    var section: Section? = null

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        section = event.plugin.actionBarManager.newSection(messageProvider = {
            if (punishmentTime <= 0) {
                return@newSection null
            }
            return@newSection "Don't die for the next ${ticksAsText(punishmentTime)}".colored(Colors.VERY_YELLOW)
        })
        section?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        section?.unwatch(event.player.uniqueId)
    }

    override fun getWinCondition(sessionPlayer: SessionPlayer): Trait.WinCondition {
        if (punishmentTime > 0) {
            return Trait.WinCondition.Unable
        }

        return super.getWinCondition(sessionPlayer)
    }

    override fun onDealDamage(event: TraitEvent.DamageEvent.Direct) {
        if (event.attackingPlayer != null) {
            punish()
        }
    }

    override fun onTick(event: TraitEvent.TickEvent) {
        if (punishmentTime > 0) {
            punishmentTime--
        }
    }

    fun punish() {
        punishmentTime = 20 * 60 + punishmentIncrease
        punishmentIncrease = min(punishmentIncrease + 20 * 5, 20 * 60 * 4)
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("pacifist"),
            name = "Pacifist",
            traitColor = Colors.JESTER_PEACH,
            itemProvider = ItemBuilder(Material.EMERALD),
            descriptionProvider = { "Don't be hostile. You will be punished." },
            provider = { Pacifist() }
        )
    }
}