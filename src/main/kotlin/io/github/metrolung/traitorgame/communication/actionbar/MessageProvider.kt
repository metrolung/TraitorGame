package io.github.metrolung.traitorgame.communication.actionbar

import io.github.metrolung.traitorgame.communication.waypoints.LocationProvider
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.entity.Player

fun interface MessageProvider {
    fun get(): Component?

    object Null : MessageProvider {
        override fun get() = null
    }
}