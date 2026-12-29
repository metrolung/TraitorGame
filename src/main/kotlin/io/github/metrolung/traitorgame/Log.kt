package io.github.metrolung.traitorgame

import org.bukkit.Bukkit
import org.slf4j.Logger

object Log {
    var logger: Logger = org.slf4j.LoggerFactory.getLogger(Bukkit.getLogger().name)
}