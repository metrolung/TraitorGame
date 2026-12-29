package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.waypoints.LocationProvider
import io.github.metrolung.traitorgame.data.ComponentDataType
import io.github.metrolung.traitorgame.data.CustomDataType
import io.github.metrolung.traitorgame.data.KeyDataType
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.Component
import org.bukkit.GameMode
import org.bukkit.NamespacedKey
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.potion.PotionEffectType
import java.util.UUID

interface PersistentProvider<T : Any> {
    val data: MutableDataContainer
    val settings: Settings<T>

    fun get(): T?

    class Null<T : Any> : PersistentProvider<T> {
        override val data: MutableDataContainer
            get() = throw NullPointerException("Null registered provider does not have data")

        override val settings: Settings<T>
            get() = SETTINGS as Settings<T>

        override fun get(): T? = null

        companion object {
            val SETTINGS = Settings(
                key = key("null"),
                provider = { Null() }
            )
        }
    }

    class EntityLocation(override val data: MutableDataContainer) : PersistentProvider<LocationProvider> {
        constructor(
            uniqueId: UUID
        ): this(MutableDataContainer().apply {
            this[uuidKey] = uniqueId
        })

        val uniqueId by data.fieldNotNull(uuidKey)

        override val settings: Settings<LocationProvider>
            get() = SETTINGS

        override fun get() = LocationProvider { manager, viewer ->
            val tracked = viewer.server.getEntity(uniqueId) ?: return@LocationProvider null

            if (viewer.gameMode == GameMode.CREATIVE || viewer.gameMode == GameMode.SPECTATOR) {
                return@LocationProvider tracked.location
            }

            if (tracked.isInvisible) {
                return@LocationProvider null
            }

            if (tracked is Player && tracked.gameMode == GameMode.SPECTATOR) {
                return@LocationProvider null
            }

            if (tracked is LivingEntity && tracked.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                return@LocationProvider  null
            }

            if (!viewer.canSee(tracked)) {
                return@LocationProvider  null
            }

            return@LocationProvider  tracked.location
        }

        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)

            val SETTINGS = Settings(
                key = key("entity_location"),
                provider = ::EntityLocation
            )
        }
    }

    class StaticMessage(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(
            message: Component
        ): this(MutableDataContainer().apply {
            this[messageKey] = message
        })

        val message by data.fieldNotNull(messageKey)

        override val settings: Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider {
            return@MessageProvider message
        }

        companion object {
            val messageKey = PersistentDataKey.of(key("message"), ComponentDataType)

            val SETTINGS = Settings(
                key = key("static_message"),
                provider = ::StaticMessage
            )
        }
    }

    class Settings<T : Any>(
        val key: NamespacedKey,
        val provider: (MutableDataContainer) -> PersistentProvider<T>
    ) {
        fun register(configurableItemRegistry: CustomRegistry<Settings<*>> = Registries.providerRegistry) {
            configurableItemRegistry.register(this.key, this)
        }
    }

    object DataType : CustomDataType<PersistentProvider<*>> {
        val identifierKey = PersistentDataKey.of(key("identifier"), KeyDataType)
        val dataKey = PersistentDataKey.of(key("data"), MutableDataContainer.DataType)

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = PersistentProvider::class.java

        override fun toPrimitive(
            complex: PersistentProvider<*>,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            pdc[identifierKey] = complex.settings.key

            if (complex !is Null<*>) {
                pdc[dataKey] = complex.data
            }

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): PersistentProvider<*> {
            val identifier = primitive[identifierKey]!!
            val data = primitive[dataKey] ?: MutableDataContainer()

            val settings = Registries.providerRegistry[identifier]!!

            return settings.provider.invoke(data)
        }
    }
}