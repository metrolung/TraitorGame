package io.github.metrolung.traitorgame.communication

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.setNametagVisibility
import io.github.metrolung.traitorgame.setWaypointVisibility
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.Plugin

class NametagManager : Listener {
    @EventHandler
    fun onPlayerJoinEvent(event: PlayerJoinEvent) {
        event.player.setNametagVisibility(false)
    }
}