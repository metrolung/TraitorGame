package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.communication.InfoPresenter
import io.github.metrolung.traitorgame.communication.waypoints.Tracker
import io.github.metrolung.traitorgame.data.ListDataType
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.data.OptionalDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Survivor
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.traits.Swabber
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.key.Key
import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.lang.ref.WeakReference
import java.util.*
import kotlin.Any
import kotlin.Boolean
import kotlin.Comparator
import kotlin.Int
import kotlin.String
import kotlin.Unit
import kotlin.error
import kotlin.jvm.optionals.getOrNull
import kotlin.let

interface SessionPlayer {
    val uniqueId: UUID
    val name: String
    val role: Role
    val session: Session
    val tracker: Tracker

    var returnLocation: Location?
    var canReturn: Boolean
    var isAlive: Boolean

    val appearances: List<Appearance?>

    val entity: Player?
    val onlineSessionPlayer: OnlineSessionPlayer?
    val queuedActions: MutableList<WhenOnlineAction?>

    val data: MutableDataContainer

    val traits: Map<UUID, Trait>

    fun traitsByPrecedence(): Sequence<Trait>
    fun giveTrait(trait: Trait.Provider, cause: TraitCause = TraitCause.Unspecified, showMessage: Boolean = true, dedupe: Boolean = true,
                  giveAuxiliaryTraits: Boolean = true, doEvent: Boolean = true): Trait


    /**
     * Removes a specific [cause] from a trait. If the trait has no remaining causes, it will be removed using [SessionPlayer.removeTrait].
     * If [showMessage] is true, and the trait is a visible trait, a message will be sent to the player.
     */
    fun removeTraitCause(id: UUID, cause: TraitCause, showMessage: Boolean = true)
    /**
     * Removes a specific [cause] from a trait. If the trait has no remaining causes, it will be removed using [SessionPlayer.removeTrait].
     * If [showMessage] is true, and the trait is a visible trait, a message will be sent to the player.
     */
    fun removeTraitCause(key: Key, cause: TraitCause, showMessage: Boolean = true)
    /**
     * Removes a specific [cause] from a trait. If the trait has no remaining causes, it will be removed using [SessionPlayer.removeTrait].
     * If [showMessage] is true, and the trait is a visible trait, a message will be sent to the player.
     */
    fun removeTraitCause(trait: Trait, cause: TraitCause, showMessage: Boolean = true)

    /**
     * Removes a trait from a player specified by the trait's [id].
     * If [showMessage] is true, and the trait is a visible trait, a message will be sent to the player.
     */
    fun removeTrait(id: UUID, showMessage: Boolean = true)
    /**
     * Removes all traits from a player that have the specified [key].
     * If [showMessage] is true, and the trait is a visible trait, a message will be sent to the player.
     */
    fun removeTrait(key: Key, showMessage: Boolean = true)
    /**
     * Removes a specified [trait] from a player.
     * If [showMessage] is true, and the trait is a visible trait, a message will be sent to the player.
     */
    fun removeTrait(trait: Trait, showMessage: Boolean = true)

    fun giveRoleTraits(doEvents: Boolean = true)
    fun changeRole(role: Role.Provider, showMessage: Boolean = true, giveRoleTraits: Boolean = true, doEvents: Boolean = true): Role
    fun setAppearance(sessionPlayer: SessionPlayer): Int
    fun setAppearance(skin: Skin? = null, name: String? = null, uuid: UUID? = null): Int
    fun setAppearance(appearance: Appearance): Int
    fun setAppearances(appearance: Iterable<Appearance?>)
    fun removeAppearance(appearance: Int)
    fun getDefaultAppearance(): Appearance
    fun getAppearance(): Appearance
    fun getAppearance(id: Int?): Appearance
    fun updateAppearance()

    fun ifOnline(action: (sessionPlayer: OnlineSessionPlayer) -> Unit)
    fun whenOnline(action: (sessionPlayer: OnlineSessionPlayer) -> Unit)
    fun notifyOnline()

    class RefDataType(val session: Session) : PersistentDataType<PersistentDataContainer, SessionPlayer> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = SessionPlayer::class.java

