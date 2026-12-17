package io.github.metrolung.traitorgame

import com.destroystokyo.paper.event.server.ServerTickStartEvent
import org.bukkit.Chunk
import org.bukkit.Server
import org.bukkit.World
import org.bukkit.entity.Entity
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityRemoveEvent
import org.bukkit.event.entity.EntitySpawnEvent
import org.bukkit.event.world.ChunkUnloadEvent
import org.bukkit.event.world.EntitiesUnloadEvent
import java.util.UUID

class ChunkLoader(val plugin: TraitorGamePlugin, val server: Server) : Listener {
    val loaderEntities = mutableSetOf<UUID>()
    val chunkLastLoaded = mutableMapOf<Chunk, Int>()

    fun addEntity(entity: Entity) {
        loaderEntities.add(entity.uniqueId)
    }

    fun removeEntity(entity: Entity) {
        loaderEntities.remove(entity.uniqueId)
    }

    @EventHandler
    fun onEntityRemoved(event: EntityRemoveEvent) {
        removeEntity(event.entity)
    }

    @EventHandler
    fun onChunkUnload(event: EntitiesUnloadEvent) {
        val chunk = event.chunk
        for (entity in event.entities) {
            if (entity.uniqueId in loaderEntities) {
                chunk.addPluginChunkTicket(plugin)
                chunkLastLoaded[chunk] = server.currentTick
            }
        }
    }

    @EventHandler
    fun onTick(event: ServerTickStartEvent) {
        if (event.tickNumber % 20 == 0) {
            chunkLastLoaded.entries.removeAll { (chunk, lastLoaded) ->
                val age = event.tickNumber - lastLoaded

                if (age > 400) {
                    chunk.removePluginChunkTicket(plugin)
                    true
                } else {
                    false
                }
            }
        }
    }
}