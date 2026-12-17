package io.github.metrolung.traitorgame.communication

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.GameResult
import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.RoleRegistry
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitRegistry
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.dialog.DialogManager
import io.github.metrolung.traitorgame.dialog.dsl.BodyDsl
import io.github.metrolung.traitorgame.getImperfectComponentWidth
import io.github.metrolung.traitorgame.getPrimaryTrait
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Survivor
import io.github.metrolung.traitorgame.sendTitle
import io.github.metrolung.traitorgame.textColor
import io.github.metrolung.traitorgame.trait.Trait
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.key.Key
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.sound.SoundStop
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

// i really need to make a better name for this
object InfoPresenter {
    private const val CROWN = "\uD83D\uDC51"
    private const val SKULL = "☠"

    fun playSuspense(player: Player) {
        player.sendTitle(
            "".component,
            "You are...".component,
            fadeIn = 0.0,
            stay = 10.0,
            fadeOut = 0.0
        )

        val sound = Sound.sound {
            it.source(Sound.Source.AMBIENT)
            it.volume(0.8f)
            it.type(NamespacedKey.minecraft("ambient.soul_sand_valley.mood"))
        }

        player.playSound(sound)
    }

    fun playRolePresentation(sessionPlayer: OnlineSessionPlayer) {
        val player = sessionPlayer.entity

        player.sendTitle(
            getRoleOrPrimaryTraitTitle(sessionPlayer).decorate(TextDecoration.BOLD),
            Component.text("Shh!").decorate(TextDecoration.ITALIC).color(Colors.MID_GRAY.textColor),
            fadeIn = 0.0,
            stay = 2.0,
            fadeOut = 1.0
        )

        player.addPotionEffect(PotionEffect(PotionEffectType.BLINDNESS, 60, 1, false, false, false))

        player.stopSound(SoundStop.named(Key.key("minecraft:ambient.soul_sand_valley.mood")))

        player.playSound(Sound.sound {
            it.source(Sound.Source.PLAYER)
            it.type(Key.key("minecraft:entity.evoker.prepare_summon"))
        })

        player.sendMessage("")

        player.sendMessage(Component.text {
            it.append("You are: ".component.decorate(TextDecoration.BOLD))
            it.append(getRoleAndAlignmentTitle(sessionPlayer.role))
        })

        player.sendMessage(Component.text {
            it.append(sessionPlayer.role.settings.descriptionProvider().component)
        }.color(Colors.LIGHT_GRAY.textColor))

        var hasShownTraits = false
        var hasRoleTrait = false
        var hasTraitTrait = false
        for ((trait, cause) in sessionPlayer.traits()) {
            if (!trait.isVisible(sessionPlayer, cause)) {
                continue
            }

            if (!hasShownTraits) {
                hasShownTraits = true
                player.sendMessage("\nTRAITS [?]".component.decorate(TextDecoration.BOLD).clickEvent(ClickEvent.runCommand("${TraitorGamePlugin.NAMESPACE}:info traits")))
            }

            player.sendMessage(Component.text {
                it.append(trait.settings.stylized)
                if (cause is Trait.TraitCause.CausedByRole) {
                    hasRoleTrait = true
                    it.append("*".colored(sessionPlayer.role.settings.roleColor))
                }
                if (cause is Trait.TraitCause.CausedByTraits) {
                    hasTraitTrait = true
                    it.append("**".colored(Colors.DARK_GRAY))
                }
            }.append(Component.text {
                it.append(" — ".component)
                it.append(trait.settings.descriptionProvider().component)
            }.color(Colors.LIGHT_GRAY.textColor)))
        }

        player.sendMessage("")

        if (hasRoleTrait) {
            player.sendMessage("* given by your role".colored(sessionPlayer.role.settings.roleColor).decorate(TextDecoration.ITALIC))
        }

        if (hasTraitTrait) {
            player.sendMessage("** given by another trait".colored(Colors.DARK_GRAY).decorate(TextDecoration.ITALIC))
        }

        if (hasRoleTrait || hasTraitTrait) {
            player.sendMessage("")
        }
    }

    private fun BodyDsl.roleCard(role: Role) {
        item(role.settings.itemProvider.get()) {
            showDecorations = false
            showTooltip = false
            width = 18
            height = 18
            val text = getRoleAndAlignmentTitle(role)
            description(text, getImperfectComponentWidth(text) + 9)
        }
    }

    private fun BodyDsl.traitCard(trait: Trait) {
        item(trait.settings.itemProvider.get()) {
            showDecorations = false
            showTooltip = false
            width = 18
            height = 18
            val text = getTraitTitle(trait)
            description(text, getImperfectComponentWidth(text) + 9)
        }
    }

    fun showAllRoles(audience: Audience) {
        val dialog = DialogManager.new("Role List".component) {
            body {
                for ((_, a) in RoleRegistry.iterator()) {
                    roleCard(a.value.provider())
                }
            }
        }

        dialog.show(audience)
    }

