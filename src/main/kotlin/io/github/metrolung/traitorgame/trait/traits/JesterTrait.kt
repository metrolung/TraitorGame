package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.EndGameReason
import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.Session
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Jester
import io.github.metrolung.traitorgame.ticksAsText
import io.github.metrolung.traitorgame.trait.RoleTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID
import kotlin.math.min

data class JesterTrait(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : RoleTrait {
    override val settings: Trait.Settings
        get() = SETTINGS
    override val roleSettings: Role.Settings
        get() = Jester.SETTINGS

    var punishmentIncrease: Int by data.fieldNotNull(key("punishment_increase"), PersistentDataType.INTEGER) { 0 }
    var punishmentTime: Int by data.fieldNotNull(key("punishment_time"), PersistentDataType.INTEGER) { 0 }
    var ineligibleToWin: Boolean by data.fieldNotNull(key("ineligible_to_win"), PersistentDataType.BOOLEAN) { false }

    var section by data.field(key("section"), Section.RefDataType(player.session.actionBarManager))

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        section = event.session.actionBarManager.newSection(JesterSection(this))
        section?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        section?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }

    override fun getWinCondition(sessionPlayer: SessionPlayer): Trait.WinCondition {
        if (ineligibleToWin) {
            return Trait.WinCondition.Unable
        }

        if (punishmentTime > 0) {
            return Trait.WinCondition.Unable
        }

        return super.getWinCondition(sessionPlayer)
    }

    override fun onDealDamage(event: TraitEvent.DamageEvent.Direct) {
        if (event.victimPlayer != null) {
            punish()

            if (event.isKilling && !event.victimPlayer.role.settings.alignment.isEvil) {
                ineligibleToWin = true
                event.player.entity.sendMessage("You just killed someone. You can no longer win.".colored(settings.traitColor))
            }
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

    override fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) {
        if (ineligibleToWin || punishmentTime > 0) {
            return
        }

        if (!event.isKilling) {
            return
        }

        if (event.attackingPlayer == null) {
            return
        }

        if (event.attackingPlayer.role.settings.alignment.isEvil) {
            return
        }

        event.session.tryToEndSession(EndGameReason.JesterWin(event.player))
    }

    class JesterSection(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(
            trait: JesterTrait
        ): this(MutableDataContainer().apply {
            this[playerKey(trait.player.session)] = trait.player
            this[traitKey(trait.player)] = trait
        })

        override val settings: PersistentProvider.Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider { manager ->
            val player = data[playerKey(manager.session)] ?: return@MessageProvider null
            val jesterTrait = data[traitKey(player)] as? JesterTrait ?: return@MessageProvider null

            if (jesterTrait.ineligibleToWin) {
                return@MessageProvider "Ineligible to win".colored(JesterTrait.SETTINGS.traitColor)
            }

            if (jesterTrait.punishmentTime <= 0) {
                return@MessageProvider null
            }

            return@MessageProvider "Don't die for the next ${ticksAsText(jesterTrait.punishmentTime)}".colored(JesterTrait.SETTINGS.traitColor)
        }

        companion object {
            fun playerKey(session: Session) = PersistentDataKey.of(key("player"), SessionPlayer.RefDataType(session))
            fun traitKey(player: SessionPlayer) = PersistentDataKey.of(key("trait"), Trait.RefDataType(player))

            val SETTINGS = PersistentProvider.Settings(
                key = key("jester_section"),
                provider = ::JesterSection
            )
        }
    }

    companion object {
        val SETTINGS = Trait.Settings(
            key = key("jester"),
            name = "Jester",
            traitColor = Jester.SETTINGS.roleColor,
            itemProvider = ItemBuilder(Material.EMERALD),
            descriptionProvider = { "Win by having a passive player kill you. Do not be hostile, else you will be punished." },
            provider = ::JesterTrait
        )
    }
}