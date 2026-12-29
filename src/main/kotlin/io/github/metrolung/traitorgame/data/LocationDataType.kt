package io.github.metrolung.traitorgame.data

import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.key
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Bukkit
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.lang.Long
import java.nio.ByteBuffer
import java.util.*
import kotlin.ByteArray
import org.bukkit.Location
import org.bukkit.persistence.PersistentDataContainer


object LocationDataType : PersistentDataType<PersistentDataContainer, Location> {
    val worldKey = PersistentDataKey.of(key("world"), KeyDataType)
    val xKey = PersistentDataKey.of(key("x"), PersistentDataType.DOUBLE)
    val yKey = PersistentDataKey.of(key("y"), PersistentDataType.DOUBLE)
    val zKey = PersistentDataKey.of(key("z"), PersistentDataType.DOUBLE)
    val pitchKey = PersistentDataKey.of(key("pitch"), PersistentDataType.FLOAT)
    val yawKey = PersistentDataKey.of(key("yaw"), PersistentDataType.FLOAT)

    override fun getPrimitiveType() = PersistentDataContainer::class.java
    override fun getComplexType() = Location::class.java

    override fun toPrimitive(complex: Location, context: PersistentDataAdapterContext): PersistentDataContainer {
        val pdc = context.newPersistentDataContainer()

        pdc[worldKey] = complex.world.key
        pdc[xKey] = complex.x
        pdc[yKey] = complex.y
        pdc[zKey] = complex.z
        pdc[pitchKey] = complex.pitch
        pdc[yawKey] = complex.yaw

        return pdc
    }

    override fun fromPrimitive(
        primitive: PersistentDataContainer,
        context: PersistentDataAdapterContext
    ): Location {
        val worldKey = primitive[worldKey]
        val world = if (worldKey == null) {
            Bukkit.getWorlds().first()!!
        } else {
            Bukkit.getWorld(worldKey)
        }

        return Location(
            world,
            primitive[xKey] ?: 0.0,
            primitive[yKey] ?: 0.0,
            primitive[zKey] ?: 0.0,
            primitive[pitchKey] ?: 0f,
            primitive[yawKey] ?: 0f,
        )
    }
}