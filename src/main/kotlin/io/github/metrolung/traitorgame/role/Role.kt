package io.github.metrolung.traitorgame.role

import io.github.metrolung.traitorgame.ConfigurableRegistry
import io.github.metrolung.traitorgame.Registries
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.data.KeyDataType
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.TextComponent
import org.bukkit.NamespacedKey
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataHolder
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemProvider

interface Role {
    val data: MutableDataContainer
    val player: SessionPlayer

    val settings: Settings

    fun getDefaultTraits(): List<Trait.Provider> = listOf()

    data class Settings(
        val key: NamespacedKey,
        val name: String,
        val roleColor: Int,
        val stylized: TextComponent = name.colored(roleColor),
        val alignment: RoleAlignment,
        val itemProvider: ItemProvider,
        val descriptionProvider: () -> String,
        val provider: Provider,
    ) {
        fun register(configurableItemRegistry: ConfigurableRegistry<Settings> = Registries.roleRegistry) {
            configurableItemRegistry.registerConfig(this.key, this)
        }

        fun getConfig(configurableItemRegistry: ConfigurableRegistry<Settings> = Registries.roleRegistry): ConfigurationSection? {
            return configurableItemRegistry[this.key]?.configs
        }

        val configs: ConfigurationSection?
            get() = getConfig()
    }

    typealias Provider = (data: MutableDataContainer, giveTo: SessionPlayer) -> Role

    class DataType(val sessionPlayer: SessionPlayer) : PersistentDataType<PersistentDataContainer, Role> {
        companion object {
            val identifierKey = PersistentDataKey.of(key("identifier"), KeyDataType)
            val dataKey = PersistentDataKey.of(key("data"), MutableDataContainer.DataType)
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Role::class.java

        override fun toPrimitive(
            complex: Role,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[identifierKey] = complex.settings.key
            pdc[dataKey] = complex.data

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Role {
            val identifier = primitive[identifierKey]!!
            val data = primitive[dataKey]!!

            return Registries.roleRegistry[identifier]!!.value.provider.invoke(data, sessionPlayer)
        }
    }
}