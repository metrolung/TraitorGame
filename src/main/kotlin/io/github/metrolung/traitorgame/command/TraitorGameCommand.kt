package io.github.metrolung.traitorgame.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.DoubleArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import io.github.metrolung.traitorgame.Registries
import io.github.metrolung.traitorgame.SessionSettings
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.WorldBorderHelper
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.role.roles.Survivor
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.command.brigadier.argument.ArgumentTypes
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

class TraitorGameCommand(private val plugin: TraitorGamePlugin) {
    fun create(): LiteralArgumentBuilder<CommandSourceStack> {
        return Commands.literal("traitorgame")
            .requires { source -> source.sender.isOp }
            .then(Commands.literal("start")
                .then(Commands.argument("traitorcount", IntegerArgumentType.integer(0))
                    .then(Commands.argument("passiveneutralcount", IntegerArgumentType.integer(0))
                        .then(Commands.argument("evilneutralcount", IntegerArgumentType.integer(0))
                            .executes { ctx -> this.executeStart(
                                ctx,
                                ctx.getArgument("traitorcount", Int::class.javaPrimitiveType),
                                ctx.getArgument("passiveneutralcount", Int::class.javaPrimitiveType),
                                ctx.getArgument("evilneutralcount", Int::class.javaPrimitiveType),
                            ) }
                        )
                    )
                    .then(Commands.argument("neutralcount", IntegerArgumentType.integer(0))
                        .executes { ctx ->
                            ctx.source.sender.sendPlainMessage("wrong route")
                            val neutrals = ctx.getArgument("neutralcount", Int::class.javaPrimitiveType)
                            val passiveNeutrals = (0..neutrals).random()
                            val evilNeutrals = neutrals - passiveNeutrals

                            this.executeStart(
                                ctx,
                                ctx.getArgument("traitorcount", Int::class.javaPrimitiveType),
                                passiveNeutrals,
                                evilNeutrals
                            )
                        }
                    )
                )
            )
            .then(Commands.literal("revive")
                .then(Commands.argument("target", ArgumentTypes.players())
                    .executes { ctx -> this.executeRevive(
                        ctx,
                        ctx.getArgument("target", PlayerSelectorArgumentResolver::class.java).resolve(ctx.source).asIterable(),
                        null,
                    ) }
                    .then(Commands.argument("role", ArgumentTypes.namespacedKey())
                        .suggests { _, builder ->
                            for (key in Registries.roleRegistry.registered.values) {
                                builder.suggest(key.value.key.toString())
                            }
                            builder.buildFuture()
                        }
                        .executes { ctx -> this.executeRevive(
                            ctx,
                            ctx.getArgument("target", PlayerSelectorArgumentResolver::class.java).resolve(ctx.source).asIterable(),
                            ctx.getArgument("role", NamespacedKey::class.java),
                        ) }
                    )
                )
            )
            .then(Commands.literal("save")
                .executes { ctx -> this.executeSave(ctx) }
            )
            .then(Commands.literal("load")
                .executes { ctx -> this.executeLoad(ctx) }
            )
            .then(Commands.literal("end")
                .executes { ctx -> this.executeEnd(ctx, false) }
                .then(Commands.literal("quick")
                    .executes { ctx -> this.executeEnd(ctx, true) }
                )
            )
            .then(Commands.literal("wbhelper")
                .then(Commands.argument("diameter", DoubleArgumentType.doubleArg(0.0))
                    .executes { ctx -> this.executeWbhelper(ctx, ctx.getArgument("diameter", Double::class.javaPrimitiveType)) }
                )
            )
            .then(Commands.literal("forcemeeting")
                .executes { ctx -> this.executeForceMeeting(ctx) }
            )
            .then(Commands.literal("reloadconfigs")
                .executes { ctx -> this.executeReloadConfigs(ctx) }
            )
    }

    private fun executeRevive(ctx: CommandContext<CommandSourceStack>, players: Iterable<Player>, roleKey: NamespacedKey?): Int {
        val session = plugin.sessionManager.session ?: run {
            ctx.source.sender.sendPlainMessage("No active session")
            return Command.SINGLE_SUCCESS
        }

        val survivor = Survivor.SETTINGS
        val role = roleKey?.let { Registries.roleRegistry[it]?.value } ?: survivor

        for (player in players) {
            val sessionPlayer = session.players[player.uniqueId]
            val result = if (sessionPlayer != null) {
                if (session.revive(sessionPlayer)) {
                    "Player revived"
                } else {
                    "Player already alive"
                }
            } else {
                if (session.addNewPlayer(player, role)) {
                    "Player added to session"
                } else {
                    "Player already in session"
                }
            }
            ctx.source.sender.sendMessage(result.component)
        }
        return Command.SINGLE_SUCCESS
    }

    private fun executeStart(
        ctx: CommandContext<CommandSourceStack>,
        traitorCount: Int,
        passiveNeutralCount: Int,
        evilNeutralCount: Int
    ): Int {
        val success = plugin.sessionManager.startSession(
            plugin.server,
            SessionSettings.create(
                plugin,
                traitorCount,
                passiveNeutralCount,
                evilNeutralCount,
                ctx.source.location.toBlockLocation()
            )
        )

        if (success) {
            ctx.source.sender.sendMessage("Session started")
        } else {
            ctx.source.sender.sendMessage("Session already active")
        }

        return Command.SINGLE_SUCCESS
    }

    private fun executeEnd(ctx: CommandContext<CommandSourceStack>, quick: Boolean = false): Int {
        val success = plugin.sessionManager.endSession(quick = quick)

        if (success) {
            ctx.source.sender.sendMessage("Session ended")
        } else {
            ctx.source.sender.sendMessage("No session to end")
        }

        return Command.SINGLE_SUCCESS
    }

    private fun executeSave(ctx: CommandContext<CommandSourceStack>): Int {
        val success = plugin.sessionManager.saveSession()

        if (success) {
            ctx.source.sender.sendMessage("Session saved and halted")
        } else {
            ctx.source.sender.sendMessage("No session to save")
        }

        return Command.SINGLE_SUCCESS
    }

    private fun executeLoad(ctx: CommandContext<CommandSourceStack>): Int {
        val success = plugin.sessionManager.loadSession(ctx.source.sender.server)

        if (success) {
            ctx.source.sender.sendMessage("Session loaded")
        } else {
            ctx.source.sender.sendMessage("Session already active")
        }

        return Command.SINGLE_SUCCESS
    }


    private fun executeWbhelper(ctx: CommandContext<CommandSourceStack>, diameter: Double): Int {
        val result = WorldBorderHelper.setupWorldBorderAsync(plugin, ctx.source.sender.server, ctx.source.location, diameter)

        ctx.source.sender.sendPlainMessage(result)

        return Command.SINGLE_SUCCESS
    }

    private fun executeReloadConfigs(ctx: CommandContext<CommandSourceStack>): Int {
        plugin.reloadConfig()

        return Command.SINGLE_SUCCESS
    }

    private fun executeForceMeeting(ctx: CommandContext<CommandSourceStack>): Int {
        val session = plugin.sessionManager.session ?: run {
            ctx.source.sender.sendMessage("No active session")
            return Command.SINGLE_SUCCESS
        }

        session.startMeeting()

        return Command.SINGLE_SUCCESS
    }
}