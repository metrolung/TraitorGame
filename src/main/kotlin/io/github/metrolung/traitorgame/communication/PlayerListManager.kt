package io.github.metrolung.traitorgame.communication

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.colored
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.Plugin

class PlayerListManager(val plugin: Plugin, val server: Server) : Listener {
    fun updatePlayerList(player: Player) {
        for (other in server.onlinePlayers) {
            player.unlistPlayer(other)
        }
    }

    fun updatePlayerListText(player: Player) {
        val lines = mutableListOf<Component>()

        lines.add("${server.onlinePlayers.count()} online".colored(Colors.MID_GRAY))
        for (player in server.onlinePlayers) {
            lines.add(player.name.colored(Colors.LIGHT_GRAY).decorate(TextDecoration.ITALIC))
        }

        player.sendPlayerListFooter(Component.join(JoinConfiguration.newlines(), lines))
    }

    @EventHandler
    fun onPlayerJoinEvent(event: PlayerJoinEvent) {
        server.scheduler.runTask(plugin) { ->
            for (seer in server.onlinePlayers) {
                updatePlayerList(seer)
                updatePlayerListText(seer)
            }
        }
    }

    @EventHandler
    fun onPlayerQuitEvent(event: PlayerQuitEvent) {
        server.scheduler.runTask(plugin) { ->
            for (seer in server.onlinePlayers) {
                updatePlayerListText(seer)
            }
        }
    }
}