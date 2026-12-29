package io.github.metrolung.traitorgame.data

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.lang.Long
import java.nio.ByteBuffer
import java.util.*
import kotlin.ByteArray
import kotlin.time.Instant


object InstantDataType : PersistentDataType<ByteArray, Instant> {
    override fun getPrimitiveType() = ByteArray::class.java
    override fun getComplexType() = Instant::class.java

    override fun toPrimitive(complex: Instant, context: PersistentDataAdapterContext): ByteArray {
        val bb = ByteBuffer.allocate(Long.BYTES + Int.SIZE_BYTES)
        bb.putLong(complex.epochSeconds)
        bb.putInt(complex.nanosecondsOfSecond)
        return bb.array()
    }

    override fun fromPrimitive(primitive: ByteArray, context: PersistentDataAdapterContext): Instant {
        val bb = ByteBuffer.wrap(primitive)
        val seconds = bb.getLong()
        val nanoseconds = bb.getInt()
        return Instant.fromEpochSeconds(seconds, nanoseconds)
    }
}