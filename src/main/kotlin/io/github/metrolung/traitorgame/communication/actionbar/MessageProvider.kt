package io.github.metrolung.traitorgame.communication.actionbar

import net.kyori.adventure.text.Component

fun interface MessageProvider {
    fun get(manager: ActionBarManager): Component?




//    class Settings(
//        val key: NamespacedKey,
//        val provider: (PersistentDataContainer) -> MessageProvider
//    ) {
//        fun register(configurableItemRegistry: Registry<Settings> = Registries.messageProviderRegistry) {
//            configurableItemRegistry.register(this.key, this)
//        }
//    }
//
//    class DataType : CustomDataType<MessageProvider> {
//        companion object {
//            val identifierKey = PersistentDataKey.of(TraitorGamePlugin.key("identifier"), KeyDataType)
//            val dataKey = PersistentDataKey.of(TraitorGamePlugin.key("data"), PersistentDataType.TAG_CONTAINER)
//        }
//
//        override fun getPrimitiveType() = PersistentDataContainer::class.java
//        override fun getComplexType() = MessageProvider::class.java
//
//        override fun toPrimitive(
//            complex: MessageProvider,
//            context: PersistentDataAdapterContext
//        ): PersistentDataContainer {
//            val pdc = context.newPersistentDataContainer()
//            pdc[identifierKey] = complex.settings.key
//            pdc[dataKey] = complex.data ?: context.newPersistentDataContainer()
//            return pdc
//        }
//
//        override fun fromPrimitive(
//            primitive: PersistentDataContainer,
//            context: PersistentDataAdapterContext
//        ): MessageProvider {
//            val identifier = primitive[identifierKey]!!
//            val data = primitive[dataKey]!!
//
//            return Registries.messageProviderRegistry[identifier]!!.provider.invoke(data)
//        }
//
//    }
}