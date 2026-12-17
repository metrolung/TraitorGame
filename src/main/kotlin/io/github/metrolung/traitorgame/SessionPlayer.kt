package io.github.metrolung.traitorgame

import com.destroystokyo.paper.profile.PlayerProfile
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.communication.InfoPresenter
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.communication.waypoints.Tracker
import net.kyori.adventure.key.Key
import org.bukkit.Location
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.lang.ref.WeakReference
import java.util.*

interface SessionPlayer {
    val uniqueId: UUID
    val name: String
    val role: Role
    val session: Session
    val tracker: Tracker

    var returnLocation: Location?
    var canReturn: Boolean
    var isAlive: Boolean

    val data: TypedDataHolder

    val entity: Player?
    val onlineSessionPlayer: OnlineSessionPlayer?

    // TODO: replace Muted with a trait so it has better compatibility
    fun setMuted(muted: Boolean)
    fun isMuted(): Boolean

    fun traits(): Sequence<Pair<Trait, Trait.TraitCause>>
    fun giveTrait(trait: Trait, cause: Trait.TraitCause = Trait.TraitCause.Unspecified, showMessage: Boolean = true)
    fun removeTrait(trait: Trait, cause: Trait.TraitCause? = null, showMessage: Boolean = true)
    fun removeTrait(key: Key, cause: Trait.TraitCause? = null, showMessage: Boolean = true)
    fun giveRoleTraits(override: Boolean = true)
    fun changeRole(role: Role)
    fun setAppearance(sessionPlayer: SessionPlayer): Int
    fun setAppearance(skin: PlayerProfile? = null, name: String? = null, appearAs: SessionPlayer? = null): Int
    fun setAppearance(appearance: Appearance): Int
    fun removeAppearance(appearance: Int)
    fun getDefaultAppearance(): Appearance
    fun getAppearance(): Appearance
    fun getAppearance(id: Int?): Appearance
    fun updateAppearance()

    fun ifOnline(action: (sessionPlayer: OnlineSessionPlayer) -> Unit)
    fun whenOnline(action: (sessionPlayer: OnlineSessionPlayer) -> Unit)
    fun notifyOnline()
}

fun SessionPlayer(
    uniqueId: UUID,
    name: String,
    role: Role,
    session: Session,
    tracker: Tracker
): SessionPlayer = SessionPlayerImpl(
    uniqueId = uniqueId,
    name = name,
    role = role,
    session = session,
    tracker = tracker
)

