package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.EndGameReason
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.roles.Undead
import io.github.metrolung.traitorgame.sendWakeupAnimation
import io.github.metrolung.traitorgame.trait.NecromancerArmy.Companion.NECROMANCER_ARMY_KEY
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.item.ItemBuilder

class NecromancerTrait : Trait {
    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(RESURRECT)
        }
    }

    override fun getAuxiliaryTraits(): List<(SessionPlayer?) -> Trait>
        = super.getAuxiliaryTraits() + { NecromancerArmy(it) }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "resurrect") {
            event.handleAndCancel()

            val corpse = event.session.corpses[event.clickedEntity?.uniqueId] ?: return

            if (corpse.player.isAlive) {
                return
            }

            val revived = event.session.revive(corpse.player, corpse.mannequin.location)
            if (!revived) {
                return
            }

            event.session.removeCorpse(corpse.uniqueId)
            corpse.player.changeRole(Undead(event.player))
            corpse.player.entity?.sendWakeupAnimation()

            event.isAnimated = true
        }
    }



    override fun onAnyDamageDealt(event: TraitEvent.DamageEvent.Indirect) {
        if (!event.isKilling) {
            return
        }
        println("-----")
        println("not killing damage")
        if (event.victimPlayer == null) {
            return
        }
        println("killed player")
        println("victim ${event.victimPlayer?.name}")
        println("player ${event.player.name}")
        if (event.victimPlayer.data[NECROMANCER_ARMY_KEY] == event.player) {
            return
        }
        println("killed player not part of my army")
        if (event.session.players.values.any {
            println("checking ${it.name}")
            println("checking is alive: ${it.isAlive}")
            println("checking army: ${it.data[NECROMANCER_ARMY_KEY]?.name}")
            it.isAlive && it.data[NECROMANCER_ARMY_KEY]?.uniqueId != event.player.uniqueId
        }) {
            return
        }
        println("all players are part of my army")

        event.session.endSession(EndGameReason.NecromancerWin(event.player))
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val RESURRECT: ItemStack
            get() = ItemStack.of(Material.ENDER_EYE).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Resurrect"))
                this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                this.special = "resurrect"
                this.isConcealed = true
                this.traitItem = SETTINGS.key
                this.isEphemeral = true
            }

        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("necromancer"),
            name = "Necromancer",
            activeWhileDead = true,
            traitColor = Colors.NECROMANCER_GREEN,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "You can bring players back from the dead." },
            provider = { NecromancerTrait() }
        )
    }
}