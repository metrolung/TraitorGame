package io.github.metrolung.traitorgame.data

import org.bukkit.Color
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.lang.Long
import java.nio.ByteBuffer
import java.util.*
import kotlin.ByteArray


object ColorDataType : PersistentDataType<ByteArray, Color> {
    override fun getPrimitiveType() = ByteArray::class.java
    override fun getComplexType() = Color::class.java

    override fun toPrimitive(complex: Color, context: PersistentDataAdapterContext): ByteArray {
        val bb = ByteBuffer.allocate(Int.SIZE_BYTES)
        bb.putInt(complex.asARGB())
        return bb.array()
    }

    override fun fromPrimitive(primitive: ByteArray, context: PersistentDataAdapterContext): Color {
        val bb = ByteBuffer.wrap(primitive)
        val argb = bb.getInt()
        return Color.fromARGB(argb)
    }
}