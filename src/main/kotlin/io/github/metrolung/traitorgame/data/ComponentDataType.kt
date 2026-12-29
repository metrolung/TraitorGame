package io.github.metrolung.traitorgame.data

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.json.JSONComponentSerializer
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType


object ComponentDataType : PersistentDataType<String, Component> {
    private val serializer = JSONComponentSerializer.json()

    override fun getPrimitiveType() = String::class.java
    override fun getComplexType() = Component::class.java

    override fun toPrimitive(
        complex: Component,
        context: PersistentDataAdapterContext
    ): String {
        return serializer.serialize(complex)
    }

    override fun fromPrimitive(
        primitive: String,
        context: PersistentDataAdapterContext
    ): Component {
        return serializer.deserialize(primitive)
    }
}