package io.github.metrolung.traitorgame

import org.bukkit.Location
import kotlin.math.max
import kotlin.math.min

@JvmRecord
data class SessionSettings(
    val bellLocation: Location,

    val timeBetweenMeetingsTicks: Int,
    val discussionTimeTicks: Int,
    val votingTimeTicks: Int,
    val entityDamageFactor: Double,
    val endIfNoEvil: Boolean,

    val waypointUpdateIntervalTicks: Int,

    val chatRange: Double,
    val chatFalloff: Double,
    val blockDampening: Double,

    val traitorCount: Int,
    val passiveNeutralCount: Int,
    val evilNeutralCount: Int,
) {
    companion object {
        fun create(
            plugin: TraitorGamePlugin,
            traitorCount: Int,
            passiveNeutralCount: Int,
            evilNeutralCount: Int,
            bellLocation: Location
        ): SessionSettings {
            val config = plugin.config

            return SessionSettings(
                bellLocation,
                timeBetweenMeetingsTicks = (config.getDouble("gameplay.time-between-meetings") * 20).toInt(),
                discussionTimeTicks = (config.getDouble("gameplay.discussion-time") * 20).toInt(),
                votingTimeTicks = (config.getDouble("gameplay.voting-time") * 20).toInt(),
                entityDamageFactor = config.getDouble("gameplay.entity-damage-factor"),
                endIfNoEvil = config.getBoolean("gameplay.end-if-no-evil"),
                waypointUpdateIntervalTicks = max((config.getDouble("gameplay.waypoint-update-interval") * 20).toInt(), 1),
                chatRange = config.getDouble("chat.range"),
                chatFalloff = config.getDouble("chat.falloff"),
                blockDampening = config.getDouble("chat.block-dampening"),
                traitorCount = traitorCount,
                passiveNeutralCount = passiveNeutralCount,
                evilNeutralCount = evilNeutralCount,
            )
        }
    }
}