package io.github.metrolung.traitorgame.data

import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType

typealias CustomDataType<C> = PersistentDataType<PersistentDataContainer, C>