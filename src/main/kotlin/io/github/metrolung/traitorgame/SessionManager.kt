package io.github.metrolung.traitorgame

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListenerPriority
import io.github.metrolung.traitorgame.api.Floodgate
import org.bukkit.Server
import org.bukkit.event.HandlerList
import org.bukkit.plugin.Plugin
import org.geysermc.event.PostOrder
import org.geysermc.event.subscribe.Subscribe
import org.geysermc.floodgate.api.event.skin.SkinApplyEvent
import kotlin.collections.set

class SessionManager {
    var oldSession: Session? = null
        private set
    var session: Session? = null
        private set
    val isSessionActive: Boolean
        get() = session != null

    fun startSession(server: Server, plugin: TraitorGamePlugin, configs: SessionSettings) {
        if (this.session == null) {
            val session = Session(server, plugin, this, configs)
            this.session = session
            session.startSession()

            val common = PacketEvents.getAPI().eventManager.registerListener(session, PacketListenerPriority.NORMAL)
            server.pluginManager.registerEvents(session, plugin)
            session.listenerCommon = common
        } else {
            error("Session already active")
        }
    }

    @JvmOverloads
    fun endSession(reason: EndGameReason? = null, quick: Boolean = false) {
        this.session?.let { session ->
            session.listenerCommon?.let { common -> PacketEvents.getAPI().eventManager.unregisterListener(common) }
            HandlerList.unregisterAll(session)
            this.oldSession = session
            this.session = null
            session.onSessionEnd(reason ?: session.determineDefaultEndGameReason(), quick)
            session.deinit()
        }
    }

    @Subscribe
    fun onSkinLoad(event: SkinApplyEvent) {
        session?.onSkinLoad(event)
    }
}
