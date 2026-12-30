package io.github.metrolung.traitorgame.command

import com.destroystokyo.paper.profile.PlayerProfile
import com.mojang.brigadier.Command
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import dev.jorel.commandapi.kotlindsl.anyExecutor
import dev.jorel.commandapi.kotlindsl.commandTree
import dev.jorel.commandapi.kotlindsl.entitySelectorArgumentOnePlayer
import dev.jorel.commandapi.kotlindsl.literalArgument
import dev.jorel.commandapi.kotlindsl.namespacedKeyArgument
import dev.jorel.commandapi.kotlindsl.optionalArgument
import dev.jorel.commandapi.kotlindsl.playerExecutor
import dev.jorel.commandapi.kotlindsl.playerProfileArgument
import io.github.metrolung.traitorgame.Registries
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.InfoPresenter
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.command.brigadier.argument.ArgumentTypes
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.NamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.entity.Player


fun traitCommand(plugin: TraitorGamePlugin) = commandTree("trait") {
    literalArgument("list") {
        anyExecutor { sender, _ ->
            InfoPresenter.showAllTraits(sender)
        }
    }

    literalArgument("give") {
        withRequirement { sender -> sender.isOp }
        entitySelectorArgumentOnePlayer("player") {
            namespacedKeyArgument("trait") {
                includeSuggestions { _, builder ->
                    for (key in Registries.traitRegistry.registered.values) {
                        if (builder.remainingLowerCase in key.toString()) {
                            builder.suggest(key.value.key.toString())
                        }
                    }
                    builder.buildFuture()
                }
                anyExecutor { sender, arguments ->
                    val player = arguments["player"] as Player
                    val sessionPlayer = getSessionPlayer(plugin, player) ?: run {
                        sender.sendMessage("Player is not in an active session".colored(NamedTextColor.RED))
                        return@anyExecutor
                    }
                    val traitKey = arguments["trait"] as NamespacedKey
                    val traitSettings = Registries.traitRegistry[traitKey] ?: run {
                        sender.sendMessage("Trait does not exist".colored(NamedTextColor.RED))
                        return@anyExecutor
                    }

                    sessionPlayer.giveTrait(traitSettings.value.provider)
                    sender.sendMessage("Trait added to ${sessionPlayer.name}")
                }
            }
        }
    }

    literalArgument("clear") {
        withRequirement { sender -> sender.isOp }
        entitySelectorArgumentOnePlayer("player") {
            traitKeyArgument("trait", optional = true) {
                anyExecutor { sender, arguments ->
                    val player = arguments["player"] as Player
                    val sessionPlayer = getSessionPlayer(plugin, player) ?: run {
                        sender.sendMessage("Player is not in an active session".colored(NamedTextColor.RED))
                        return@anyExecutor
                    }
                    val traitKey = arguments["trait"] as NamespacedKey

                    sessionPlayer.removeTrait(traitKey)
                    sender.sendMessage("Trait removed from ${sessionPlayer.name}")
                }
            }

            anyExecutor { sender, arguments ->
                val player = arguments["player"] as Player
                val sessionPlayer = getSessionPlayer(plugin, player) ?: run {
                    player.sendMessage("Player is not in an active session")
                    return@anyExecutor
                }
                for (id in sessionPlayer.traits.keys.toList()) {
                    sessionPlayer.removeTrait(id)
                }
                sender.sendMessage("Traits cleared from ${sessionPlayer.name}")
            }
        }
    }

}

private fun getSessionPlayer(plugin: TraitorGamePlugin, entity: Entity): SessionPlayer? {
    return plugin.sessionManager.session?.players[entity.uniqueId]
}