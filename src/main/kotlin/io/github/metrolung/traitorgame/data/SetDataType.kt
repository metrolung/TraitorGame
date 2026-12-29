package io.github.metrolung.traitorgame.data

import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.key
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.persistence.ListPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType


class SetDataType<C : Any>(dataType: PersistentDataType<*, C>) : PersistentDataType<PersistentDataContainer, MutableSet<C>> {
    private val contents = PersistentDataKey.of(key("contents"), PersistentDataType.LIST.listTypeFrom(dataType))

    override fun getPrimitiveType() = PersistentDataContainer::class.java
    override fun getComplexType() = Set::class.java as Class<MutableSet<C>>
    override fun toPrimitive(
        complex: MutableSet<C>,
        context: PersistentDataAdapterContext
    ): PersistentDataContainer {
        val pdc = context.newPersistentDataContainer()
        pdc[contents] = complex.toList()
        return pdc
    }

    override fun fromPrimitive(
        primitive: PersistentDataContainer,
        context: PersistentDataAdapterContext
    ): MutableSet<C> {
        return primitive[contents]!!.toMutableSet()
    }
}