package io.github.metrolung.traitorgame.communication.actionbar

import com.destroystokyo.paper.event.server.ServerTickEndEvent
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.Session
import io.github.metrolung.traitorgame.colored
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import java.util.UUID

class ActionBarManager(
    var session: Session
) {
    val sections: Map<UUID, Section>
        field: MutableMap<UUID, Section> = mutableMapOf()

    private val overrideSections: MutableMap<Key, Section> = mutableMapOf()

    fun addSection(section: Section) {
        sections[section.uniqueId] = section
        if (section.overrideKey != null) {
            overrideSections[section.overrideKey] = section
        }
    }

    fun newSection(messageProvider: PersistentProvider<MessageProvider> = PersistentProvider.Null(), overrideKey: NamespacedKey? = null): Section {
        if (overrideKey != null) {
            overrideSections[overrideKey]?.let { oldSection -> removeSection(oldSection) }
        }

        val id = UUID.randomUUID()

        val section = Section(
            this,
            id,
            overrideKey = overrideKey,
            timeout = null,
            messageProvider = messageProvider,
            audience = mutableSetOf(),
        )

        if (overrideKey != null) {
            overrideSections[overrideKey] = section
        }

        sections[id] = section

        return section
    }

    fun sendMessage(player: Player, time: Int = 100, overrideKey: NamespacedKey? = null, message: PersistentProvider<MessageProvider>) {
        newSection(overrideKey = overrideKey, messageProvider = message).apply {
            timeout = time
            watch(player.uniqueId)
        }
    }

    fun sendMessage(player: Player, message: Component, time: Int = 100, overrideKey: NamespacedKey? = null) {
        sendMessage(player, time, overrideKey, PersistentProvider.StaticMessage(message))
    }

    fun sendMessage(players: Iterable<Player>, message: PersistentProvider<MessageProvider>, time: Int = 100, overrideKey: NamespacedKey? = null) {
        newSection(
            overrideKey = overrideKey,
            messageProvider = message
        ).apply {
            timeout = time
            for (player in players) {
                watch(player.uniqueId)
            }
        }
    }

    fun sendMessage(players: Iterable<Player>, message: Component, time: Int = 100, overrideKey: NamespacedKey? = null) {
        sendMessage(players, PersistentProvider.StaticMessage(message), time, overrideKey)
    }

    fun removeSection(section: UUID): Section? {
        val section = sections.remove(section) ?: return null
        section.active = false
        if (section.overrideKey != null) {
            overrideSections.remove(section.overrideKey)
        }

        return section
    }

    fun removeSection(section: Section): Section? {
        return removeSection(section.uniqueId)
    }

    fun getSection(id: UUID): Section? {
        return sections[id]
    }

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

    fun tick(event: ServerTickEndEvent) {
        val componentsByPlayer = mutableMapOf<UUID, MutableList<Component>>()

        for (section in sections.values.toList()) {
            section.timeout?.let { timeout ->
                if (timeout <= 0) {
                    removeSection(section)
                }
                section.timeout = timeout - 1
            }

            val component = section.messageProvider.get()?.get(this) ?: continue
            for (playerUuid in section.audience) {
                val components = componentsByPlayer.getOrPut(playerUuid) { mutableListOf() }
                components.add(component)
            }
        }

        session.server.sendActionBar(Component.space())
        for ((playerUuid, sections) in componentsByPlayer) {
            val player = session.server.getPlayer(playerUuid) ?: continue

            if (sections.isNotEmpty()) {
                player.sendActionBar(
                    Component.join(JoinConfiguration.separator(" | ".colored(Colors.LIGHT_GRAY)), sections)
                )
            }
        }
    }
}