package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.trait.Trait
import net.kyori.adventure.key.InvalidKeyException
import net.kyori.adventure.key.Key
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.MemoryConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.Plugin
import java.io.File


class ConfigurableItemRegistry<T>(
    val parseOneLiner: ((String) -> ConfigurationSection?)? = null
) {
    data class RegisteredRecord<T>(
        val value: T,
        var configs: ConfigurationSection
    )

    private val configurationFiles: MutableMap<String, File> = mutableMapOf()
    val configurations: Map<String, ConfigurationSection>
        field: MutableMap<String, ConfigurationSection> = mutableMapOf()
    val registered: Map<Key, RegisteredRecord<T>>
        field: MutableMap<Key, RegisteredRecord<T>> = mutableMapOf()

    operator fun get(key: Key): RegisteredRecord<T>? {
        return registered[key]
    }

    fun getConfig(key: Key): ConfigurationSection? {
        return registered[key]?.configs
    }

    operator fun iterator(): Iterator<Map.Entry<Key, RegisteredRecord<T>>> {
        return registered.asIterable().iterator()
    }

    fun setConfigFile(plugin: Plugin, file: File) {
        configurationFiles[plugin.namespace()] = file
        updateConfigs()
    }

    fun register(key: Key, value: T) {
        registered[key] = RegisteredRecord(value, MemoryConfiguration())
    }

    fun updateConfigs() {
        for ((namespace, file) in configurationFiles) {
            configurations[namespace] = YamlConfiguration.loadConfiguration(file)
        }

        for ((namespace, config) in configurations) {
            for (name in config.getKeys(false)) {
                val key = try {
                    if (name.contains(':')) Key.key(name) else Key.key(namespace, name)
                } catch (_: InvalidKeyException) {
                    continue
                }

                val record = registered[key] ?: continue
                var section = config.getConfigurationSection(name)

                if (section == null) {
                    val s = config.getString(name) ?: continue
                    section = parseOneLiner?.invoke(s) ?: continue
                }

                record.configs = section
            }
        }
    }
}

fun traitOrRoleOneLiner(string: String): ConfigurationSection {
    var chance = 0.0
    var min = 0
    var max = 1

    val split = string.split(" ")
    for (sub in split) {
        try {
            if (sub.endsWith("%")) {
                chance = sub.substring(0, sub.length - 2).toDouble()
            } else if (sub.contains("..")) {
                val minAndMax = sub.split("..")
                min = minAndMax[0].toInt()
                max = minAndMax[1].toInt()
            } else {
                max = sub.toInt()
            }
        } catch (_: NumberFormatException) {
            continue
        }
    }

    val config = MemoryConfiguration()

    config.set("amount", "${min}..${max}")
    config.set("chance", chance)

    return config
}

val TraitRegistry = ConfigurableItemRegistry<Trait.Settings>(::traitOrRoleOneLiner)
val RoleRegistry = ConfigurableItemRegistry<Role.Settings>(::traitOrRoleOneLiner)
//class Registry {
//    val traits: MutableMap<Key, Trait.Settings> = mutableMapOf()
//    val roles: MutableMap<Key, Role.Settings> = mutableMapOf()
//
//    fun registerTrait() {
//
//    }
//
//    fun reload() {
//
//    }
//}