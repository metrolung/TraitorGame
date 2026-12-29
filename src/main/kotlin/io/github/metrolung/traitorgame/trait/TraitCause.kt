package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.key
import io.papermc.paper.persistence.PersistentDataKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.UUID

sealed interface TraitCause : Comparable<TraitCause> {
    /**
     * Ordering is used for when the trait is sent to the player, so related traits are grouped together.
     */
    val orderTier: Double
        get() = 0.0

    val type: String

    override fun compareTo(other: TraitCause): Int {
        return this.orderTier.compareTo(other.orderTier)
    }

    object Unspecified : TraitCause {
        override val type: String
            get() = "unspecified"
    }
    object AssignedToAll : TraitCause {
        override val type: String
            get() = "assigned_to_all"
    }
    object Primary : TraitCause {
        override val orderTier: Double
            get() = -1.0

        override val type: String
            get() = "primary"
    }
    object Death : TraitCause {
        override val type: String
            get() = "death"
    }
    object CausedByRole : TraitCause {
        override val orderTier: Double
            get() = 1.0

        override val type: String
            get() = "caused_by_role"
    }
    data class CausedByTrait(val traitId: UUID) : TraitCause {
        override val orderTier: Double
            get() = 2.0

        override val type: String
            get() = "caused_by_trait"

        override fun compareTo(other: TraitCause): Int {
            if (other is CausedByTrait) {
                return this.traitId.compareTo(other.traitId)
            }

            return super.compareTo(other)
        }
    }

    object DataType : PersistentDataType<PersistentDataContainer, TraitCause> {
        val TYPE_KEY = PersistentDataKey.of(key("type"), PersistentDataType.STRING)
        val TRAIT_ID_KEY = PersistentDataKey.of(key("trait_id"), UUIDDataType)

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = TraitCause::class.java

        override fun toPrimitive(
            complex: TraitCause,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[TYPE_KEY] = complex.type

            when (complex) {
                is CausedByTrait -> {
                    pdc[TRAIT_ID_KEY] = complex.traitId
                }
                else -> {}
            }
            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): TraitCause {
            val type = primitive[TYPE_KEY]!!

            when (type) {
                "unspecified" -> return Unspecified
                "assigned_to_all" -> return AssignedToAll
                "primary" -> return Primary
                "death" -> return Death
                "caused_by_role" -> return CausedByRole
                "caused_by_trait" -> {
                    val traitId = primitive[TRAIT_ID_KEY]!!
                    return CausedByTrait(traitId)
                }
                else -> error("Unexpected trait cause $type")
            }
        }


    }
//
//        data class CausedByTraits(val traits: MutableList<Trait>) : TraitCause {
//            override val orderTier: Int
//                get() = 3
//
//            override fun compareTo(other: TraitCause): Int {
//                if (other is CausedByTraits) {
//                    val thisTrait0 = traits.getOrNull(0) ?: return 1
//                    val otherTrait0 = other.traits.getOrNull(0) ?: return -1
//                    return thisTrait0.settings.name.compareTo(otherTrait0.settings.name)
//                }
//
//                return super.compareTo(other)
//            }
//        }
}