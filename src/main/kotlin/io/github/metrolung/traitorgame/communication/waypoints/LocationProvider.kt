package io.github.metrolung.traitorgame.communication.waypoints

import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffectType
import java.util.UUID

fun interface LocationProvider {
    fun get(manager: WaypointManager, viewer: Player): Location?




//    class Settings(
//        val key: NamespacedKey,
//        val provider: (PersistentDataContainer) -> LocationProvider
//    ) {
//        fun register(configurableItemRegistry: Registry<Settings> = Registries.locationProviderRegistry) {
//            configurableItemRegistry.register(this.key, this)
//        }
//    }
}