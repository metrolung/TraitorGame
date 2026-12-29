package io.github.metrolung.traitorgame.communication.waypoints

import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.ColorDataType
import io.github.metrolung.traitorgame.data.SetDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.key
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Color
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.UUID
import kotlin.collections.toMutableSet


class Tracker(
    val waypointManager: WaypointManager,
    val uniqueId: UUID,
    var interval: Int = 1,
    var color: Color,
    var locationProvider: PersistentProvider<LocationProvider>,
    val audience: MutableSet<UUID>,
) {
    var active: Boolean = true
        internal set

    fun unwatch(player: UUID, removeIfNoWatchers: Boolean = false) {
        waypointManager.unwatchTracker(player, this, removeIfNoWatchers)
    }

    fun watch(player: UUID) {
        waypointManager.watchTracker(player, this)
    }

    fun delete() {
        waypointManager.removeTracker(this)
    }

    class RefDataType(val manager: WaypointManager) : PersistentDataType<PersistentDataContainer, Tracker> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Tracker::class.java

        override fun toPrimitive(
            complex: Tracker,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            pdc[uuidKey] = complex.uniqueId
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Tracker {
            val uuid = primitive[uuidKey]
            return manager.trackers[uuid]!!
        }
    }

    class DataType(val manager: WaypointManager) : PersistentDataType<PersistentDataContainer, Tracker> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
            val intervalKey = PersistentDataKey.of(key("interval"), PersistentDataType.INTEGER)
            val colorKey = PersistentDataKey.of(key("color"), ColorDataType)
            val locationProviderKey =
                PersistentDataKey.of(key("provider"), PersistentProvider.DataType)
            val audienceKey = PersistentDataKey.of(
                key("audience"),
                SetDataType(UUIDDataType)
            )
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Tracker::class.java

        override fun toPrimitive(
            complex: Tracker,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            pdc[uuidKey] = complex.uniqueId
            pdc[intervalKey] = complex.interval
            pdc[colorKey] = complex.color
            pdc[locationProviderKey] = complex.locationProvider
            pdc[audienceKey] = complex.audience
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Tracker {
            return Tracker(
                waypointManager = manager,
                uniqueId = primitive[uuidKey]!!,
                interval = primitive[intervalKey]!!,
                color = primitive[colorKey]!!,
                locationProvider = primitive[locationProviderKey]!! as PersistentProvider<LocationProvider>,
                audience = primitive[audienceKey]!!.toMutableSet()
            )
        }
    }
}