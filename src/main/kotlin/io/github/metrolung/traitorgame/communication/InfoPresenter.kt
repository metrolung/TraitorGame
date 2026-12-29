package io.github.metrolung.traitorgame.communication

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.GameResult
import io.github.metrolung.traitorgame.NAMESPACE
import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.Registries
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.dialog.DialogHelper
import io.github.metrolung.traitorgame.dialog.dsl.BodyDsl
import io.github.metrolung.traitorgame.getImperfectComponentWidth
import io.github.metrolung.traitorgame.getVisiblePrimaryTrait
import io.github.metrolung.traitorgame.onClick
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Survivor
import io.github.metrolung.traitorgame.sendTitle
import io.github.metrolung.traitorgame.textColor
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.key.Key
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.sound.SoundStop
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

// i really need to make a better name for this
object InfoPresenter {
    fun flushChat(audience: Audience) {
        audience.sendMessage("\n\n\n\n\n\n\n\n\n\n".component)
    }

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

        flushChat(player)

        sessionPlayer.entity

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
            it.append(getRoleAndAlignmentTitle(sessionPlayer.role.settings))
        })

        player.sendMessage(Component.text {
            it.append(sessionPlayer.role.settings.descriptionProvider().component)
        }.color(Colors.LIGHT_GRAY.textColor))

        var hasRoleTrait = false
        var hasTraitTrait = false

        val traitTitles = mutableListOf<Component>()

        // this could be written in a cleaner way
        for (trait in sessionPlayer.traitsByPrecedence().sortedBy { it.causes.maxBy(TraitCause::orderTier)}) {
            if (!trait.settings.isVisible) {
                continue
            }

            val cause = trait.causes.maxBy(TraitCause::orderTier)

            var title = getTraitTitle(trait.settings)

            if (cause is TraitCause.CausedByRole) {
                hasRoleTrait = true
                title = title.append("*".colored(sessionPlayer.role.settings.roleColor))
            }
            if (cause is TraitCause.CausedByTrait) {
                hasTraitTrait = true
                title = title.append("**".colored(Colors.DARK_GRAY))
            }

            traitTitles.add(title)
        }

        if (traitTitles.isNotEmpty()) {
            player.sendMessage(Component.text {
                it.append("\nTRAITS [?]".component.decorate(TextDecoration.BOLD).onClick("${NAMESPACE}:info traits"))
                it.append(Component.newline())
                it.append(
                    Component.join(JoinConfiguration.builder().separator(" - ".colored(Colors.MID_GRAY)), traitTitles)
                )
            })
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

    private fun BodyDsl.roleCard(roleSettings: Role.Settings) {
        item(roleSettings.itemProvider.get()) {
            showDecorations = false
            showTooltip = false
            width = 18
            height = 18
            val text = getRoleAndAlignmentTitle(roleSettings)
            description(text, getImperfectComponentWidth(text) + 9)
        }
    }

    private fun BodyDsl.traitCard(traitSettings: Trait.Settings) {
        item(traitSettings.itemProvider.get()) {
            showDecorations = false
            showTooltip = false
            width = 18
            height = 18
            val text = getTraitTitle(traitSettings)
            description(text, getImperfectComponentWidth(text) + 9)
        }
    }

    fun showAllRoles(audience: Audience) {
        val dialog = DialogHelper.new("Role List".component) {
            body {
                for ((_, a) in Registries.roleRegistry.registered.iterator()) {
                    roleCard(a.value)
                }
            }
        }

        dialog.show(audience)
    }

    fun showAllTraits(audience: Audience) {
        val dialog = DialogHelper.new("Trait List".component) {
            body {
                for ((_, a) in Registries.traitRegistry.registered.iterator()) {
                    traitCard(a.value)
                }
            }
        }

        dialog.show(audience)
    }

    fun showPlayerSummary(audience: Audience, player: SessionPlayer) {
        val dialog = DialogHelper.new("Player Summary".component) {
            body {
                text(getPlayerTitle(player).decorate(TextDecoration.BOLD))

                text(Component.text {
                    it.append("Role:".component)
                    it.append(Component.newline())
                    it.append(getRoleAndAlignmentTitle(player.role.settings))
                })

                text(Component.text {
                    it.append("Traits:".component)
                    it.append(Component.newline())

                    it.append(Component.join(
                        JoinConfiguration.newlines(),
                        player.traitsByPrecedence().map { trait -> getTraitTitle(trait.settings) }.asIterable()
                    ))
                })
            }
        }

        dialog.show(audience, player.uniqueId)
    }

    fun showGameSummary(audience: Audience, gameResult: GameResult) {
        val dialog = DialogHelper.new("Game Summary".component) {
            body {
                text(Component.text {
                    it.append("Winners:".colored(Colors.VERY_YELLOW))
                    it.append(Component.newline())
                    it.append(
                        Component.join(
                        JoinConfiguration.newlines(),
                        gameResult.winners.map { player -> getPlayerTitle(player) }
                    ))
                })
                text(Component.text {
                    it.append("Losers:".colored(Colors.MID_GRAY))
                    it.append(Component.newline())

                    it.append(Component.join(
                        JoinConfiguration.newlines(),
                        gameResult.losers.map { player -> getPlayerTitle(player)
                            .color(Colors.MID_GRAY.textColor)
                            .decorate(TextDecoration.ITALIC) }
                    ))
                })
            }
        }
        dialog.show(audience, gameResult)
    }

    fun showRoleSummary(audience: Audience, roleSettings: Role.Settings) {
        val dialog = DialogHelper.new("Role Summary".component) {
            body {
                roleCard(roleSettings)
                text(roleSettings.descriptionProvider().component)
            }
        }

        dialog.show(audience, roleSettings)
    }

    fun showTraitSummary(audience: Audience, traitSettings: Trait.Settings) {
        val dialog = DialogHelper.new("Trait Summary".component) {
            body {
                traitCard(traitSettings)
                text(traitSettings.descriptionProvider().component)
            }
        }

        dialog.show(audience, traitSettings)
    }



    // gets the title of the role, if the role is just Survivor, it will be their primary trait instead
    fun getRoleOrPrimaryTraitTitle(player: SessionPlayer): Component {
        var component = player.role.settings.stylized

        if (player.role is Survivor) {
            // Showing a player is a survivor is kinda boring. Show their primary trait instead.
            player.getVisiblePrimaryTrait()?.let { primaryTrait ->
                component = primaryTrait.settings.stylized
            }
        }

        return component.onClick { audience ->
            showPlayerSummary(audience, player)
        }
    }

    fun getRoleAndAlignmentTitle(roleSettings: Role.Settings): Component {
        return Component.text {
            it.append(roleSettings.stylized.hoverEvent(HoverEvent.showText("This is your role".component)))
            it.append(Component.space())
            it.append(Component.text { innerIt ->
                innerIt.append("[".component)
                innerIt.append(roleSettings.alignment.stylized)
                innerIt.append("]".component)
            }.hoverEvent(HoverEvent.showText("This is your alignment".component)))
        }.onClick { audience ->
            showRoleSummary(audience, roleSettings)
        }
    }

    fun getPlayerTitle(player: SessionPlayer): Component {
        return Component.text {
            it.append(player.name.component)
            it.append(" ... ".colored(Colors.LIGHT_GRAY))
            it.append(getRoleOrPrimaryTraitTitle(player))
        }.onClick { audience -> showPlayerSummary(audience, player) }
    }

    fun getTraitTitle(traitSettings: Trait.Settings): Component {
        return traitSettings.stylized
            .onClick { audience ->
                showTraitSummary(audience, traitSettings)
            }
            .hoverEvent(HoverEvent.showText(traitSettings.descriptionProvider().component))
    }



//    private fun getPlayerText(sessionPlayer: SessionPlayer): Component {
//        val symbol: String
//        val color: Int
//
//        if () {
//            color = Colors.VERY_YELLOW
//            symbol = CROWN
//        } else {
//            color = Colors.LIGHT_GRAY
//            symbol = ""
//        }
//
//        val primaryTrait = sessionPlayer.getPrimaryTrait()
//
//        return Component.text {
//            it.append(("$symbol ${sessionPlayer.name}").colored(color))
//            it.append(" ... ".colored(Colors.LIGHT_GRAY))
//            it.append(getRoleOrPrimaryTraitTitle(sessionPlayer))
//            if (primaryTrait != null) {
//                it.append("\n - ".colored(Colors.LIGHT_GRAY))
//                it.append(primaryTrait.settings.stylized)
//            }
//        }
//    }

    fun showEndGameMessage(audience: Audience, gameResult: GameResult) {
        flushChat(audience)

        val component = Component.text {
            it.append(Component.newline())
            it.append(gameResult.reason.stylized.decorate(TextDecoration.BOLD))

            it.append(Component.newline())
            it.append(Component.newline())

            it.append(Component.join(
                JoinConfiguration.newlines(),
                gameResult.winners.map { player -> getPlayerTitle(player) }
            ))

//            it.append(Component.newline())
//            it.append(Component.newline())
//            it.append("Losers:".colored(Colors.MID_GRAY))
//            it.append(Component.newline())
//
//            it.append(Component.join(
//                JoinConfiguration.newlines(),
//                gameResult.losers.map { player -> getPlayerTitle(player)
//                    .color(Colors.MID_GRAY.textColor)
//                    .decorate(TextDecoration.ITALIC) }
//            ))

            it.append(Component.newline())

            it.append(Component.newline())

            it.append("[ Show Summary ]".colored(Colors.VERY_YELLOW).onClick { audience -> showGameSummary(audience, gameResult) })

            it.append(Component.newline())
        }

        audience.sendMessage(component)
    }

    fun showTraitAdded(audience: Audience, trait: Trait) {
        audience.sendMessage("You have gained trait ".component.append(getTraitTitle(trait.settings)))
    }

    fun showTraitRemoved(audience: Audience, trait: Trait) {
        audience.sendMessage("You have lost trait ".component.append(getTraitTitle(trait.settings)))
    }

    fun showRoleChanged(audience: Audience, role: Role) {
        audience.sendMessage("Your role has become ".component.append(getRoleAndAlignmentTitle(role.settings)))
    }
}