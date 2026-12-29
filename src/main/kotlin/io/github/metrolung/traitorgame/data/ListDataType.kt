package io.github.metrolung.traitorgame.data

import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.key
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.persistence.ListPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType


class ListDataType<C : Any>(dataType: PersistentDataType<*, C>) : PersistentDataType<PersistentDataContainer, MutableList<C>> {
    private val contents = PersistentDataKey.of(key("contents"), PersistentDataType.LIST.listTypeFrom(dataType))

    override fun getPrimitiveType() = PersistentDataContainer::class.java
    override fun getComplexType() = List::class.java as Class<MutableList<C>>
    override fun toPrimitive(
        complex: MutableList<C>,
        context: PersistentDataAdapterContext
    ): PersistentDataContainer {
        val pdc = context.newPersistentDataContainer()
        pdc[contents] = complex
        return pdc
    }

    override fun fromPrimitive(
        primitive: PersistentDataContainer,
        context: PersistentDataAdapterContext
    ): MutableList<C> {
        return primitive[contents]!!.toMutableList()
    }
}