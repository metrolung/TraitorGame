package io.github.metrolung.traitorgame

import com.destroystokyo.paper.profile.PlayerProfile
import io.github.metrolung.traitorgame.communication.waypoints.Tracker
import io.papermc.paper.entity.Leashable
import org.bukkit.entity.Entity
import org.bukkit.entity.Interaction
import org.bukkit.entity.Mannequin
import java.util.UUID
import kotlin.time.Instant

class SessionCorpse(
    val player: SessionPlayer,
    val appearance: Appearance,
    val mannequin: Mannequin,
    val interaction: Entity,
    val causeOfDeath: String,
    val timeOfDeath: Instant,
    val killerEntity: UUID?,
    val killerPlayer: SessionPlayer?,
    val contaminators: MutableMap<UUID, Appearance>,
    val tracker: Tracker
) {
    val uniqueId: UUID
        get() = mannequin.uniqueId
}
