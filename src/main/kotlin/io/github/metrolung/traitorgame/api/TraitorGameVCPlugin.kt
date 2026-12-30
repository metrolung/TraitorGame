package io.github.metrolung.traitorgame.api

import de.maxhenkel.voicechat.api.BukkitVoicechatService
import de.maxhenkel.voicechat.api.VoicechatApi
import de.maxhenkel.voicechat.api.VoicechatPlugin
import de.maxhenkel.voicechat.api.events.EventRegistration
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent
import io.github.metrolung.traitorgame.Log
import io.github.metrolung.traitorgame.NAMESPACE
import java.util.UUID
import kotlin.getValue

internal object VoiceChat {
    val serviceClass: Class<BukkitVoicechatService>? by lazy {
        try {
            BukkitVoicechatService::class.java
        } catch (_: NoClassDefFoundError) {
            null
        } catch (_: ClassNotFoundException) {
            null
        }
    }

    private val mutedPlayers = mutableSetOf<UUID>()

    fun setPlayerMuted(uuid: UUID, muted: Boolean = true) {
        if (muted) {
            mutedPlayers.add(uuid)
        } else {
            mutedPlayers.remove(uuid)
        }
    }

    internal class TraitorGameVCPlugin : VoicechatPlugin {
        override fun getPluginId(): String {
            return NAMESPACE
        }

        override fun initialize(api: VoicechatApi?) {
            Log.logger.info("Traitor game voice chat plugin initialized")
        }

        override fun registerEvents(registration: EventRegistration) {
            registration.registerEvent(MicrophonePacketEvent::class.java) { event ->
                val senderConnection = event.senderConnection ?: return@registerEvent
                val senderUuid = senderConnection.player.uuid

                if (senderUuid in mutedPlayers && event.isCancellable) {
                    event.cancel()
                }
            }
        }
    }
}