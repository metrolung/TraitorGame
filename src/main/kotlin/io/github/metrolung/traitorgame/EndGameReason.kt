package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.role.roles.Undead
import io.github.metrolung.traitorgame.trait.NecromancerArmy
import io.github.metrolung.traitorgame.trait.UndeadTrait
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import org.bukkit.NamespacedKey

interface EndGameReason {
    val message: String
    val winColor: Int
    val stylized: Component
        get() = message.colored(winColor)

    val winSound: Sound

    fun determineDefaultWinners(session: Session): Set<SessionPlayer>

    open class TraitorWin : EndGameReason {
        override val message: String
            get() = "Traitors win!"
        override val winColor: Int
            get() = Colors.TRAITOR_RED

        override val winSound = Sound.sound {
            it.type(NamespacedKey.minecraft("item.goat_horn.sound.2"))
            it.source(Sound.Source.AMBIENT)
        }

        override fun determineDefaultWinners(session: Session): Set<SessionPlayer> {
            return session.players.values.filterTo(mutableSetOf()) { player -> player.role.settings.alignment.isTraitor }
        }
    }

    open class NecromancerWin(val necromancer: SessionPlayer) : EndGameReason {
        override val message: String
            get() = "Necromancer win!"
        override val winColor: Int
            get() = Colors.NECROMANCER_GREEN
        override val winSound = Sound.sound {
            it.type(NamespacedKey.minecraft("item.goat_horn.sound.6"))
            it.source(Sound.Source.AMBIENT)
        }

        override fun determineDefaultWinners(session: Session): Set<SessionPlayer> {
            return session.players.values.filterTo(mutableSetOf()) {
                it.data[NecromancerArmy.NECROMANCER_ARMY_KEY]?.uniqueId == necromancer.uniqueId
            } + necromancer
        }
    }

    open class SurvivorWin : EndGameReason {
        override val message: String
            get() = "Survivors win!"
        override val winColor: Int
            get() = Colors.SURVIVOR_TEAL

        override val winSound = Sound.sound {
            it.type(NamespacedKey.minecraft("item.goat_horn.sound.1"))
            it.source(Sound.Source.AMBIENT)
        }

        override fun determineDefaultWinners(session: Session): Set<SessionPlayer> {
            return session.players.values.filterTo(mutableSetOf()) { player -> player.role.settings.alignment.isSurvivor }
        }
    }

    open class DragonDefeated : SurvivorWin() {
        override val message: String
            get() = "Dragon defeated!"
        override val winColor: Int
            get() = Colors.DRAGON_PURPLE
    }

    open class NeutralWin : EndGameReason {
        override val message: String
            get() = "Neutral win"
        override val winColor: Int
            get() = Colors.NEUTRAL_YELLOW

        override val winSound = Sound.sound {
            it.type(NamespacedKey.minecraft("item.goat_horn.sound.0"))
            it.source(Sound.Source.AMBIENT)
        }

        override fun determineDefaultWinners(session: Session): Set<SessionPlayer> = emptySet()
    }

    open class JesterWin(val sessionPlayer: SessionPlayer) : NeutralWin() {
        override val winSound: Sound
            get() = Sound.sound {
                it.type(NamespacedKey.minecraft("item.goat_horn.sound.7"))
                it.source(Sound.Source.AMBIENT)
            }

        override val message: String
            get() = "Jester win!"
        override val winColor: Int
            get() = Colors.JESTER_PEACH

        override fun determineDefaultWinners(session: Session): Set<SessionPlayer> {
            return super.determineDefaultWinners(session) + sessionPlayer
        }
    }

    open class Draw : NeutralWin() {
        override val message: String
            get() = "Draw..."
        override val winColor: Int
            get() = Colors.MID_GRAY

        override val winSound = Sound.sound {
            it.type(NamespacedKey.minecraft("item.goat_horn.sound.3"))
            it.source(Sound.Source.AMBIENT)
        }

        override fun determineDefaultWinners(session: Session): Set<SessionPlayer> = emptySet()
    }
}