private class SessionPlayerImpl(
    override val uniqueId: UUID,
    override val name: String,
    role: Role,
    override val session: Session,
    override val tracker: Tracker
) : SessionPlayer {
    private val appearances = mutableListOf<Appearance?>()

    override var role: Role = role
        private set

    override var returnLocation: Location? = null
    override var canReturn: Boolean = false
    override var isAlive: Boolean = true

    override val data = TypedDataHolder()

    override val entity: Player?
        get() = server.getPlayer(uniqueId)

    override val onlineSessionPlayer: OnlineSessionPlayer?
        get() = entity?.let { player -> OnlineSessionPlayerImpl(this, WeakReference(player)) }

    private var muted: Boolean = false

    override fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    override fun isMuted(): Boolean = muted

    private val traits = sortedSetOf<Trait>(Comparator { a, b ->
        if (a.settings.priority == b.settings.priority) {
            return@Comparator a.settings.key.compareTo(b.settings.key)
        }
        b.settings.priority.compareTo(a.settings.priority)
    })
    private val traitCauses = mutableMapOf<Trait, Trait.TraitCause>()

    override fun traits(): Sequence<Pair<Trait, Trait.TraitCause>> {
        return traits.asSequence().map { trait -> trait to (traitCauses[trait] ?: Trait.TraitCause.Unspecified) }
    }

    override fun giveTrait(
        trait: Trait,
        cause: Trait.TraitCause,
        showMessage: Boolean
    ) {
        if (!trait.canBeGivenTo(this, cause)) {
            session.plugin.slF4JLogger.warn("Trait ${trait.settings.key} could not be given to ${this.name}")
            return
        }

        val changeOccurred = traits.add(trait)

        val oldCause = traitCauses[trait]
        if (cause is Trait.TraitCause.CausedByTraits && oldCause is Trait.TraitCause.CausedByTraits) {
            oldCause.traits.addAll(cause.traits)
        } else {
            traitCauses[trait] = cause
        }

        if (!changeOccurred) {
            return
        }

        if (showMessage && trait.isVisible(this, cause)) {
            whenOnline { player ->
                InfoPresenter.showTraitAdded(player.entity, trait)
            }
        }

        trait.onTraitGiven(
            TraitEvent.GivenEvent(
                session = session,
                player = this
            )
        )

        for (auxiliaryTraitProvider in trait.getAuxiliaryTraits()) {
            giveTrait(auxiliaryTraitProvider(this), Trait.TraitCause.CausedByTraits(mutableListOf(trait)))
        }
    }

    override fun removeTrait(trait: Trait, cause: Trait.TraitCause?, showMessage: Boolean) {
        val oldCause = traitCauses[trait]
        if (oldCause != null && oldCause is Trait.TraitCause.CausedByTraits && cause is Trait.TraitCause.CausedByTraits) {
            // remove the supplied traits from the old traits
            oldCause.traits.removeAll(cause.traits)

            // if its not empty, dont remove it yet
            if (oldCause.traits.isNotEmpty()) {
                return
            }
        } else if (oldCause != cause) {
            // mismatch, dont do anything
            return
        }

        val changeOccurred = traits.remove(trait)

        if (changeOccurred) {
            return
        }

        if (showMessage && oldCause != null && trait.isVisible(this, oldCause)) {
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
            player.entity.inventory.removeAll { it?.traitItem == trait.settings.key }
        }

        for ((trait, cause) in traits().toList()) {
            removeTrait(trait, Trait.TraitCause.CausedByTraits(mutableListOf(trait)), showMessage)
        }
    }

    override fun removeTrait(key: Key, cause: Trait.TraitCause?, showMessage: Boolean) {
        for (trait in traits.filter { it.settings.key == key }) {
            removeTrait(trait, cause, showMessage)
        }
    }

    override fun giveRoleTraits(override: Boolean) {
        // TODO: move into Session if possible

        for ((trait, cause) in traits().filterTo(mutableListOf()) { (trait, cause) -> cause is Trait.TraitCause.CausedByRole }) {
            cause as Trait.TraitCause.CausedByRole
            removeTrait(trait)
        }

        for (traitProvider in role.getDefaultTraits()) {
            giveTrait(traitProvider(this), Trait.TraitCause.CausedByRole(role))
        }
    }

    override fun changeRole(role: Role) {
        if (role == this.role) {
            return
        }

        whenOnline { player ->
            InfoPresenter.showRoleChanged(player.entity, role)
        }
        this.role = role
        giveRoleTraits()
    }

    override fun setAppearance(sessionPlayer: SessionPlayer): Int {
        return this.setAppearance(sessionPlayer.getAppearance())
    }

    override fun setAppearance(skin: PlayerProfile?, name: String?, appearAs: SessionPlayer?): Int {
        val appearance = getAppearance()
        return this.setAppearance(Appearance(
            skin ?: appearance.skin,
            name ?: appearance.name,
            appearAs ?: appearance.appearAs
        ))
    }

    override fun setAppearance(appearance: Appearance): Int {
        appearances.add(appearance)

        updateAppearance()

        return appearances.lastIndex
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
            appearAs = this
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

    val queuedActionsWhenOnline: MutableList<(sessionPlayer: OnlineSessionPlayer) -> Unit> = mutableListOf()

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

        queuedActionsWhenOnline.add(action)
    }

    override fun notifyOnline() {
        val onlineSessionPlayer = onlineSessionPlayer ?: return

        for (action in queuedActionsWhenOnline) {
            action(onlineSessionPlayer)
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
    override val entity: Player
}

private class OnlineSessionPlayerImpl(val sessionPlayer: SessionPlayer, val player: WeakReference<Player>) : OnlineSessionPlayer, SessionPlayer by sessionPlayer {
    override val entity: Player
        get() = player.get() ?: error("Online session player exceeded the lifetime of the underlying player")

    override fun ifOnline(action: (sessionPlayer: OnlineSessionPlayer) -> Unit) {
        action(this)
    }

    override fun whenOnline(action: (OnlineSessionPlayer) -> Unit) {
        action(this)
    }
}

data class Appearance(val skin: PlayerProfile, val name: String, val appearAs: SessionPlayer) {
    val uniqueId: UUID
        get() = appearAs.uniqueId
}

fun SessionPlayer.getPrimaryTrait(): Trait? {
    return this.traits().find { (trait, cause) -> cause is Trait.TraitCause.Primary }?.first
}

fun SessionPlayer.canVote(): Boolean {
    return this.traits().all { (trait, cause) -> trait.canVote(this) }
}

fun SessionPlayer.getVisibleName(): String {
    return this.getAppearance().name
}

val SessionPlayer.isOnline: Boolean
    get() = this.entity != null

val SessionPlayer.plugin: TraitorGamePlugin
    get() = this.session.plugin

val SessionPlayer.server: Server
    get() = this.session.server

val OnlineSessionPlayer.isBedrock: Boolean
    get() = Geyser.api?.isBedrockPlayer(this.uniqueId) ?: false