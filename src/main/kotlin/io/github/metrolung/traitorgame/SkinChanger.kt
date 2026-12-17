package io.github.metrolung.traitorgame

import com.destroystokyo.paper.profile.PlayerProfile
import com.destroystokyo.paper.profile.ProfileProperty
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.geysermc.event.PostOrder
import org.geysermc.event.subscribe.Subscribe
import org.geysermc.floodgate.api.event.skin.SkinApplyEvent
import java.util.UUID

class SkinChanger(val plugin: TraitorGamePlugin, val server: Server) : Listener {
    val skinCache: MutableMap<UUID, PlayerProfile> = mutableMapOf()

    fun setSkin(player: Player, otherProfile: PlayerProfile) {
        val profile = player.playerProfile
        profile.setProperties(otherProfile.properties)
        player.playerProfile = profile
        player.setNametagVisibility(false)
        player.server.scheduler.runTaskLater(plugin, { ->
            val vehicle = player.vehicle

            player.updateInventory()
            vehicle?.removePassenger(player)
            vehicle?.addPassenger(player)
            player.unlistPlayer(player)

            plugin.playerListManager.updatePlayerListText(player)
        }, 2L)
    }

    fun resetSkin(player: Player) {
        setSkin(player, getDefaultSkin(player.uniqueId))
    }

    // blocking
    fun getDefaultSkin(uuid: UUID): PlayerProfile {
        if (skinCache[uuid] != null) {
            return skinCache[uuid]!!
        }

        val profile = plugin.server.createProfile(uuid)
        profile.completeFromCache()
        return profile
    }

    fun getCurrentSkin(player: UUID): PlayerProfile {
        return server.getPlayer(player)?.playerProfile ?: getDefaultSkin(player)
    }

    fun newSkin(value: String, signature: String?): PlayerProfile {
        val profile = server.createProfile(null, null)
        profile.setProperty(ProfileProperty("textures", value, signature))
        return profile
    }

    @Subscribe
    fun onSkinLoad(event: SkinApplyEvent) {
        skinCache[event.player().javaUniqueId] = newSkin(event.newSkin().value(), event.newSkin().signature())
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun onPlayerJoinEvent(event: PlayerJoinEvent) {
        skinCache[event.player.uniqueId] = event.player.playerProfile
    }
}