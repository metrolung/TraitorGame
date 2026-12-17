package io.github.metrolung.traitorgame.communication.waypoints

import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffectType
import java.util.UUID

fun interface LocationProvider {
    fun get(viewer: Player): Location?

    class Entity(val uniqueId: UUID) : LocationProvider {
        override fun get(viewer: Player): Location? {
            val tracked = viewer.server.getEntity(uniqueId) ?: return null

            if (viewer.gameMode == GameMode.CREATIVE || viewer.gameMode == GameMode.SPECTATOR) {
                return tracked.location
            }

            if (tracked.isInvisible) {
                return null
            }

            if (tracked is Player && tracked.gameMode == GameMode.SPECTATOR) {
                return null
            }

            if (tracked is LivingEntity && tracked.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                return null
            }

            if (!viewer.canSee(tracked)) {
                return null
            }

            return tracked.location
        }
    }

    object Null : LocationProvider {
        override fun get(viewer: Player) = null
    }
}