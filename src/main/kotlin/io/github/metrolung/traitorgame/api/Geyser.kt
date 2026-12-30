package io.github.metrolung.traitorgame.api

import org.geysermc.floodgate.api.FloodgateApi
import org.geysermc.geyser.api.GeyserApi
import java.util.UUID

internal object Geyser {
    val api: GeyserApi? by lazy {
        try {
            GeyserApi.api()
        } catch (_: NoClassDefFoundError) {
            null
        } catch (_: ClassNotFoundException) {
            null
        }
    }

    fun isGeyserPlayer(uniqueId: UUID) = Geyser.api?.isBedrockPlayer(uniqueId) ?: false
}