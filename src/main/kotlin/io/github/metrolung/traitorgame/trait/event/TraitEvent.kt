package io.github.metrolung.traitorgame.trait.event

import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.Session
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import org.bukkit.Server
import org.bukkit.block.Block
import org.bukkit.entity.Entity
import org.bukkit.entity.Item
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.inventory.CraftingInventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.Recipe

interface TraitEvent {
    val session: Session
    val player: SessionPlayer

//    interface Handleable : TraitEvent {
//        var isHandled: Boolean
//    }
    interface Handleable : TraitEvent {
        // Short circuits future event handlers without cancelling
        var isHandled: Boolean

        fun handle() {
            this.isHandled = true
        }
    }

    interface Cancellable : Handleable {
        // Cancels the minecraft event and short circuits any future event handlers
        var isCancelled: Boolean

        fun handleAndCancel() {
            this.isCancelled = true
            this.isHandled = true
        }

        fun cancelWithoutHandling() {
            this.isCancelled = true
        }
    }
    interface Animated : TraitEvent {
        var isAnimated: Boolean
    }

    data class GivenEvent(
        override val session: Session,
        override val player: SessionPlayer
    ) : TraitEvent

    data class TakenEvent(
        override val session: Session,
        override val player: SessionPlayer
    ) : TraitEvent

    data class DeinitEvent(
        override val session: Session,
        override val player: SessionPlayer
    ) : TraitEvent

    data class TickEvent(
        override val session: Session,
        override val player: SessionPlayer,
        val tick: Int,
    ) : TraitEvent

    data class JoinServerEvent(
        override val session: Session,
        override val player: OnlineSessionPlayer,
    ) : TraitEvent

    data class QuitServerEvent(
        override val session: Session,
        override val player: OnlineSessionPlayer,
    ) : TraitEvent

    data class MeetingStartedEvent(
        override val session: Session,
        override val player: SessionPlayer,
    ) : TraitEvent

    data class MeetingEndedEvent(
        override val session: Session,
        override val player: SessionPlayer,
    ) : TraitEvent


    data class StopUsing(
        override val session: Session,
        override val player: OnlineSessionPlayer,
    ) : TraitEvent

    data class CraftItem(
        override val session: Session,
        override val player: OnlineSessionPlayer,
        val recipe: Recipe?,
        val craftingInventory: CraftingInventory,
        var resultItem: ItemStack?,
//        override var isCancelled: Boolean = false,
//        override var isHandled: Boolean = false
    ) : TraitEvent

    data class ItemPickup(
        override val session: Session,
        override val player: OnlineSessionPlayer,
        val item: Item,
        override var isCancelled: Boolean = false,
        override var isHandled: Boolean = false
    ) : TraitEvent, Cancellable

    data class InteractionEvent(
        override val session: Session,
        override val player: OnlineSessionPlayer,
        val itemStack: ItemStack?,
        val block: Block?,
        val clickedEntity: Entity?,
        val clickedPlayer: OnlineSessionPlayer?,
        override var isCancelled: Boolean = false,
        override var isHandled: Boolean = false,
        override var isAnimated: Boolean = false,
    ) : TraitEvent, Cancellable, Animated

    interface DamageEvent : TraitEvent {
        val attackingPlayer: OnlineSessionPlayer?
        val victimPlayer: OnlineSessionPlayer?
        val attackingEntity: Entity?
        val victimEntity: Entity?
        val isKilling: Boolean
        val cause: EntityDamageEvent.DamageCause
        val damageAmount: Double

        data class Direct(
            override val session: Session,
            override val player: OnlineSessionPlayer,
            override val attackingPlayer: OnlineSessionPlayer?,
            override val victimPlayer: OnlineSessionPlayer?,
            override val attackingEntity: Entity?,
            override val victimEntity: Entity?,
            override val isKilling: Boolean,
            override val cause: EntityDamageEvent.DamageCause,
            override var damageAmount: Double,
            override var isHandled: Boolean = false,
            override var isCancelled: Boolean = false,
        ) : DamageEvent, Cancellable

        data class Indirect(
            override val session: Session,
            override val player: SessionPlayer,
            override val attackingPlayer: OnlineSessionPlayer?,
            override val victimPlayer: OnlineSessionPlayer?,
            override val attackingEntity: Entity?,
            override val victimEntity: Entity?,
            override val isKilling: Boolean,
            override val cause: EntityDamageEvent.DamageCause,
            override val damageAmount: Double
        ) : DamageEvent
    }
}

val TraitEvent.plugin: TraitorGamePlugin
    get() = this.session.plugin

val TraitEvent.server: Server
    get() = this.session.server