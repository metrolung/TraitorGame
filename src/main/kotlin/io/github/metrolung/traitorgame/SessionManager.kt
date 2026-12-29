package io.github.metrolung.traitorgame

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListenerPriority
import io.github.metrolung.traitorgame.api.Floodgate
import io.github.metrolung.traitorgame.data.MutableDataContainer
import org.bukkit.Server
import org.bukkit.event.HandlerList
import org.bukkit.plugin.Plugin
import org.geysermc.event.PostOrder
import org.geysermc.event.subscribe.Subscribe
import org.geysermc.floodgate.api.event.skin.SkinApplyEvent
import kotlin.collections.set

class SessionManager(
    val plugin: TraitorGamePlugin,
) {
    var oldSession: Session? = null
        private set
    var session: Session? = null
        private set
    val isSessionActive: Boolean
        get() = session != null


    fun saveSession(): Boolean {
        val session = this.session ?: return false

        plugin.server.respawnWorld.persistentDataContainer.set(
            key("saved_session"),
            Session.DataType(this),
            session
        )

        this.oldSession = session
        this.session = null

        session.listenerCommon?.let { common -> PacketEvents.getAPI().eventManager.unregisterListener(common) }
        HandlerList.unregisterAll(session)

        session.deinit()

        return true
    }

    fun loadSession(server: Server): Boolean {
        if (this.session != null) {
            return false
        }

        val session = plugin.server.respawnWorld.persistentDataContainer.get(
            key("saved_session"),
            Session.DataType(this)
        ) ?: error("could not load session")

        session.listenerCommon = PacketEvents.getAPI().eventManager.registerListener(session, PacketListenerPriority.NORMAL)
        server.pluginManager.registerEvents(session, plugin)

        this.session = session

        return true
    }

    fun startSession(server: Server, configs: SessionSettings): Boolean {
        if (this.session != null) {
            return false
        }

        val session = Session(server, plugin, this, configs, MutableDataContainer())

        session.listenerCommon = PacketEvents.getAPI().eventManager.registerListener(session, PacketListenerPriority.NORMAL)
        server.pluginManager.registerEvents(session, plugin)

        this.session = session

        session.startSession()

        return true
    }

    @JvmOverloads
    fun endSession(reason: EndGameReason? = null, quick: Boolean = false): Boolean {
        val session = this.session ?: return false

        this.oldSession = session
        this.session = null

        session.listenerCommon?.let { common -> PacketEvents.getAPI().eventManager.unregisterListener(common) }
        HandlerList.unregisterAll(session)

        session.onSessionEnd(reason ?: session.determineDefaultEndGameReason(), quick)

        session.deinit()

        return true
    }

    @Subscribe
    fun onSkinLoad(event: SkinApplyEvent) {
        session?.onSkinLoad(event)
    }
}