        override fun toPrimitive(
            complex: SessionPlayer,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            pdc[uuidKey] = complex.uniqueId
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): SessionPlayer {
            val uuid = primitive[uuidKey]
            return session.players[uuid]!!
        }
    }

    class DataType(val session: Session) : PersistentDataType<PersistentDataContainer, SessionPlayer> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
            val nameKey = PersistentDataKey.of(key("name"), PersistentDataType.STRING)
            val appearancesKey = PersistentDataKey.of(key("appearances"), ListDataType(OptionalDataType(Appearance.DataType)))
            val isAliveKey = PersistentDataKey.of(key("is_alive"), PersistentDataType.BOOLEAN)
            fun roleKey(sessionPlayer: SessionPlayer) = PersistentDataKey.of(
                key("role"),
                Role.DataType(sessionPlayer)
            )
            fun traitsKey(sessionPlayer: SessionPlayer) = PersistentDataKey.of(
                key("traits"),
                ListDataType(Trait.DataType(sessionPlayer))
            )
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = SessionPlayer::class.java

        override fun toPrimitive(
            complex: SessionPlayer,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[uuidKey] = complex.uniqueId
            pdc[nameKey] = complex.name
            pdc[appearancesKey] = complex.appearances.mapTo(mutableListOf()) { it.optional() }
            pdc[isAliveKey] = complex.isAlive
            pdc[roleKey(complex)] = complex.role
            pdc[traitsKey(complex)] = complex.traitsByPrecedence().toMutableList()

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): SessionPlayer {
            val uuid = primitive[uuidKey]!!
            val name = primitive[nameKey]!!
            val isAlive = primitive[isAliveKey]!!

            val sessionPlayer: SessionPlayer = SessionPlayerImpl(
                uniqueId = uuid,
                name = name,
                roleProvider = Survivor.SETTINGS.provider,
                session = session,
                tracker = session.waypointManager.newTracker(PersistentProvider.EntityLocation(uuid))
            )

            val role = primitive[roleKey(sessionPlayer)]!!
            val traits = primitive[traitsKey(sessionPlayer)]!!
            val appearances = primitive[appearancesKey]!!.map { it.getOrNull() }

            sessionPlayer.setAppearances(appearances)
            sessionPlayer.changeRole({ _, _ -> role }, showMessage = false, giveRoleTraits = false, doEvents = false)

            for (trait in traits) {
                for (cause in trait.causes) {
                    sessionPlayer.giveTrait(
                        trait = { _, _, _, _ -> trait },
                        cause = cause,
                        showMessage = false,
                        dedupe = false,
                        doEvent = false,
                        giveAuxiliaryTraits = false
                    )
                }
            }

            sessionPlayer.isAlive = isAlive

            return sessionPlayer
        }
    }

    companion object {
        operator fun invoke(
            uniqueId: UUID,
            name: String,
            roleProvider: Role.Provider,
            session: Session,
            tracker: Tracker
        ): SessionPlayer = SessionPlayerImpl(
            uniqueId = uniqueId,
            name = name,
            session = session,
            tracker = tracker,
            roleProvider = roleProvider,
        )
    }
}

