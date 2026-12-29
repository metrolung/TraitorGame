package io.github.metrolung.traitorgame.data

import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType


object KeyDataType : PersistentDataType<String, NamespacedKey> {
    override fun getPrimitiveType() = String::class.java
    override fun getComplexType() = NamespacedKey::class.java

    override fun toPrimitive(complex: NamespacedKey, context: PersistentDataAdapterContext): String {
        return complex.toString()
    }

    override fun fromPrimitive(primitive: String, context: PersistentDataAdapterContext): NamespacedKey {
        return NamespacedKey.fromString(primitive)!!
    }
}