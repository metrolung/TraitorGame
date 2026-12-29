package io.github.metrolung.traitorgame

import com.xxmicloxx.NoteBlockAPI.model.Song
import com.xxmicloxx.NoteBlockAPI.utils.NBSDecoder
import net.kyori.adventure.resource.ResourcePackInfo
import net.kyori.adventure.resource.ResourcePackRequest
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.Plugin
import org.geysermc.event.subscribe.Subscribe
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineResourcePacksEvent
import org.geysermc.geyser.api.pack.PackCodec
import org.geysermc.geyser.api.pack.ResourcePack
import java.io.File
import java.net.URI
import kotlin.random.Random

class ResourcePackManager(val plugin: Plugin) : Listener {
    val songsFolder = File(plugin.dataFolder, "songs")
    val songCache = mutableMapOf<String, Song>()

    fun listSongNames(): List<String> {
        val files = songsFolder.listFiles() ?: return emptyList()

        return files.mapTo(mutableListOf()) { it.name }
    }

    fun listCachedSongNames(): List<String> {
        return songCache.keys.toList()
    }

    fun randomSong(random: Random = Random): Song? {
        return songCache.values.randomOrNull()
    }

    fun loadSong(name: String): Song {
        return songCache.getOrPut(name) {
            val songFile = File(songsFolder, name)
            val song = NBSDecoder.parse(songFile)
            song
        }
    }

    fun loadSongs() {
        for (song in listSongNames()) {
            loadSong(song)
        }
    }

    @Subscribe
    fun onDefineResourcePack(event: GeyserDefineResourcePacksEvent) {
        val pack = ResourcePack.create(PackCodec.path(plugin.dataPath.resolve("InstrumentsBE.mcpack")))

        event.register(pack)
    }

    var cachedResourcePackInfo: ResourcePackInfo? = null

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        if (cachedResourcePackInfo == null)
            cachedResourcePackInfo = ResourcePackInfo.resourcePackInfo()
                .uri(URI.create("https://github.com/metrolung/TraitorGame/raw/refs/heads/develop/TGResources.zip"))
                .computeHashAndBuild()
                .join()

        val request = ResourcePackRequest.resourcePackRequest()
            .packs(cachedResourcePackInfo!!)
            .prompt("Please download required resources".component)
            .required(true)
            .build()

        event.player.sendResourcePacks(request)
    }
}