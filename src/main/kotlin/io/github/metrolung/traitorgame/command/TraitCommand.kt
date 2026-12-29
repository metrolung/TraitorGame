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
            namespacedKeyArgument("trait", optional = true) {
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

    /*

                    .then(Commands.argument("role", ArgumentTypes.namespacedKey())
                        .suggests { _, builder ->
                            for (key in Registries.roleRegistry.registered.values) {
                                builder.suggest(key.value.key.toString())
                            }
                            builder.buildFuture()
                        }

     */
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
