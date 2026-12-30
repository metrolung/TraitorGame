package io.github.metrolung.traitorgame.command

import dev.jorel.commandapi.arguments.Argument
import dev.jorel.commandapi.kotlindsl.anyExecutor
import dev.jorel.commandapi.kotlindsl.commandTree
import dev.jorel.commandapi.kotlindsl.entitySelectorArgumentManyPlayers
import dev.jorel.commandapi.kotlindsl.greedyStringArgument
import dev.jorel.commandapi.kotlindsl.literalArgument
import dev.jorel.commandapi.kotlindsl.stringArgument
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.MiniMessage
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.textColor
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.NamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.entity.Player


fun informCommand(plugin: TraitorGamePlugin) = commandTree("inform") {
    withRequirement { sender -> sender.isOp }

    literalArgument("role") {
        roleKeyArgument("role") {
            informFinalArgument(plugin)
        }
    }
    literalArgument("trait") {
        traitKeyArgument("trait") {
            informFinalArgument(plugin)
        }
    }
    literalArgument("player") {
        entitySelectorArgumentManyPlayers("players") {
            informFinalArgument(plugin)
        }
    }
    literalArgument("all") {
        informFinalArgument(plugin, informAll = true)
    }
    literalArgument("alignment") {
        stringArgument("alignment") {
            includeSuggestions { _, builder ->
                builder.suggest("traitor")
                builder.suggest("survivor")
                builder.suggest("evil_neutral")
                builder.suggest("passive_neutral")
                builder.suggest("evil")
                builder.suggest("neutral")
                builder.suggest("passive")
                builder.buildFuture()
            }
            informFinalArgument(plugin)
        }
    }
}

private fun Argument<*>.informFinalArgument(plugin: TraitorGamePlugin, informAll: Boolean = false) {
    greedyStringArgument("message") {
        anyExecutor { sender, arguments ->
            val session = plugin.sessionManager.session
            val selectedPlayers = mutableListOf<Audience>()

            if (informAll) {
                selectedPlayers.addAll(sender.server.onlinePlayers)
            }

            (arguments["role"] as? NamespacedKey)?.let { roleKey ->
                session ?: return@let
                selectedPlayers.addAll(session.players.values.mapNotNull {
                    if (it.role.settings.key == roleKey)
                        it.role.player.entity
                    else null
                })
            }

            (arguments["trait"] as? NamespacedKey)?.let { traitKey ->
                session ?: return@let
                selectedPlayers.addAll(session.players.values.mapNotNull {
                    if (it.traits.values.any { trait -> trait.settings.key == traitKey })
                        it.role.player.entity
                    else null
                })
            }

            (arguments["players"] as? Iterable<*>)?.let { players ->
                selectedPlayers.addAll(players.filterIsInstance<Audience>())
            }

            (arguments["alignment"] as? String)?.let { alignment ->
                session ?: return@let

                val predicate: (Role) -> Boolean = when (alignment) {
                    "traitor" -> ({ it.settings.alignment.isTraitor })
                    "survivor" -> ({ it.settings.alignment.isSurvivor })
                    "evil_neutral" -> ({ it.settings.alignment.isEvilNeutral })
                    "passive_neutral" -> ({ it.settings.alignment.isPassiveNeutral })
                    "evil" -> ({ it.settings.alignment.isEvil })
                    "neutral" -> ({ it.settings.alignment.isNeutral })
                    "passive" -> ({ it.settings.alignment.isPassive })
                    else -> return@let
                }

                selectedPlayers.addAll(session.players.values.mapNotNull {
                    if (predicate(it.role))
                        it.role.player.entity
                    else null
                })
            }

            if (selectedPlayers.isEmpty()) {
                sender.sendMessage("Selection was empty")
            } else {
                val informMessage = MiniMessage.deserialize(arguments["message"] as String)

                val audience = Audience.audience(selectedPlayers)

                sender.sendMessage("You sent: ".component.append(informMessage))
                audience.sendMessage(Component.text {
                    it.append("[".colored(Colors.MID_GRAY).decorate(TextDecoration.BOLD))
                    it.append("!".colored(Colors.VERY_YELLOW).decorate(TextDecoration.BOLD))
                    it.append("] ".colored(Colors.MID_GRAY).decorate(TextDecoration.BOLD))
                    it.append(informMessage.color(Colors.VERY_YELLOW.textColor))
                })
            }
        }
    }
}