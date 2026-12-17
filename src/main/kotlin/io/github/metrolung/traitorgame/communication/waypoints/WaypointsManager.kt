package io.github.metrolung.traitorgame.communication.waypoints

import com.destroystokyo.paper.event.server.ServerTickEndEvent
import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.protocol.world.waypoint.EmptyWaypointInfo
import com.github.retrooper.packetevents.protocol.world.waypoint.TrackedWaypoint
import com.github.retrooper.packetevents.protocol.world.waypoint.Vec3iWaypointInfo
import com.github.retrooper.packetevents.protocol.world.waypoint.WaypointIcon
import com.github.retrooper.packetevents.protocol.world.waypoint.WaypointInfo
import com.github.retrooper.packetevents.resources.ResourceLocation
import com.github.retrooper.packetevents.util.Either
import com.github.retrooper.packetevents.util.Vector3i
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWaypoint
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.sendPacket
import io.github.metrolung.traitorgame.setWaypointVisibility
import org.bukkit.Color
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.util.UUID
import kotlin.collections.iterator

class WaypointsManager(
    val server: Server,
) : Listener {
    private val trackers: MutableMap<UUID, Tracker> = mutableMapOf()

    private val lastWaypointInfos: MutableMap<UUID, MutableMap<UUID, WaypointInfo>> = mutableMapOf()

    private fun sendPacket(
        player: Player,
        uniqueId: UUID,
        waypointInfo: WaypointInfo,
        color: Color = Color.WHITE,
        style: ResourceLocation = WaypointIcon.ICON_STYLE_DEFAULT,
    ) {
        val lastWaypointInfo = lastWaypointInfos[player.uniqueId]?.get(uniqueId)

        val operation = if (waypointInfo == lastWaypointInfo) {
            return
        } else if (waypointInfo.type == WaypointInfo.Type.EMPTY) {
            WrapperPlayServerWaypoint.Operation.UNTRACK
        } else if (lastWaypointInfo == null || lastWaypointInfo.type != waypointInfo.type) {
            WrapperPlayServerWaypoint.Operation.TRACK
        } else {
            WrapperPlayServerWaypoint.Operation.UPDATE
        }

        lastWaypointInfos[player.uniqueId]?.set(uniqueId, waypointInfo)

        sendPacket(player, WrapperPlayServerWaypoint(
            operation,
            TrackedWaypoint(
                Either.createLeft(uniqueId),
                WaypointIcon(style, com.github.retrooper.packetevents.protocol.color.Color(color.asRGB())),
                waypointInfo
            )
        ))
    }

    fun newTracker(locationProvider: LocationProvider = LocationProvider.Null): Tracker {
        val id = UUID.randomUUID()

        val tracker = Tracker(
            this,
            id,
            1,
            Color.WHITE,
            locationProvider,
            mutableSetOf(),
        )

        trackers[id] = tracker

        return tracker
    }

    fun removeTracker(tracker: UUID): Tracker? {
        val tracker = trackers.remove(tracker) ?: return null
        tracker.active = false

        for (uuid in tracker.audience) {
            val player = server.getPlayer(uuid) ?: continue

            sendPacket(
                player,
                tracker.uniqueId,
                EmptyWaypointInfo.EMPTY
            )
        }

        return tracker
    }

    fun removeTracker(tracker: Tracker): Tracker? {
        return removeTracker(tracker.uniqueId)
    }

    fun getTracker(id: UUID): Tracker? {
        return trackers[id]
    }


    fun unwatchTracker(player: UUID, tracker: Tracker, removeIfNoWatchers: Boolean = false) {
        if (!tracker.audience.contains(player)) {
            return
        }

        tracker.audience.remove(player)

        if (tracker.audience.isEmpty() && removeIfNoWatchers) {
            removeTracker(tracker)
        }

        val player = server.getPlayer(player) ?: return

        sendPacket(
            player,
            tracker.uniqueId,
            EmptyWaypointInfo.EMPTY
        )
    }

    fun watchTracker(player: UUID, tracker: Tracker) {
        if (tracker.audience.contains(player)) {
            return
        }

        tracker.audience.add(player)
    }

    fun unwatchAllTrackers(player: UUID, removeIfNoWatchers: Boolean = false) {
        for (tracker in trackers.values.toList()) {
            unwatchTracker(player, tracker, removeIfNoWatchers)
        }
    }

    @EventHandler
    fun onPlayerJoinEvent(event: PlayerJoinEvent) {
        val joiner = event.player
        joiner.setWaypointVisibility(false)
    }

    @EventHandler
    fun onPlayerQuitEvent(event: PlayerQuitEvent) {
        lastWaypointInfos[event.player.uniqueId]?.clear()
    }

    @EventHandler
    fun tick(event: ServerTickEndEvent) {
        for ((_, tracker) in trackers) {
            if (event.tickNumber % tracker.interval != 0) {
                continue
            }

            for (uuid in tracker.audience) {
                val player = server.getEntity(uuid) as? Player ?: continue

                val location = tracker.locationProvider.get(player)

                if (location?.world != player.world) {
                    sendPacket(
                        player,
                        tracker.uniqueId,
                        color = tracker.color,
                        waypointInfo = EmptyWaypointInfo.EMPTY
                    )
                } else {
                    val relative = player.location.toVector().add(location.subtract(player.location).toVector().normalize().multiply(1000))
                    sendPacket(
                        player,
                        tracker.uniqueId,
                        color = tracker.color,
                        waypointInfo = Vec3iWaypointInfo(Vector3i(relative.x.toInt(), relative.y.toInt(), relative.z.toInt()))
                    )
                }

                // FIXME: not working
            }
        }
    }
}