    fun showAllTraits(audience: Audience) {
        val dialog = DialogManager.new("Trait List".component) {
            body {
                for ((_, a) in TraitRegistry.iterator()) {
                    traitCard(a.value.provider())
                }
            }
        }

        dialog.show(audience)
    }

    fun showPlayerSummary(audience: Audience, player: SessionPlayer) {
        val dialog = DialogManager.new("Player Summary".component) {
            body {
                line(player.name.component.decorate(TextDecoration.BOLD))
                roleCard(player.role)
            }
        }

        dialog.show(audience, player.uniqueId)
    }

    fun showRoleSummary(audience: Audience, role: Role) {
        val dialog = DialogManager.new("Role Summary".component) {
            body {
                roleCard(role)
                line(role.settings.descriptionProvider().component)
            }
        }

        dialog.show(audience, role)
    }

    fun showTraitSummary(audience: Audience, trait: Trait) {
        val dialog = DialogManager.new("Trait Summary".component) {
            body {
                traitCard(trait)
                line(trait.settings.descriptionProvider().component)
            }
        }

        dialog.show(audience, trait)
    }



    // gets the title of the role, if the role is just Survivor, it will be their primary trait instead
    fun getRoleOrPrimaryTraitTitle(player: SessionPlayer): Component {
        var component = player.role.settings.stylized

        if (player.role is Survivor) {
            // Showing a player is a survivor is kinda boring. Show their primary trait instead.
            player.getPrimaryTrait()?.let { primaryTrait ->
                component = primaryTrait.settings.stylized
            }
        }

        return component.clickEvent(ClickEvent.callback({ audience ->
            showPlayerSummary(audience, player)
        }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()))
    }

    fun getRoleAndAlignmentTitle(role: Role): Component {
        return Component.text {
            it.append(role.settings.stylized.hoverEvent(HoverEvent.showText("This is your role".component)))
            it.append(Component.space())
            it.append(Component.text { innerIt ->
                innerIt.append("[".component)
                innerIt.append(role.settings.alignment.stylized)
                innerIt.append("]".component)
            }.hoverEvent(HoverEvent.showText("This is your alignment".component)))
        }.clickEvent(ClickEvent.callback({ audience ->
            showRoleSummary(audience, role)
        }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()))
    }

    fun getTraitTitle(trait: Trait): Component {
        return trait.settings.stylized.clickEvent(ClickEvent.callback({ audience ->
            showTraitSummary(audience, trait)
        }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()))
    }



    private fun getPlayerText(sessionPlayer: SessionPlayer, isAlive: Boolean, isWinner: Boolean): Component {
        val symbol: String
        val color: Int
        if (isWinner && isAlive) {
            color = Colors.VERY_YELLOW
            symbol = CROWN
        } else if (isWinner) {
            color = Colors.ORANGE
            symbol = CROWN + SKULL
        } else if (isAlive) {
            color = Colors.LIGHT_GRAY
            symbol = ""
        } else {
            color = Colors.DARK_GRAY
            symbol = SKULL
        }

        val primaryTrait = sessionPlayer.getPrimaryTrait()

        return Component.text {
            it.append(("$symbol ${sessionPlayer.name}").colored(color))
            it.append(" ... ".colored(Colors.LIGHT_GRAY))
            it.append(getRoleOrPrimaryTraitTitle(sessionPlayer))
            if (primaryTrait != null) {
                it.append("\n - ".colored(Colors.LIGHT_GRAY))
                it.append(primaryTrait.settings.stylized)
            }
        }
    }

    fun showEndGameMessage(audience: Audience, gameResult: GameResult) {
        val aliveWinners = gameResult.winners.filter { it.isAlive }
        val deadWinners = gameResult.winners.filter { !it.isAlive }

        val aliveLosers = gameResult.losers.filter { it.isAlive }
        val deadLosers = gameResult.losers.filter { !it.isAlive }

        val component = Component.text {
            it.append(Component.newline())
            it.append(gameResult.reason.stylized)

            for (player in aliveWinners) {
                it.append(Component.newline())
                it.append(getPlayerText(player, isAlive = true, isWinner = true))
            }

            for (player in deadWinners) {
                it.append(Component.newline())
                it.append(getPlayerText(player, isAlive = false, isWinner = true))
            }

            it.append(Component.newline())

            for (player in aliveLosers) {
                it.append(Component.newline())
                it.append(getPlayerText(player, isAlive = true, isWinner = false))
            }

            for (player in deadLosers) {
                it.append(Component.newline())
                it.append(getPlayerText(player, isAlive = false, isWinner = false))
            }

            it.append(Component.newline())
        }

        audience.sendMessage(component)
    }

    fun showTraitAdded(audience: Audience, trait: Trait) {
        audience.sendMessage("You have gained trait ".component.append(trait.settings.stylized))
    }

    fun showTraitRemoved(audience: Audience, trait: Trait) {
        audience.sendMessage("You have lost trait ".component.append(trait.settings.stylized))
    }

    fun showRoleChanged(audience: Audience, role: Role) {
        audience.sendMessage("Your role has become ".component.append(role.settings.stylized))
    }
}