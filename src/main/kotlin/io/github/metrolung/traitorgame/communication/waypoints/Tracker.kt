package io.github.metrolung.traitorgame.communication.waypoints

import org.bukkit.Color
import java.util.UUID


class Tracker internal constructor(
    val waypointsManager: WaypointsManager,
    val uniqueId: UUID,
    var interval: Int = 1,
    var color: Color,
    var locationProvider: LocationProvider,
    internal val audience: MutableSet<UUID>,
) {
    var active: Boolean = true
        internal set

    fun unwatch(player: UUID, removeIfNoWatchers: Boolean = false) {
        waypointsManager.unwatchTracker(player, this, removeIfNoWatchers)
    }

    fun watch(player: UUID) {
        waypointsManager.watchTracker(player, this)
    }

    fun delete() {
        waypointsManager.removeTracker(this)
    }
}