private class SessionPlayerImpl(
    override val uniqueId: UUID,
    override val name: String,
    override val session: Session,
    override val tracker: Tracker,
    roleProvider: Role.Provider,
    traits: Iterable<Trait> = emptyList(),
    override val queuedActions: MutableList<WhenOnlineAction?> = mutableListOf(),
    override val data: MutableDataContainer = MutableDataContainer()
) : SessionPlayer {
//    override val appearances = mutableListOf<Appearance?>()
    override val appearances: List<Appearance?>
        field = mutableListOf<Appearance?>()

    override var role: Role = roleProvider(MutableDataContainer(), this)
        private set

    override var returnLocation: Location? = null
    override var canReturn: Boolean = false
    override var isAlive: Boolean = true

    override val entity: Player?
        get() = server.getPlayer(uniqueId)

    override val onlineSessionPlayer: OnlineSessionPlayer?
        get() = entity?.let { player -> OnlineSessionPlayerImpl(this, WeakReference(player)) }

//    override val data: PersistentDataContainer = session.mainWorld.persistentDataContainer.adapterContext.newPersistentDataContainer()

    override val traits: Map<UUID, Trait>
        field: MutableMap<UUID, Trait> = traits.associateByTo(mutableMapOf()) { it.uniqueId }
    private val sortedTraits = sortedSetOf<Trait>(Comparator { a, b ->
        if (a.settings.priority == b.settings.priority) {
            return@Comparator a.uniqueId.compareTo(b.uniqueId)
        }
        b.settings.priority.compareTo(a.settings.priority)
    }).apply { addAll(traits) }

    val traitBuckets = mutableMapOf<Key, MutableMap<UUID, Trait>>().apply {
        for (trait in traits) {
            this.getOrPut(trait.settings.key) { mutableMapOf() }[trait.uniqueId] = trait
        }
    }

//    private val traitCauses = mutableMapOf<UUID, MutableSet<TraitCause>>()

    override fun traitsByPrecedence(): Sequence<Trait> {
        return sortedTraits.asSequence()
    }

    override fun giveTrait(
        trait: Trait.Provider,
        cause: TraitCause,
        showMessage: Boolean,
        dedupe: Boolean,
        giveAuxiliaryTraits: Boolean,
        doEvent: Boolean
    ): Trait {
        val trait = trait(
            UUID.randomUUID(),
            mutableSetOf(),
            MutableDataContainer(),
            this
        )

        if (!trait.canBeGivenTo(this, cause)) {
            Log.logger.warn("Trait ${trait.settings.key} could not be given to ${this.name}")
            return trait
        }

        if (dedupe) {
            val bucket = traitBuckets.getOrElse(trait.settings.key) { emptyMap() }
            if (bucket.isNotEmpty()) {
                return bucket.entries.first().value
            }
        }

        val traitId = trait.uniqueId

        val alreadyHadTrait = trait.uniqueId in traits

        traits[traitId] = trait
        sortedTraits.add(trait)
        traitBuckets.getOrPut(trait.settings.key) { mutableMapOf() }[trait.uniqueId] = trait

        val causes = trait.causes
        causes.add(cause)

        if (alreadyHadTrait) {
            return trait
        }

        if (showMessage && trait.settings.isVisible) {
            whenOnline { player ->
                InfoPresenter.showTraitAdded(player.entity, trait)
            }
        }

        if (doEvent) {
            trait.onTraitGiven(
                TraitEvent.GivenEvent(
                    session = session,
                    player = this
                )
            )
        }

        if (giveAuxiliaryTraits) {
            for (auxiliaryTraitProvider in trait.getAuxiliaryTraits()) {
                giveTrait(auxiliaryTraitProvider, TraitCause.CausedByTrait(trait.uniqueId), doEvent = doEvent)
            }
        }

        return trait
    }



    override fun removeTraitCause(id: UUID, cause: TraitCause, showMessage: Boolean) {
        if (id !in traits) {
            return
        }

        val trait = traits[id]!!

        val causes = trait.causes
        causes.remove(cause)

        if (causes.isEmpty()) {
            removeTrait(trait, showMessage)
        }
    }

    override fun removeTraitCause(trait: Trait, cause: TraitCause, showMessage: Boolean) {
        this.removeTraitCause(trait.uniqueId, cause, showMessage)
    }

    override fun removeTraitCause(key: Key, cause: TraitCause, showMessage: Boolean) {
        val bucket = traitBuckets[key] ?: return
        for (id in bucket.keys.toList()) {
            this.removeTraitCause(id, cause, showMessage)
        }
    }

    override fun removeTrait(id: UUID, showMessage: Boolean) {
        if (id !in traits) {
            return
        }

        val trait = traits.remove(id)!!
        sortedTraits.remove(trait)
        traitBuckets[trait.settings.key]?.remove(id)

        if (showMessage && trait.settings.isVisible) {
            whenOnline { player ->
                InfoPresenter.showTraitRemoved(player.entity, trait)
            }
        }

        trait.onTraitTaken(
            TraitEvent.TakenEvent(
                session = session,
                player = this
            )
        )

        whenOnline { player ->
            for ((i, item) in player.entity.inventory.withIndex()) {
                if (item?.traitItem == trait.settings.key) {
                    player.entity.inventory.setItem(i, null)
                }
            }
        }

        for (traitToRemove in traits.values.toList()) {
            removeTraitCause(traitToRemove, TraitCause.CausedByTrait(trait.uniqueId), showMessage)
        }
    }


    override fun removeTrait(trait: Trait, showMessage: Boolean) {
        this.removeTrait(trait.uniqueId, showMessage)
    }


    override fun removeTrait(key: Key, showMessage: Boolean) {
        val bucket = traitBuckets[key] ?: return
        for (id in bucket.keys.toList()) {
            this.removeTrait(id, showMessage)
        }
    }

    override fun giveRoleTraits(doEvents: Boolean) {
        // TODO: move into Session if possible

        for (trait in traits.values.toList()) {
            removeTraitCause(trait, TraitCause.CausedByRole, showMessage = false)
        }

//        for ((trait, cause) in traits().filterTo(mutableListOf()) { (trait, causes) -> causes is TraitCause.CausedByRole }) {
//            cause as TraitCause.CausedByRole
//            removeTrait(trait)
//        }

        for (traitProvider: Trait.Provider in role.getDefaultTraits()) {
            giveTrait(traitProvider, TraitCause.CausedByRole, doEvent = doEvents)
        }
    }

    override fun changeRole(
        role: Role.Provider,
        showMessage: Boolean,
        giveRoleTraits: Boolean,
        doEvents: Boolean
    ): Role {
        val role = role(MutableDataContainer(), this)

        println("change role $role")

        if (role == this.role) {
            return role
        }

        if (showMessage) {
            whenOnline { player ->
                InfoPresenter.showRoleChanged(player.entity, role)
            }
        }
        this.role = role

        if (giveRoleTraits) {
            giveRoleTraits(doEvents = doEvents)
        }

        return role
    }

    override fun setAppearance(sessionPlayer: SessionPlayer): Int {
        return this.setAppearance(sessionPlayer.getAppearance())
    }

    override fun setAppearance(skin: Skin?, name: String?, uuid: UUID?): Int {
        val appearance = getAppearance()
        return this.setAppearance(Appearance(
            skin ?: appearance.skin,
            name ?: appearance.name,
            uuid ?: appearance.uuid
        ))
    }

    override fun setAppearance(appearance: Appearance): Int {
        appearances.add(appearance)

        updateAppearance()

        return appearances.lastIndex
    }

    override fun setAppearances(appearance: Iterable<Appearance?>) {
        appearances.clear()
        appearances.addAll(appearance)
    }

    override fun removeAppearance(appearance: Int) {
        if (appearance < 0 || appearance >= appearances.size) {
            return
        }

        appearances[appearance] = null

        while (appearances.isNotEmpty() && appearances.last() == null) {
            appearances.removeLast()
        }

        updateAppearance()
    }

//
//    override fun getVisiblePlayer(): SessionPlayer {
//        return appearances.lastOrNull { it.sessionPlayer != null }?.sessionPlayer ?: this
//    }

    override fun getDefaultAppearance(): Appearance {
        return Appearance(
            skin = session.plugin.skinChanger.getDefaultSkin(this.uniqueId),
            name = name,
            uuid = this.uniqueId
        )
    }
    override fun getAppearance(): Appearance {
        return appearances.lastOrNull() ?: getDefaultAppearance()
    }

    override fun getAppearance(id: Int?): Appearance {
        if (id == null) {
            return getAppearance()
        }

        if (id < 0) {
            return getDefaultAppearance()
        }

        for (i in (0..id).reversed()) {
            if (i >= appearances.size) {
                continue
            }

            val appearance = appearances[i] ?: continue
            return appearance
        }
        return getDefaultAppearance()
    }

    override fun updateAppearance() {
        whenOnline { player ->
            session.plugin.skinChanger.setSkin(player.entity, getAppearance().skin)
        }
    }

    override fun ifOnline(action: (sessionPlayer: OnlineSessionPlayer) -> Unit) {
        val onlineSessionPlayer = onlineSessionPlayer

        if (onlineSessionPlayer != null) {
            action(onlineSessionPlayer)
        }
    }

    override fun whenOnline(action: (OnlineSessionPlayer) -> Unit) {
        val onlineSessionPlayer = onlineSessionPlayer

        if (onlineSessionPlayer != null) {
            action(onlineSessionPlayer)
            return
        }

        queuedActions.add(object : WhenOnlineAction {
            override val overrideKey: Key?
                get() = null

            override operator fun invoke(onlinePlayer: OnlineSessionPlayer) {
                action(onlinePlayer)
            }
        })
    }

    override fun notifyOnline() {
        val onlineSessionPlayer = onlineSessionPlayer ?: return

        for (action in queuedActions) {
            action?.invoke(onlineSessionPlayer)
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other !is SessionPlayer) {
            return false
        }

        return this.uniqueId == other.uniqueId
    }

    override fun hashCode(): Int {
        return this.uniqueId.hashCode()
    }
}


