package io.github.metrolung.traitorgame.data

import com.github.retrooper.packetevents.util.Either
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.key.Key
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import kotlin.collections.set
import kotlin.reflect.KProperty


class MutableDataContainer private constructor(
    private val elements: MutableMap<NamespacedKey, Record> = mutableMapOf()
) {
    constructor(): this(mutableMapOf())

    operator fun <C : Any> set(key: NamespacedKey, type: PersistentDataType<*, C>, value: C) {
        elements[key] = Record(
            value = value,
            typeOrContext = Either.createLeft(type as PersistentDataType<*, Any>)
        )
    }

    operator fun <C : Any> set(key: PersistentDataKey<C>, value: C) {
        this[key.key(), key.dataType()] = value
    }

    operator fun <C : Any> get(key: NamespacedKey, type: PersistentDataType<*, C>): C? {
        val query = elements[key] ?: return null
        if (query.typeOrContext.isLeft) {
            val type = query.typeOrContext.left!!
            return type.complexType.cast(query.value) as C
        } else {
            val context = query.typeOrContext.right!!.context
            val value = (type as PersistentDataType<Any, Any>).fromPrimitive(query.value, context) as C
            elements[key] = Record(
                value = value,
                typeOrContext = Either.createLeft(type as PersistentDataType<*, Any>)
            )
            return value
        }
    }

    operator fun <C : Any> get(key: PersistentDataKey<C>): C? {
        return this[key.key(), key.dataType()]
    }

    /**
     * Checks if this container contains a [key] of a given [type].
     * If it contains a key but that key is tied to a contextual type, it will always be true.
     */
    fun contains(key: NamespacedKey, type: PersistentDataType<*, *>): Boolean {
        return key in elements && (elements[key]?.typeOrContext?.left == type || elements[key]?.typeOrContext?.left == null)
    }

    operator fun contains(key: PersistentDataKey<*>): Boolean {
        return this.contains(key.key(), key.dataType())
    }

    operator fun contains(key: NamespacedKey): Boolean {
        return key in elements
    }

    fun <C : Any> remove(key: NamespacedKey, type: PersistentDataType<*, C>): C? {
        val gotten = get(key, type)
        elements.remove(key)
        return gotten
    }

    fun <C : Any> remove(key: PersistentDataKey<C>): C? {
        return this.remove(key.key(), key.dataType())
    }

    fun hasFlag(key: NamespacedKey): Boolean {
        return this[key, PersistentDataType.BOOLEAN] == true
    }

    fun hasFlag(key: PersistentDataKey<Boolean>): Boolean {
        return this[key] == true
    }

    fun addFlag(key: NamespacedKey) {
        this[key, PersistentDataType.BOOLEAN] = true
    }

    fun addFlag(key: PersistentDataKey<Boolean>) {
        this[key] = true
    }

    fun <P: Any, C: Any> getOrPut(key: NamespacedKey, type: PersistentDataType<P, C>, default: C): C {
        return this[key, type] ?: run {
            this[key, type] = default
            default
        }
    }

    fun <C: Any> getOrPut(key: PersistentDataKey<C>, default: C): C {
        return this[key] ?: run {
            this[key] = default
            default
        }
    }

    inline fun <P: Any, C: Any> getOrPut(key: NamespacedKey, type: PersistentDataType<P, C>, crossinline default: () -> C): C {
        return this[key, type] ?: run {
            val value = default()
            this[key, type] = value
            value
        }
    }

    inline fun <C: Any> getOrPut(key: PersistentDataKey<C>, crossinline default: () -> C): C {
        return this[key] ?: run {
            val value = default()
            this[key] = value
            value
        }
    }


    fun <P: Any, C: Any> getOrDefault(key: NamespacedKey, type: PersistentDataType<P, C>, default: C): C {
        return this[key, type] ?: default
    }

    fun <C: Any> getOrDefault(key: PersistentDataKey<C>, default: C): C {
        return this[key] ?: default
    }

    inline fun <P: Any, C: Any> getOrElse(key: NamespacedKey, type: PersistentDataType<P, C>, crossinline default: () -> C): C {
        return this[key, type] ?: default()
    }

    inline fun <C: Any> getOrElse(key: PersistentDataKey<C>, crossinline default: () -> C): C {
        return this[key] ?: default()
    }


    class PersistentDataOptionalDelegate<C : Any>(
        val dataContainer: MutableDataContainer,
        val key: PersistentDataKey<C>
    ) {
        operator fun getValue(thisRef: Any?, property: KProperty<*>): C? {
            return dataContainer[key]
        }

        operator fun setValue(thisRef: Any?, property: KProperty<*>, value: C?) {
            if (value == null) {
                dataContainer.remove(key)
            } else {
                dataContainer[key] = value
            }
        }
    }

    class PersistentDataNotNullDelegate<C : Any>(
        val dataContainer: MutableDataContainer,
        val key: PersistentDataKey<C>
    ) {
        operator fun getValue(thisRef: Any?, property: KProperty<*>): C {
            val value: C = dataContainer[key] ?: error("Property $property has not been initialized")
            return value
        }

        operator fun setValue(thisRef: Any?, property: KProperty<*>, value: C) {
            dataContainer[key] = value
        }
    }

    fun <C: Any> field(key: PersistentDataKey<C>): PersistentDataOptionalDelegate<C>
        = PersistentDataOptionalDelegate(this, key)

    fun <C: Any> field(key: Key, type: PersistentDataType<*, C>): PersistentDataOptionalDelegate<C>
        = this.field(PersistentDataKey.of(key, type))

    fun <C: Any> fieldNotNull(key: PersistentDataKey<C>, default: () -> C): PersistentDataNotNullDelegate<C> {
        if (!this.contains(key)) {
            this[key] = default()
        }
        return PersistentDataNotNullDelegate(this, key)
    }

    fun <C: Any> fieldNotNull(key: Key, type: PersistentDataType<*, C>, default: () -> C): PersistentDataNotNullDelegate<C>
        = this.fieldNotNull(PersistentDataKey.of(key, type), default)

    fun <C: Any> fieldNotNull(key: PersistentDataKey<C>): PersistentDataNotNullDelegate<C>
        = PersistentDataNotNullDelegate(this, key)

    fun <C: Any> fieldNotNull(key: Key, type: PersistentDataType<*, C>): PersistentDataNotNullDelegate<C>
        = this.fieldNotNull(PersistentDataKey.of(key, type))


//    inline fun <reified C: Any> field(key: PersistentDataKey<C>, noinline default: () -> C): PersistentDataNotNullDelegate<C>
//        = this.field(key, default as () -> C?)!!
//
//    inline fun <reified C: Any> field(key: Key, type: PersistentDataType<*, C>, noinline default: () -> C): PersistentDataNotNullDelegate<C>
//        = this.field(key, type, default as () -> C?)!!

    internal data class PrimitiveType(
        // since [value] is currently stored as a primitive, we can convert it into our class using this context and our data type's [fromPrimitive] method
        // keep this so we can convert the [value] back into meaningful data using fromPrimitive
        val context: PersistentDataAdapterContext,

        // keep this so we can safely save it back to a file
        val primitiveType: PersistentDataType<*, Any>
    )

    internal data class Record(
        val value: Any,
        val typeOrContext: Either<PersistentDataType<*, Any>, PrimitiveType>
    )

    object DataType : PersistentDataType<PersistentDataContainer, MutableDataContainer> {
        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = MutableDataContainer::class.java

        override fun toPrimitive(
            complex: MutableDataContainer,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            for ((key, record) in complex.elements.iterator()) {
                if (record.typeOrContext.isLeft) {
                    val type = record.typeOrContext.left!!
                    pdc.set(key, type, record.value)
                } else {
                    val type = record.typeOrContext.right!!
                    pdc.set(key, type.primitiveType, record.value)
                }
            }
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): MutableDataContainer {
            val map = mutableMapOf<NamespacedKey, Record>()

            for (key in primitive.keys) {
                val primitiveType = primitive.getPrimitiveStorageType(key)!! as PersistentDataType<*, Any>
                val value = primitive.get(key, primitiveType)!!

                map[key] = Record(
                    value = value,
                    typeOrContext = Either.createRight(PrimitiveType(
                        context,
                        primitiveType
                    ))
                )
            }

            return MutableDataContainer(map)
        }

    }
}

