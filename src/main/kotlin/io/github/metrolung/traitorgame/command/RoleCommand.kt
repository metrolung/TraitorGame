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


fun roleCommand(plugin: TraitorGamePlugin) = commandTree("role") {
    literalArgument("of") {
        withRequirement { sender -> sender.isOp }
        entitySelectorArgumentOnePlayer("player") {
            anyExecutor { sender, arguments ->
                val player = arguments["player"] as Player
                val sessionPlayer = getSessionPlayer(plugin, player) ?: run {
                    sender.sendMessage("Player is not in an active session".colored(NamedTextColor.RED))
                    return@anyExecutor
                }
                InfoPresenter.showPlayerSummary(sender, sessionPlayer)
            }
        }
    }

    literalArgument("list") {
        anyExecutor { sender, _ ->
            InfoPresenter.showAllRoles(sender)
        }
    }

    literalArgument("set") {
        withRequirement { sender -> sender.isOp }
        entitySelectorArgumentOnePlayer("player") {
            namespacedKeyArgument("role") {
                includeSuggestions { _, builder ->
                    for (key in Registries.roleRegistry.registered.values) {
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
                    val roleKey = arguments["role"] as NamespacedKey
                    val roleSettings = Registries.roleRegistry[roleKey] ?: run {
                        sender.sendMessage("Role does not exist".colored(NamedTextColor.RED))
                        return@anyExecutor
                    }

                    sessionPlayer.changeRole(roleSettings.value.provider)
                    sender.sendMessage("Role of ${sessionPlayer.name} changed")
                }
            }

            anyExecutor { sender, arguments ->
                val player = arguments["player"] as Player
                val sessionPlayer = getSessionPlayer(plugin, player) ?: run {
                    player.sendMessage("Player is not in an active session")
                    return@anyExecutor
                }
                InfoPresenter.showPlayerSummary(sender, sessionPlayer)
            }
        }
    }

    /*

                    .then(Commands.argument("role", ArgumentTypes.namespacedKey())
                        .suggests { _, builder ->
                            for (key in Registries.roleRegistry.registered.values) {
                                builder.suggest(key.value.key.toString())
                            }
                            builder.buildFuture()
                        }

     */

    playerExecutor { player, _ ->
        val sessionPlayer = getSessionPlayer(plugin, player) ?: run {
            player.sendMessage("You are not in an active session")
            return@playerExecutor
        }
        InfoPresenter.showPlayerSummary(player, sessionPlayer)
    }
}

private fun getSessionPlayer(plugin: TraitorGamePlugin, entity: Entity): SessionPlayer? {
    return plugin.sessionManager.session?.players[entity.uniqueId]
}

//class RoleCommand(private val plugin: TraitorGamePlugin) {
//    fun create(): LiteralArgumentBuilder<CommandSourceStack> {
//        return Commands.literal("role")
//            .executes { ctx -> this.executeRole(ctx!!) }
//            .then(
//                Commands.argument("target", ArgumentTypes.player())
//                    .requires { source -> source.sender.isOp }
//                    .executes { ctx -> this.executeRoleOther(ctx) }
//            )
//    }
//
//    private fun executeRole(ctx: CommandContext<CommandSourceStack>): Int {
//        val executor = ctx.source.executor as? Player ?: run {
//            ctx.source.sender.sendPlainMessage("Executor must be player")
//            return Command.SINGLE_SUCCESS
//        }
//
//        return getRole(ctx.source, executor)
//    }
//
//    private fun executeRoleOther(ctx: CommandContext<CommandSourceStack>): Int {
//        val targetResolver = ctx.getArgument("target", PlayerSelectorArgumentResolver::class.java)
//        val target = targetResolver.resolve(ctx.source).first()
//
//        return getRole(ctx.source, target)
//    }
//
//    private fun getRole(source: CommandSourceStack, player: Player): Int {
//        val sessionPlayer: SessionPlayer = plugin.sessionManager.session?.players[player.uniqueId] ?: run {
//            source.sender.sendPlainMessage("Could not determine role of ${player.name}")
//            return Command.SINGLE_SUCCESS
//        }
//
//
//        InfoPresenter.showAllRoles(player)
//        InfoPresenter.showAllTraits(player)
//
//        InfoPresenter.showPlayerSummary(player, sessionPlayer)
//
//        return Command.SINGLE_SUCCESS
//    }
//}