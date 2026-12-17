package io.github.metrolung.traitorgame.communication.actionbar

import com.destroystokyo.paper.event.server.ServerTickEndEvent
import com.github.retrooper.packetevents.util.Either
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.colored
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import org.bukkit.Server
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import java.util.UUID

class ActionBarManager(
    val server: Server
) : Listener {
    private val sections: MutableMap<UUID, Section> = mutableMapOf()
//    private val sectionsByIdentifier: MutableMap<Key, Section> = mutableMapOf()

    fun newSection(messageProvider: MessageProvider = MessageProvider.Null): Section {
//        if (key != null) {
//            getSection(key)?.let { section ->
//                section.messageProvider = messageProvider
//                return section
//            }
//        }

        val id = UUID.randomUUID()

        val section = Section(
            this,
            id,
//            identifier = key,
            timeout = null,
            messageProvider = messageProvider,
            audience = mutableSetOf(),
        )

        sections[id] = section
//        if (key != null) {
//            sectionsByIdentifier[key] = section
//        }

        return section
    }

    fun sendMessage(player: Player, time: Int = 100, message: MessageProvider) {
        newSection(messageProvider = message).apply {
            timeout = time
            watch(player.uniqueId)
        }
    }

    fun sendMessage(player: Player, message: Component, time: Int = 100) {
        sendMessage(player, time) { message }
    }

    fun sendMessage(players: Iterable<Player>, time: Int = 100, message: MessageProvider) {
        newSection(messageProvider = message).apply {
            timeout = time
            for (player in players) {
                watch(player.uniqueId)
            }
        }
    }

    fun sendMessage(players: Iterable<Player>, message: Component, time: Int = 100) {
        sendMessage(players, time) { message }
    }

    fun removeSection(section: UUID): Section? {
        val section = sections.remove(section) ?: return null
//        sectionsByIdentifier.remove(section.identifier)
        section.active = false

        return section
    }

    fun removeSection(section: Section): Section? {
        return removeSection(section.uniqueId)
    }

//    fun removeSection(key: Key): Section? {
//        return sectionsByIdentifier[key]?.let { section ->
//            removeSection(section)
//        }
//    }

    fun getSection(id: UUID): Section? {
        return sections[id]
    }

//    fun getSection(key: Key): Section? {
//        return sectionsByIdentifier[key]
//    }

    fun unwatchSection(player: UUID, section: Section, removeIfNoWatchers: Boolean = false) {
        if (!section.audience.contains(player)) {
            return
        }

        section.audience.remove(player)

        if (section.audience.isEmpty() && removeIfNoWatchers) {
            removeSection(section)
        }
    }

    fun watchSection(player: UUID, section: Section) {
        if (section.audience.contains(player)) {
            return
        }

        section.audience.add(player)
    }

    fun unwatchAllSections(player: UUID, removeIfNoWatchers: Boolean = false) {
        for (section in sections.values.toList()) {
            unwatchSection(player, section, removeIfNoWatchers)
        }
    }

    @EventHandler
    fun tick(event: ServerTickEndEvent) {
        val componentsByPlayer = mutableMapOf<UUID, MutableList<Component>>()

        for (section in sections.values.toList()) {
            section.timeout?.let { timeout ->
                if (timeout <= 0) {
                    removeSection(section)
                }
                section.timeout = timeout - 1
            }

            val component = section.messageProvider.get() ?: continue
            for (playerUuid in section.audience) {
                val components = componentsByPlayer.getOrPut(playerUuid) { mutableListOf() }
                components.add(component)
            }
        }

        server.sendActionBar(Component.space())
        for ((playerUuid, sections) in componentsByPlayer) {
            val player = server.getPlayer(playerUuid) ?: continue

            if (sections.isNotEmpty()) {
                player.sendActionBar(
                    Component.join(JoinConfiguration.separator(" | ".colored(Colors.LIGHT_GRAY)), sections)
                )
            }
        }
    }
}