package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.EndGameReason
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Necromancer
import io.github.metrolung.traitorgame.role.roles.Undead
import io.github.metrolung.traitorgame.sendWakeupAnimation
import io.github.metrolung.traitorgame.trait.RoleTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.traits.NecromancerArmy.Companion.NECROMANCER_ARMY_KEY
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID
import kotlin.collections.get

data class NecromancerTrait(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : RoleTrait {
    override val settings: Trait.Settings
        get() = SETTINGS
    override val roleSettings: Role.Settings
        get() = Necromancer.SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(RESURRECT)
        }
    }

    override fun getAuxiliaryTraits(): List<Trait.Provider>
        = super.getAuxiliaryTraits() + { uniqueId, causes, data, player -> NecromancerArmy(uniqueId, causes, data, player, this.player) }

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
            corpse.player.changeRole({ data, player -> Undead(data, player, event.player) })
            corpse.player.entity?.sendWakeupAnimation()

            event.isAnimated = true
        }
    }

    override fun onAnyDamageDealt(event: TraitEvent.DamageEvent.Indirect) {
        if (!event.isKilling) {
            return
        }
        if (event.victimPlayer == null) {
            return
        }
        if (event.victimPlayer.data[NECROMANCER_ARMY_KEY] == event.player.uniqueId) {
            return
        }

        // if none alive, return
        if (event.session.players.values.none {
            it.isAlive
        }) {
            return
        }

        // if any alive's necromancers != this necromancer, return
        if (event.session.players.values.any {
            it.isAlive && it.data[NECROMANCER_ARMY_KEY] != event.player.uniqueId
        }) {
            return
        }

        event.player.entity?.sendMessage("all necromancers")

        event.session.tryToEndSession(EndGameReason.NecromancerWin(event.player))
    }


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
            key = key("necromancer"),
            name = "Necromancer",
            isVisible = false,
            activeWhileDead = true,
            traitColor = Necromancer.SETTINGS.roleColor,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "You can bring players back from the dead." },
            provider = ::NecromancerTrait
        )
    }
}