package io.github.metrolung.traitorgame

import com.destroystokyo.paper.profile.PlayerProfile
import com.destroystokyo.paper.profile.ProfileProperty
import io.papermc.paper.datacomponent.item.ResolvableProfile
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.nio.ByteBuffer
import kotlin.ByteArray
import kotlin.String

data class Skin(val value: String, val signature: String? = null) {
//    fun toProfile(baseProfile: PlayerProfile): PlayerProfile {
//        val profile = baseProfile ?: server.createProfile(null, null)
//        profile.setProperty(ProfileProperty("textures", value, signature))
////        profile.setProperties(getProperties())
//        return profile
//    }

    fun toResolvableProfile(): ResolvableProfile {
        return ResolvableProfile.resolvableProfile().addProperties(getProperties()).build()
    }

    fun getProperties(): Set<ProfileProperty> {
        return setOf(ProfileProperty("textures", value, signature))
    }

    object DataType : PersistentDataType<PersistentDataContainer, Skin> {
        val valueKey = PersistentDataKey.of(key("value"), PersistentDataType.STRING)
        val signatureKey = PersistentDataKey.of(key("signature"), PersistentDataType.STRING)

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Skin::class.java

        override fun toPrimitive(
            complex: Skin,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[valueKey] = complex.value
            if (complex.signature != null) {
                pdc[signatureKey] = complex.signature
            }

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Skin {
            return Skin(
                value = primitive[valueKey]!!,
                signature = primitive[signatureKey]
            )
        }

    }

    companion object {
        fun fromProfile(profile: PlayerProfile): Skin {
            for (property in profile.properties) {
                if (property.name == "textures") {
                    return Skin(property.value, property.signature)
                }
            }

            return Skin("", null)
        }

        fun fromPlayer(player: Player): Skin {
            return fromProfile(player.playerProfile)
        }
    }
}