interface OnlineSessionPlayer : SessionPlayer {
    /**
     * This field is only safely accessible in the same tick that the [OnlineSessionPlayer] is grabbed.
     * If this class outlives that tick, please use [ifOnline] or [whenOnline] again.
     */
    override val entity: Player
}

interface WhenOnlineAction {
    val overrideKey: Key?

    fun invoke(onlinePlayer: OnlineSessionPlayer)

    data class SetGameMode(val gameMode: GameMode) : WhenOnlineAction {
        override val overrideKey: Key
            get() = key("set_gamemode")

        override operator fun invoke(onlinePlayer: OnlineSessionPlayer) {
            onlinePlayer.entity.gameMode = gameMode
        }
    }

}

private class OnlineSessionPlayerImpl(val sessionPlayer: SessionPlayer, val player: WeakReference<Player>) : OnlineSessionPlayer, SessionPlayer by sessionPlayer {
    override val entity: Player
        get() = player.get() ?: error("Online session player exceeded the lifetime of the underlying player")
}

data class Appearance(val skin: Skin, val name: String, val uuid: UUID) {
    object DataType : PersistentDataType<PersistentDataContainer, Appearance> {
        val SKIN_KEY = PersistentDataKey.of(key("skin"), Skin.DataType)
        val NAME_KEY = PersistentDataKey.of(key("name"), PersistentDataType.STRING)
        val UUID_KEY = PersistentDataKey.of(key("uuid"), UUIDDataType)

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Appearance::class.java

