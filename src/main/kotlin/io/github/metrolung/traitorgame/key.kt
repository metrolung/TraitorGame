package io.github.metrolung.traitorgame

import com.github.retrooper.packetevents.resources.ResourceLocation
import org.bukkit.NamespacedKey


internal const val NAMESPACE = "traitorgame"

internal fun key(s: String) = NamespacedKey(NAMESPACE, s)
internal fun resource(s: String) = ResourceLocation(NAMESPACE, s)