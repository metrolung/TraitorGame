package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.ConfigurableRegistry
import io.github.metrolung.traitorgame.Registries
import io.github.metrolung.traitorgame.Session
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.data.KeyDataType
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.data.SetDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.TextComponent
import org.bukkit.NamespacedKey
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemProvider
import java.util.UUID

interface Trait {
    val uniqueId: UUID
    val causes: MutableSet<TraitCause>
    val data: MutableDataContainer
    val player: SessionPlayer

    fun getAuxiliaryTraits(): List<Provider> = listOf()

    fun getWinCondition(sessionPlayer: SessionPlayer) = WinCondition.Default
    fun canBeGivenTo(sessionPlayer: SessionPlayer, cause: TraitCause) = true

    fun canVote(sessionPlayer: SessionPlayer): Boolean = true
    fun canBeVoted(sessionPlayer: SessionPlayer): Boolean = true

    enum class WinCondition {
        // You will win alongside the winning team
        Passive,

        // You will win with your role as a survivor or traitor, or if neutral you will not win
        Default,

        // You may not win
        Unable;

        val isPassiveOrDefault: Boolean
            get() = this == Passive || this == Default

        val isUnableOrDefault: Boolean
            get() = this == Unable || this == Default

        val isPassive: Boolean
            get() = this == Passive

        val isDefault: Boolean
            get() = this == Default

        val isUnable: Boolean
            get() = this == Unable
    }

    // I don't particularly love this event system but it's easy. might have performance drawbacks
    fun onInteract(event: TraitEvent.InteractionEvent) = Unit
    fun onItemPickup(event: TraitEvent.ItemPickup) = Unit
    fun onStopUsing(event: TraitEvent.StopUsing) = Unit
    fun onCraftItem(event: TraitEvent.CraftItem) = Unit

    fun onTraitGiven(event: TraitEvent.GivenEvent) = Unit
    fun onTraitTaken(event: TraitEvent.TakenEvent) = Unit
    fun onDeinit(event: TraitEvent.DeinitEvent) = Unit

    fun onMeetingStarted(event: TraitEvent.MeetingStartedEvent) = Unit
    fun onMeetingEnded(event: TraitEvent.MeetingEndedEvent) = Unit

    fun onJoinServer(event: TraitEvent.JoinServerEvent) = Unit
    fun onQuitServer(event: TraitEvent.QuitServerEvent) = Unit

    fun onAnyDamageDealt(event: TraitEvent.DamageEvent.Indirect) = Unit
    fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) = Unit
    fun onDealDamage(event: TraitEvent.DamageEvent.Direct) = Unit

    fun onTick(event: TraitEvent.TickEvent) {}

    val settings: Settings



//    class Event(
//        val session: Session,
//        val player: SessionPlayer,
//        var isHandled: Boolean = false,
//        var isCancelled: Boolean = false,
//        var willAnimate: Boolean = false,
//    ) {
//        fun handleAndCancel(doAnimation: Boolean = false) {
//            this.isHandled = true
//            this.isCancelled = true
//            this.willAnimate = doAnimation
//        }
//
//        fun handle(doAnimation: Boolean = false) {
//            this.isHandled = true
//            this.willAnimate = doAnimation
//        }
//    }

    data class Settings(
        val key: NamespacedKey,
        val priority: Double = 0.0,
        val name: String,
        val isVisible: Boolean = true,
        val activeWhileDead: Boolean = false,
        val canWinWhileDead: Boolean = false,
        val traitColor: Int,
        val stylized: TextComponent = name.colored(traitColor),
        val itemProvider: ItemProvider,
        val descriptionProvider: () -> String,
        val provider: Provider,
    ) {
        fun register(configurableItemRegistry: ConfigurableRegistry<Settings> = Registries.traitRegistry) {
            configurableItemRegistry.registerConfig(this.key, this)
        }

        fun getConfig(configurableItemRegistry: ConfigurableRegistry<Settings> = Registries.traitRegistry): ConfigurationSection? {
            return configurableItemRegistry[this.key]?.configs
        }

        val configs: ConfigurationSection?
            get() = getConfig()
    }

    // if i have to add one more thing, please just move it all into a data class
    typealias Provider = (
        uniqueId: UUID,
        causes: MutableSet<TraitCause>,
        data: MutableDataContainer,
        player: SessionPlayer
    ) -> Trait


    class RefDataType(val sessionPlayer: SessionPlayer) : PersistentDataType<PersistentDataContainer, Trait> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Trait::class.java

        override fun toPrimitive(
            complex: Trait,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            pdc[uuidKey] = complex.uniqueId
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Trait {
            val uuid = primitive[uuidKey]
            return sessionPlayer.traits[uuid]!!
        }
    }

    class DataType(val sessionPlayer: SessionPlayer) : PersistentDataType<PersistentDataContainer, Trait> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
            val identifierKey = PersistentDataKey.of(key("identifier"), KeyDataType)
            val dataKey = PersistentDataKey.of(key("data"), MutableDataContainer.DataType)
            val causesKey = PersistentDataKey.of(
                key("causes"),
                SetDataType(TraitCause.DataType)
            )
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Trait::class.java

        override fun toPrimitive(
            complex: Trait,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[identifierKey] = complex.settings.key
            pdc[uuidKey] = complex.uniqueId
            pdc[causesKey] = complex.causes
            pdc[dataKey] = complex.data

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Trait {
            val identifier = primitive[identifierKey]!!
            val uuid = primitive[uuidKey]!!
            val causes = primitive[causesKey]!!
            val data = primitive[dataKey]!!

            return Registries.traitRegistry[identifier]!!.value.provider.invoke(uuid, causes.toMutableSet(), data, sessionPlayer)
        }
    }

    companion object {
        val Trait.session: Session
            get() = player.session
    }
}