        override fun toPrimitive(
            complex: Appearance,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val container = context.newPersistentDataContainer()

            container.set(SKIN_KEY, complex.skin)
            container.set(NAME_KEY, complex.name)
            container.set(UUID_KEY, complex.uuid)

            return container
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Appearance {
            return Appearance(
                primitive.get(SKIN_KEY)!!,
                primitive.get(NAME_KEY)!!,
                primitive.get(UUID_KEY)!!,
            )
        }
    }
}

fun SessionPlayer.getVisiblePrimaryTrait(): Trait? {
    return this.traitsByPrecedence().find { trait -> trait.settings.isVisible && trait.causes.any { it is TraitCause.Primary } }
}

val SessionPlayer.canVote: Boolean
    get() = this.traitsByPrecedence().all { trait -> trait.canVote(this) }

fun SessionPlayer.getVisibleName(): String {
    return this.getAppearance().name
}

val SessionPlayer.canBeVoted: Boolean
    get() = traitsByPrecedence().all { trait -> trait.canBeVoted(this) }

val SessionPlayer.canWin: Boolean
    get() = traitsByPrecedence().filter { trait -> this.isAlive || trait.settings.canWinWhileDead }.none { trait -> trait.getWinCondition(this).isUnable }

val SessionPlayer.isOnline: Boolean
    get() = this.entity != null

val SessionPlayer.plugin: TraitorGamePlugin
    get() = this.session.plugin

val SessionPlayer.server: Server
    get() = this.session.server

val OnlineSessionPlayer.isBedrock: Boolean
    get() = Geyser.api?.isBedrockPlayer(this.uniqueId) ?: false