package io.github.metrolung.traitorgame.data

import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.key
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.Optional
import kotlin.jvm.optionals.getOrNull


class OptionalDataType<C : Any>(dataType: PersistentDataType<*, C>) : PersistentDataType<PersistentDataContainer, Optional<C>> {
    val valueKey = PersistentDataKey.of(key("value"), dataType)

    override fun getPrimitiveType() = PersistentDataContainer::class.java
    override fun getComplexType() = Optional::class.java as Class<Optional<C>>

    override fun toPrimitive(
        complex: Optional<C>,
        context: PersistentDataAdapterContext
    ): PersistentDataContainer {
        val pdc = context.newPersistentDataContainer()
        complex.getOrNull()?.let { pdc[valueKey] = it }
        return pdc
    }

    override fun fromPrimitive(
        primitive: PersistentDataContainer,
        context: PersistentDataAdapterContext
    ): Optional<C> {
        return Optional.ofNullable(primitive[valueKey])
    }


}