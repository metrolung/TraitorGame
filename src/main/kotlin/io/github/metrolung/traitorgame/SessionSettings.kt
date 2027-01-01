package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.data.LocationDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.Location
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import kotlin.math.max
import kotlin.math.min

@JvmRecord
data class SessionSettings(
    val bellLocation: Location,

    val timeBetweenMeetingsTicks: Int,
    val discussionTimeTicks: Int,
    val votingTimeTicks: Int,
    val endIfNoEvil: Boolean,
    val spawnSpreadOut: Boolean,
    val preMeetingGracePeriod: Boolean,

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
                endIfNoEvil = config.getBoolean("gameplay.end-if-no-evil"),
                spawnSpreadOut = config.getBoolean("gameplay.spawn-spread-out"),
                preMeetingGracePeriod = config.getBoolean("gameplay.pre-meeting-grace-period"),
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

    object DataType : PersistentDataType<PersistentDataContainer, SessionSettings> {
        val bellLocationKey = PersistentDataKey.of(key("bell_location"), LocationDataType)

        val timeBetweenMeetingsTicksKey = PersistentDataKey.of(key("time_between_meetings_ticks"), PersistentDataType.INTEGER)
        val discussionTimeTicksKey = PersistentDataKey.of(key("discussion_time_ticks"), PersistentDataType.INTEGER)
        val votingTimeTicksKey = PersistentDataKey.of(key("voting_time_ticks"), PersistentDataType.INTEGER)
        val endIfNoEvilKey = PersistentDataKey.of(key("end_if_no_evil"), PersistentDataType.BOOLEAN)
        val spawnSpreadOutKey = PersistentDataKey.of(key("spawn_spread_out"), PersistentDataType.BOOLEAN)
        val preMeetingGracePeriodKey = PersistentDataKey.of(key("pre_meeting_grace_period"), PersistentDataType.BOOLEAN)

        val waypointUpdateIntervalTicksKey = PersistentDataKey.of(key("waypoint_update_interval_ticks"), PersistentDataType.INTEGER)

        val chatRangeKey = PersistentDataKey.of(key("chat_range"), PersistentDataType.DOUBLE)
        val chatFalloffKey = PersistentDataKey.of(key("chat_falloff"), PersistentDataType.DOUBLE)
        val blockDampeningKey = PersistentDataKey.of(key("block_dampening"), PersistentDataType.DOUBLE)

        val traitorCountKey = PersistentDataKey.of(key("traitor_count"), PersistentDataType.INTEGER)
        val passiveNeutralCountKey = PersistentDataKey.of(key("passive_neutral_count"), PersistentDataType.INTEGER)
        val evilNeutralCountKey = PersistentDataKey.of(key("evil_neutral_count"), PersistentDataType.INTEGER)

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = SessionSettings::class.java

        override fun toPrimitive(
            complex: SessionSettings,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[bellLocationKey] = complex.bellLocation

            pdc[timeBetweenMeetingsTicksKey] = complex.timeBetweenMeetingsTicks
            pdc[discussionTimeTicksKey] = complex.discussionTimeTicks
            pdc[votingTimeTicksKey] = complex.votingTimeTicks
            pdc[endIfNoEvilKey] = complex.endIfNoEvil
            pdc[spawnSpreadOutKey] = complex.spawnSpreadOut
            pdc[preMeetingGracePeriodKey] = complex.preMeetingGracePeriod

            pdc[waypointUpdateIntervalTicksKey] = complex.waypointUpdateIntervalTicks

            pdc[chatRangeKey] = complex.chatRange
            pdc[chatFalloffKey] = complex.chatFalloff
            pdc[blockDampeningKey] = complex.blockDampening

            pdc[traitorCountKey] = complex.traitorCount
            pdc[passiveNeutralCountKey] = complex.passiveNeutralCount
            pdc[evilNeutralCountKey] = complex.evilNeutralCount

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): SessionSettings {
            return SessionSettings(
                bellLocation = primitive[bellLocationKey]!!,
                timeBetweenMeetingsTicks = primitive[timeBetweenMeetingsTicksKey]!!,
                discussionTimeTicks = primitive[discussionTimeTicksKey]!!,
                votingTimeTicks = primitive[votingTimeTicksKey]!!,
                endIfNoEvil = primitive[endIfNoEvilKey]!!,
                spawnSpreadOut = primitive[spawnSpreadOutKey]!!,
                preMeetingGracePeriod = primitive[preMeetingGracePeriodKey]!!,
                waypointUpdateIntervalTicks = primitive[waypointUpdateIntervalTicksKey]!!,
                chatRange = primitive[chatRangeKey]!!,
                chatFalloff = primitive[chatFalloffKey]!!,
                blockDampening = primitive[blockDampeningKey]!!,
                traitorCount = primitive[traitorCountKey]!!,
                passiveNeutralCount = primitive[passiveNeutralCountKey]!!,
                evilNeutralCount = primitive[evilNeutralCountKey]!!
            )
        }

    }
}