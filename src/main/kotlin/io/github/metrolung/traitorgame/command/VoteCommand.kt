package io.github.metrolung.traitorgame.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.Vote
import io.github.metrolung.traitorgame.component
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import org.bukkit.entity.Player

class VoteCommand(private val plugin: TraitorGamePlugin) {
    fun create(): LiteralArgumentBuilder<CommandSourceStack> {
        return Commands.literal("vote")
            .then(
                Commands.literal("skip")
                    .executes { ctx -> this.executeSkip(ctx) }
            )
            .then(
                Commands.literal("end")
                    .executes { ctx -> this.executeVoteEnd(ctx) }
            )
            .then(
                Commands.literal("player").then(
                    Commands.argument("player", StringArgumentType.word())
                        .executes { ctx -> this.executeVote(ctx) }
                )
            )
            .then(
                Commands.argument("player", StringArgumentType.word())
                    .executes { ctx -> this.executeVote(ctx) }
            )
    }

    private fun executeVote(ctx: CommandContext<CommandSourceStack>): Int {
        val playerName = ctx.getArgument("player", String::class.java)

        val executor = ctx.source.executor as? Player ?: run {
            ctx.source.sender.sendPlainMessage("Executor must be player")
            return Command.SINGLE_SUCCESS
        }

        val session = plugin.sessionManager.session ?: run {
            ctx.source.sender.sendMessage("No active session")
            return Command.SINGLE_SUCCESS
        }

        val voted = executor.server.getOfflinePlayer(playerName)

        val votedSessionPlayer = session.players[voted.uniqueId] ?: run {
            ctx.source.sender.sendPlainMessage("Could not find player")
            return Command.SINGLE_SUCCESS
        }

        ctx.source.sender.sendMessage(session.activeMeeting?.castVote(executor, Vote.PlayerVote(votedSessionPlayer)) ?: "No active meeting".component)

        return Command.SINGLE_SUCCESS
    }

    private fun executeSkip(ctx: CommandContext<CommandSourceStack>): Int {
        val executor = ctx.source.executor as? Player ?: run {
            ctx.source.sender.sendPlainMessage("Executor must be player")
            return Command.SINGLE_SUCCESS
        }

        val session = plugin.sessionManager.session ?: run {
            ctx.source.sender.sendMessage("No active session")
            return Command.SINGLE_SUCCESS
        }

        ctx.source.sender.sendMessage(session.activeMeeting?.castVote(executor, Vote.Skip) ?: "No active meeting".component)

        return Command.SINGLE_SUCCESS
    }

    private fun executeVoteEnd(ctx: CommandContext<CommandSourceStack>): Int {
        val executor = ctx.source.executor as? Player ?: run {
            ctx.source.sender.sendPlainMessage("Executor must be player")
            return Command.SINGLE_SUCCESS
        }

        val session = plugin.sessionManager.session ?: run {
            ctx.source.sender.sendMessage("No active session")
            return Command.SINGLE_SUCCESS
        }

        ctx.source.sender.sendMessage(session.activeMeeting?.castVote(executor, Vote.EndGame) ?: "No active meeting".component)

        return Command.SINGLE_SUCCESS
    }
}