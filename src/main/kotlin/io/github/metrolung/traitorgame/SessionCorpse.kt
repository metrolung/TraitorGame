package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.communication.waypoints.Tracker
import io.github.metrolung.traitorgame.communication.waypoints.WaypointManager
import io.github.metrolung.traitorgame.data.InstantDataType
import io.github.metrolung.traitorgame.data.ListDataType
import io.github.metrolung.traitorgame.data.OptionalDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.entity.Entity
import org.bukkit.entity.Interaction
import org.bukkit.entity.Mannequin
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.UUID
import kotlin.jvm.optionals.getOrNull
import kotlin.time.Instant

class SessionCorpse(
    val player: SessionPlayer,
    val appearance: Appearance,
    var mannequin: Mannequin,
    var interaction: Entity,
    val causeOfDeath: String,
    val timeOfDeath: Instant,
    val killerEntity: UUID?,
    val killerPlayer: SessionPlayer?,
    val contaminatorAppearances: MutableMap<UUID, Appearance>,
    val tracker: Tracker
) {
    val uniqueId: UUID
        get() = mannequin.uniqueId


    class DataType(val session: Session) : PersistentDataType<PersistentDataContainer, SessionCorpse> {
        companion object {
            fun playerKey(session: Session) = PersistentDataKey.of(key("player"), SessionPlayer.RefDataType(session))
            val appearanceKey = PersistentDataKey.of(key("appearance"), Appearance.DataType)
            val mannequinKey = PersistentDataKey.of(key("mannequin"), UUIDDataType)
            val interactionKey = PersistentDataKey.of(key("interaction"), UUIDDataType)
            val causeOfDeathKey = PersistentDataKey.of(key("cause_of_death"), PersistentDataType.STRING)
            val timeOfDeathKey = PersistentDataKey.of(key("time_of_death"), InstantDataType)
            val killerEntityKey = PersistentDataKey.of(key("killer_entity"), OptionalDataType(UUIDDataType))
            fun killerPlayerKey(session: Session) = PersistentDataKey.of(
                key("killer_player"),
                OptionalDataType(SessionPlayer.RefDataType(session))
            )
            val contaminatorAppearancesKey = PersistentDataKey.of(
                key("contaminator_appearances"),
                ListDataType(Appearance.DataType)
            )
            fun trackerKey(manager: WaypointManager) = PersistentDataKey.of(key("tracker"), Tracker.RefDataType(manager))
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = SessionCorpse::class.java

        override fun toPrimitive(
            complex: SessionCorpse,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[playerKey(session)] = complex.player
            pdc[appearanceKey] = complex.appearance
            pdc[mannequinKey] = complex.mannequin.uniqueId
            pdc[interactionKey] = complex.interaction.uniqueId
            pdc[causeOfDeathKey] = complex.causeOfDeath
            pdc[timeOfDeathKey] = complex.timeOfDeath
            pdc[killerEntityKey] = complex.killerEntity.optional()
            pdc[killerPlayerKey(session)] = complex.killerPlayer.optional()
            pdc[contaminatorAppearancesKey] = complex.contaminatorAppearances.values.toMutableList()
            pdc[trackerKey(session.waypointManager)] = complex.tracker

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): SessionCorpse {
            val sessionCorpse = SessionCorpse(
                player = primitive[playerKey(session)]!!,
                appearance = primitive[appearanceKey]!!,
                mannequin = session.server.getEntity(primitive[mannequinKey]!!) as Mannequin,
                interaction = session.server.getEntity(primitive[interactionKey]!!) as Interaction,
                causeOfDeath = primitive[causeOfDeathKey]!!,
                timeOfDeath = primitive[timeOfDeathKey]!!,
                killerEntity = primitive[killerEntityKey]!!.getOrNull(),
                killerPlayer = primitive[killerPlayerKey(session)]!!.getOrNull(),
                contaminatorAppearances = primitive[contaminatorAppearancesKey]!!.associateByTo(mutableMapOf(), Appearance::uuid),
                tracker = primitive[trackerKey(session.waypointManager)]!!
            )

            return sessionCorpse
        }

    }
}