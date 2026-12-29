package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.NamespacedKey
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.MemoryConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File


//class Registry<T>{
//    private val configurationFiles: MutableMap<String, File> = mutableMapOf()
//    val configurations: Map<String, ConfigurationSection>
//        field: MutableMap<String, ConfigurationSection> = mutableMapOf()
//    val registered: Map<Key, T>
//        field: MutableMap<Key, T> = mutableMapOf()
//
//    operator fun iterator(): Iterator<Map.Entry<Key, T>> {
//        return registered.asIterable().iterator()
//    }
//
//    fun setConfigFile(plugin: Plugin, file: File) {
//        configurationFiles[plugin.namespace()] = file
////        updateConfigs()
//    }
//
//    fun register(key: Key, value: T) {
//        registered[key] = value
//    }
//
////    fun updateConfigs() {
////        for ((namespace, file) in configurationFiles) {
////            configurations[namespace] = YamlConfiguration.loadConfiguration(file)
////        }
////
////        for ((namespace, config) in configurations) {
////            for (name in config.getKeys(false)) {
////                val identifier = try {
////                    if (name.contains(':')) Key.key(name) else Key.key(namespace, name)
////                } catch (_: InvalidKeyException) {
////                    Log.logger.warn("Registry identifier $name is malformed in config, skipping")
////                    continue
////                }
////
////                val record = registered[identifier] ?: continue
////                var section = config.getConfigurationSection(name)
////
////                if (section == null) {
////                    // key is mapped to a string, like "jester: 1 10%"
////                    val string = config.getString(name) ?: continue
////
////                    val newConfigSection = MemoryConfiguration()
////                    configProcessor.handleStringMapping(identifier, string, newConfigSection)
////                    section = newConfigSection
////                }
////
////                record.configs = configProcessor.postProcess(identifier, section)
////            }
////        }
////    }
//}

interface CustomRegistry<T> {
    fun register(key: NamespacedKey, value: T)
    operator fun get(key: NamespacedKey): T?

    companion object {
        operator fun <T> invoke(): CustomRegistry<T> {
            return RegistryImpl()
        }
    }
}

interface ConfigurableRegistry<T> : CustomRegistry<Configurable<T>> {
    val configProcessor: ConfigProcessor
    val registered: Map<NamespacedKey, Configurable<T>>

    fun registerConfig(key: NamespacedKey, value: T)
    fun addConfigurationFile(namespace: String, file: File)
    fun updateConfigs()

    companion object {
        operator fun <T> invoke(processor: ConfigProcessor): ConfigurableRegistry<T> {
            return ConfigurableRegistryImpl(processor)
        }
    }
}

private class RegistryImpl<T> : CustomRegistry<T> {
    val registered: Map<NamespacedKey, T>
        field: MutableMap<NamespacedKey, T> = mutableMapOf()

    override fun register(key: NamespacedKey, value: T) {
        registered[key] = value
    }

    override fun get(key: NamespacedKey): T? {
        return registered[key]
    }
}

private class ConfigurableRegistryImpl<T>(override val configProcessor: ConfigProcessor) : ConfigurableRegistry<T> {
    val configurationFiles: MutableSet<Pair<String, File>> = mutableSetOf()
    override val registered: Map<NamespacedKey, Configurable<T>>
        field: MutableMap<NamespacedKey, Configurable<T>> = mutableMapOf()

    override fun registerConfig(key: NamespacedKey, value: T) {
        registered[key] = Configurable(
            value,
            MemoryConfiguration()
        )
    }

    override fun register(key: NamespacedKey, value: Configurable<T>) {
        registered[key] = value
    }

    override fun addConfigurationFile(namespace: String, file: File) {
        configurationFiles.add(namespace to file)
    }

    override fun updateConfigs() {
        for ((namespace, file) in configurationFiles) {
            val configFile = YamlConfiguration.loadConfiguration(file)

            for (name in configFile.getKeys(false)) {
                val identifier = NamespacedKey.fromString(
                    if (name.contains(':')) name else "$namespace:$name"
                ) ?: run {
                    Log.logger.warn("Identifier $name is invalid. Skipping")
                    continue
                }

                val configurable = registered[identifier] ?: run {
                    Log.logger.warn("Identifier $identifier is not registered. Skipping")
                    continue
                }

                var newConfig = configFile.getConfigurationSection(name)

                if (newConfig == null) {
                    val string = configFile.getString(name) ?: run {
                        Log.logger.warn("Could not read $identifier as string. Skipping")
                        continue
                    }
                    newConfig = MemoryConfiguration()
                    configProcessor.handleStringMapping(identifier, string, newConfig)
                }

                newConfig = configProcessor.postProcess(identifier, newConfig)

                configurable.configs = newConfig
            }
        }
    }

