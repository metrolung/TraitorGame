package io.github.metrolung.traitorgame.api

import org.geysermc.floodgate.api.FloodgateApi
import org.geysermc.geyser.api.GeyserApi
import java.util.UUID

object Geyser {
    val api: GeyserApi? by lazy {
        try {
            GeyserApi.api()
        } catch (_: ClassNotFoundException) {
            null
        }
    }

    fun isGeyserPlayer(uniqueId: UUID) = Geyser.api?.isBedrockPlayer(uniqueId) ?: false
}