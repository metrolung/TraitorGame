package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Appearance
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.data.ListDataType
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID
import kotlin.collections.get
import kotlin.collections.listOf

data class Swabber(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(swab.apply { amount = 8 })
            player.entity.discoverRecipe(key("swab"))
        }
    }

    sealed interface DNASample {
        val appearance: Appearance
        val tag: String

        data class IdentifiableSample(override val appearance: Appearance) : DNASample {
            override val tag: String
                get() = "identifiable"
        }
        data class IdentifiableCorpseSample(override val appearance: Appearance, val corpse: UUID) : DNASample {
            override val tag: String
                get() = "identifiable_corpse"
        }
        data class CorpseSample(override val appearance: Appearance, val corpse: UUID, val contaminators: List<Appearance>) : DNASample {
            override val tag: String
                get() = "corpse"
        }

        object DataType : PersistentDataType<PersistentDataContainer, DNASample> {
            val TAG_KEY = PersistentDataKey.of(key("tag"), PersistentDataType.STRING)
            val APPEARANCE_KEY = PersistentDataKey.of(key("appearance"), Appearance.DataType)
            val CORPSE_KEY = PersistentDataKey.of(key("name"), UUIDDataType)
            val CONTAMINATORS_KEY = PersistentDataKey.of(
                key("contaminators"),
                ListDataType(Appearance.DataType)
            )

            override fun getPrimitiveType() = PersistentDataContainer::class.java
            override fun getComplexType() = DNASample::class.java

            override fun toPrimitive(
                complex: DNASample,
                context: PersistentDataAdapterContext
            ): PersistentDataContainer {
                val pdc = context.newPersistentDataContainer()

                when (complex) {
                    is IdentifiableSample -> {}
                    is IdentifiableCorpseSample -> {
                        pdc.set(CORPSE_KEY, complex.corpse)
                    }
                    is CorpseSample -> {
                        pdc.set(CONTAMINATORS_KEY, complex.contaminators.toMutableList())
                        pdc.set(CORPSE_KEY, complex.corpse)
                    }
                }
                pdc.set(TAG_KEY, complex.tag)
                pdc.set(APPEARANCE_KEY, complex.appearance)

                return pdc
            }

            override fun fromPrimitive(
                primitive: PersistentDataContainer,
                context: PersistentDataAdapterContext
            ): DNASample {
                val tag = primitive.get(TAG_KEY)!!
                val appearance = primitive.get(APPEARANCE_KEY)!!
                when (tag) {
                    "identifiable" -> {
                        return IdentifiableSample(appearance)
                    }
                    "identifiable_corpse" -> {
                        val corpse = primitive.get(CORPSE_KEY)!!
                        return IdentifiableCorpseSample(appearance, corpse)
                    }
                    "corpse" -> {
                        val corpse = primitive.get(CORPSE_KEY)!!
                        val contaminators = primitive.get(CONTAMINATORS_KEY)!!
                        return CorpseSample(appearance, corpse, contaminators)
                    }
                    else -> error("Could not deserialize sample")
                }
            }

        }
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "swab") {
            var samples: MutableList<DNASample> by event.session.data.fieldNotNull(SAMPLES_KEY) { mutableListOf() }
//            val samples = event.session.persistentDataContainer.getOrPut(SAMPLES_KEY) { mutableListOf<DNASample>() }
            val clickedCorpse = event.session.corpses[event.clickedEntity?.uniqueId]

            val swab = if (event.player.entity.isSneaking && event.clickedEntity == null) {
                val appearance = event.player.getAppearance()

                samples += DNASample.IdentifiableSample(appearance)
                event.itemStack.amount -= 1

                if (appearance == event.player.getDefaultAppearance()) {
                    event.player.entity.sendMessage("Swabbed yourself".colored(Colors.MID_GRAY))
                } else {
                    event.player.entity.sendMessage("Swabbed yourself as ${appearance.name}".colored(Colors.MID_GRAY))
                }

                usedSwab("Swab of ${appearance.name}".component, samples.size - 1)
            } else if (!event.player.entity.isSneaking && event.clickedPlayer != null) {
                val appearance = event.clickedPlayer.getAppearance()
                samples += DNASample.IdentifiableSample(appearance)
                event.itemStack.amount -= 1

                event.player.entity.sendMessage("Swabbed ${appearance.name}".colored(Colors.MID_GRAY))

                usedSwab("Swab of ${appearance.name}".component, samples.size - 1)
            } else if (!event.player.entity.isSneaking && clickedCorpse != null) {
                event.itemStack.amount -= 1

                val contaminators = clickedCorpse.contaminatorAppearances.values.toList()
                if (contaminators.isNotEmpty()) {
                    samples += DNASample.CorpseSample(clickedCorpse.appearance, clickedCorpse.uniqueId, contaminators)
                } else {
                    samples += DNASample.IdentifiableCorpseSample(clickedCorpse.appearance, clickedCorpse.uniqueId)
                }

                event.player.entity.sendMessage("Swabbed ${clickedCorpse.appearance.name}'s corpse".colored(Colors.MID_GRAY))

                usedSwab(
                    "Swab of ${clickedCorpse.appearance.name}'s Corpse".component,
                    samples.size - 1
                )
            } else {
                return
            }

            event.player.entity.give(
                listOf(swab),
                true
            )

            event.isAnimated = true
            event.handleAndCancel()
        }
    }

    companion object {
        val SAMPLES_KEY = PersistentDataKey.of(
            key("samples"),
            ListDataType(DNASample.DataType)
        )

        val swab: ItemStack
            get() = ItemStack.of(Material.WHITE_DYE).apply {
                this.setData(DataComponentTypes.ITEM_NAME, "Swab".component)
                this.setData(DataComponentTypes.ITEM_MODEL, key("swab"))
                this.lore(listOf("Click a player to swab them".colored(Colors.VERY_YELLOW)))
                this.traitItem = SETTINGS.key
                this.special = "swab"
                this.isEphemeral = true
                this.isConcealed = true
            }

        val SAMPLE_KEY = key("used_swab")
        fun usedSwab(name: Component, index: Int) = ItemStack.of(Material.WHITE_DYE).apply {
            this.setData(DataComponentTypes.ITEM_NAME, name)
            this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
            this.setData(DataComponentTypes.ITEM_MODEL, key("swab"))
            this.editPersistentDataContainer { pdc ->
                pdc.set(SAMPLE_KEY, PersistentDataType.INTEGER, index)
            }
            this.traitItem = SETTINGS.key
            this.special = "used_swab"
            this.isEphemeral = true
        }


        val SETTINGS = Trait.Settings(
            key = key("swabber"),
            name = "Swabber",
            isVisible = false,
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.BONE),
            descriptionProvider = { "You can swab corpses." },
            provider = ::Swabber
        )
    }
}