    override operator fun get(key: NamespacedKey): Configurable<T>? {
        return registered[key]
    }

}

fun processCountAndChance(string: String): Pair<Int, Double> {
    val split = string.split(" ")
    var count = 0
    var chance = 100.0

    for (sub in split) {
        if (sub.endsWith("%")) {
            sub.toDoublePercentageOrNull()?.let { chance = it }
        } else {
            sub.toIntOrNull()?.let { count = it }
        }
    }

    return count to chance
}

fun String.toDoublePercentageOrNull(evenIfMissingSign: Boolean = false): Double? {
    val double = (if (this.endsWith("%")) {
        this.substring(0, this.lastIndex).toDoubleOrNull()
    } else if (evenIfMissingSign) {
        this.toDoubleOrNull()
    } else {
        null
    }) ?: return null

    return double / 100.0
}

fun interface ConfigProcessor {
    /**
     * Identifiers are must always be mapped to [ConfigurationSection].
     * In case an identifier is mapped to a string, this function is called to populate [newConfigSection] instead.
     */
    fun handleStringMapping(identifier: NamespacedKey, providedString: String, newConfigSection: ConfigurationSection)

    /**
     * This will be called after a config is loaded. You can use this to mutate [configs] after configs are updated.
     */
    fun postProcess(identifier: NamespacedKey, configs: ConfigurationSection): ConfigurationSection = configs
}

object TraitOrRoleConfigProcessor : ConfigProcessor {
    override fun handleStringMapping(identifier: NamespacedKey, providedString: String, newConfigSection: ConfigurationSection) {
        newConfigSection["samples"] = providedString
    }

    override fun postProcess(identifier: NamespacedKey, configs: ConfigurationSection): ConfigurationSection {
        val samples = configs.getList("samples")

        val samplesList = mutableListOf<Map<String, Any>>()
        if (samples == null) {
            val sampleString = configs.getString("samples") ?: "0 0%"
            val (count, chance) = processCountAndChance(sampleString)

            repeat(count) {
                samplesList.add(mapOf(
                    "count" to 1,
                    "chance" to chance
                ))
            }
        } else {
            for (sample in samples) {
                if (sample == null) {
                    continue
                }

                val (count, chance) = if (sample is Map<*, *>) {
                    val count = sample["count"]?.toString()?.toIntOrNull() ?: continue
                    val chance = sample["chance"]?.toString()?.toDoublePercentageOrNull(true) ?: continue

                    count to chance
                } else if (sample is ConfigurationSection) {
                    val count = sample.getString("count")?.toIntOrNull() ?: continue
                    val chance = sample.getString("chance")?.toDoublePercentageOrNull(true) ?: continue

                    count to chance
                } else {
                    processCountAndChance(sample.toString())
                }

                samplesList.add(mapOf(
                    "count" to count,
                    "chance" to chance
                ))
            }
        }

        configs["samples"] = samplesList

        return configs
    }
}

//val TraitRegistry = ConfigurableItemRegistry<Trait.Settings>(TraitOrRoleConfigProcessor)
//val RoleRegistry = ConfigurableItemRegistry<Role.Settings>(TraitOrRoleConfigProcessor)


data class Configurable<T>(
    val value: T,
    var configs: ConfigurationSection
)

//typealias Registry<T> = MutableMap<Key, T>
//typealias ConfigurableRegistry<T> = MutableMap<Key, Configurable<T>>

object Registries {
    val providerRegistry = CustomRegistry<PersistentProvider.Settings<*>>()
//    val messageProviderRegistry = Registry<MessageProvider.Settings>()
//    val locationProviderRegistry = Registry<LocationProvider.Settings>()
    val roleRegistry = ConfigurableRegistry<Role.Settings>(TraitOrRoleConfigProcessor)
    val traitRegistry = ConfigurableRegistry<Trait.Settings>(TraitOrRoleConfigProcessor)//ConfigurableItemRegistryTrait.Settings>()
}