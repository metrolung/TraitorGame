package io.github.metrolung.traitorgame.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.MiniMessage
import io.github.metrolung.traitorgame.getImperfectComponentWidth
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor

object ShoutCommand {
    fun create(): LiteralArgumentBuilder<CommandSourceStack> {
        return Commands.literal("shout")
            .requires { src -> src.sender.isOp }
            .then(
                Commands.argument("message", StringArgumentType.greedyString())
                    .executes { ctx -> this.executeShout(ctx) }
            )
    }

    private fun executeShout(ctx: CommandContext<CommandSourceStack>): Int {
        val message = ctx.getArgument("message", String::class.java)

        val component = MiniMessage.deserialize(message).color(TextColor.color(Colors.VERY_YELLOW))

        ctx.source.sender.server.sendMessage(Component.empty())
        ctx.source.sender.server.sendMessage(component)
        ctx.source.sender.server.sendMessage(Component.empty())

        println(getImperfectComponentWidth(component))

        return Command.SINGLE_SUCCESS
    }
}