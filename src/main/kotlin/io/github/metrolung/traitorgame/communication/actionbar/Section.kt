package io.github.metrolung.traitorgame.communication.actionbar

import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.KeyDataType
import io.github.metrolung.traitorgame.data.OptionalDataType
import io.github.metrolung.traitorgame.data.SetDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.optional
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.UUID
import kotlin.jvm.optionals.getOrNull

class Section(
    val actionBarManager: ActionBarManager,
    val uniqueId: UUID,
    val overrideKey: NamespacedKey?,
    var messageProvider: PersistentProvider<MessageProvider>,
    var timeout: Int?,
    val audience: MutableSet<UUID>,
) {
    var active: Boolean = true
        internal set

    fun unwatch(player: UUID, removeIfNoWatchers: Boolean = false) {
        actionBarManager.unwatchSection(player, this, removeIfNoWatchers)
    }

    fun watch(player: UUID) {
        actionBarManager.watchSection(player, this)
    }

    fun delete() {
        actionBarManager.removeSection(this)
    }

    class RefDataType(val manager: ActionBarManager) : PersistentDataType<PersistentDataContainer, Section> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Section::class.java

        override fun toPrimitive(
            complex: Section,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[uuidKey] = complex.uniqueId

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Section {
            val uuid = primitive[uuidKey]
            return manager.sections[uuid]!!
        }
    }

    class DataType(val manager: ActionBarManager) : PersistentDataType<PersistentDataContainer, Section> {
        companion object {
            val uuidKey = PersistentDataKey.of(key("uuid"), UUIDDataType)
            val overrideKeyKey =
                PersistentDataKey.of(key("override_key"), OptionalDataType(KeyDataType))
            val messageProviderKey =
                PersistentDataKey.of(key("provider"), PersistentProvider.DataType)
            val timeoutKey =
                PersistentDataKey.of(key("timeout"), OptionalDataType(PersistentDataType.INTEGER))
            val audienceKey = PersistentDataKey.of(
                key("audience"),
                SetDataType(UUIDDataType)
            )
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Section::class.java

        override fun toPrimitive(
            complex: Section,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()
            pdc[uuidKey] = complex.uniqueId
            pdc[overrideKeyKey] = complex.overrideKey.optional()
            pdc[messageProviderKey] = complex.messageProvider
            pdc[timeoutKey] = complex.timeout.optional()
            pdc[audienceKey] = complex.audience
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Section {
            return Section(
                actionBarManager = manager,
                uniqueId = primitive[uuidKey]!!,
                overrideKey = primitive[overrideKeyKey]!!.getOrNull(),
                messageProvider = primitive[messageProviderKey]!! as PersistentProvider<MessageProvider>,
                timeout = primitive[timeoutKey]!!.getOrNull(),
                audience = primitive[audienceKey]!!.toMutableSet()
            )
        }
    }
}