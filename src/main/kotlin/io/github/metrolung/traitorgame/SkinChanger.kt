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
    val skinCache: MutableMap<UUID, Skin> = mutableMapOf()

    fun setSkin(player: Player, skin: Skin) {
//        val profile = player.playerProfile
////        profile.setProperties(skin.getProperties())

        val profile = player.playerProfile
        profile.setProperty(ProfileProperty("textures", skin.value, skin.signature))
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
    fun getDefaultSkin(uuid: UUID): Skin {
        skinCache[uuid]?.let {
            return it
        }

        val profile = plugin.server.createProfile(uuid)
        profile.completeFromCache()
        return Skin.fromProfile(profile)
    }

    fun getCurrentSkin(uuid: UUID): Skin {
        val player = server.getPlayer(uuid)
        return if (player != null) {
            Skin.fromPlayer(player)
        } else {
            getDefaultSkin(uuid)
        }
    }

    @Subscribe
    fun onSkinLoad(event: SkinApplyEvent) {
        skinCache[event.player().javaUniqueId] = Skin(event.newSkin().value(), event.newSkin().signature())
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun onPlayerJoinEvent(event: PlayerJoinEvent) {
        skinCache[event.player.uniqueId] = Skin.fromPlayer(event.player)


    }
}