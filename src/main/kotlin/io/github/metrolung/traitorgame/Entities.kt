package io.github.metrolung.traitorgame

import org.bukkit.entity.Entity
import org.bukkit.entity.Item
import org.bukkit.persistence.PersistentDataType
import java.util.UUID

object Entities {

    // Prevent a specific entity from picking up an item
    val NO_PICKUP_BY_KEY = TraitorGamePlugin.key("no_pickup_by")

    // Whether an item can be picked up by a hopper
    val NO_HOPPER_PICKUP_KEY = TraitorGamePlugin.key("no_hopper")

    // Whether an item can merge
    val NO_MERGE_KEY = TraitorGamePlugin.key("no_merge")

    // Pass through interaction events to another entity
    val INTERACTION_PASSTHROUGH_KEY = TraitorGamePlugin.key("passthrough")

    var Item.noPickupBy: UUID?
        set(value) {
            if (value != null) {
                this.persistentDataContainer.set(NO_PICKUP_BY_KEY, PersistentDataType.STRING, value.toString())
            } else {
                this.persistentDataContainer.remove(NO_PICKUP_BY_KEY)
            }
        }
        get() = this.persistentDataContainer.get(NO_PICKUP_BY_KEY, PersistentDataType.STRING)?.let { uuid -> UUID.fromString(uuid) }


    var Item.noHopperPickup: Boolean
        set(value) {
            if (value) {
                this.persistentDataContainer.set(NO_HOPPER_PICKUP_KEY, PersistentDataType.BOOLEAN, true)
            } else {
                this.persistentDataContainer.remove(NO_HOPPER_PICKUP_KEY)
            }
        }
        get() = this.persistentDataContainer.get(NO_HOPPER_PICKUP_KEY, PersistentDataType.BOOLEAN) == true

    var Item.noMerge: Boolean
        set(value) {
            if (value) {
                this.persistentDataContainer.set(NO_MERGE_KEY, PersistentDataType.BOOLEAN, true)
            } else {
                this.persistentDataContainer.remove(NO_MERGE_KEY)
            }
        }
        get() = this.persistentDataContainer.get(NO_MERGE_KEY, PersistentDataType.BOOLEAN) == true

    var Entity.interactionPassthrough: UUID?
        set(value) {
            if (value != null) {
                this.persistentDataContainer.set(INTERACTION_PASSTHROUGH_KEY, PersistentDataType.STRING, value.toString())
            } else {
                this.persistentDataContainer.remove(INTERACTION_PASSTHROUGH_KEY)
            }
        }
        get() = this.persistentDataContainer.get(INTERACTION_PASSTHROUGH_KEY, PersistentDataType.STRING)?.let { uuid -> UUID.fromString(uuid) }
}