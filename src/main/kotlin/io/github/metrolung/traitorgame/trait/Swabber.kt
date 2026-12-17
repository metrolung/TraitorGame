package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Appearance
import io.github.metrolung.traitorgame.ClassKey
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.SessionCorpse
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.item.ItemBuilder
import kotlin.collections.listOf
import kotlin.collections.mutableListOf

class Swabber : Trait {
    override fun isVisible(sessionPlayer: SessionPlayer, cause: Trait.TraitCause): Boolean {
        if (cause is Trait.TraitCause.CausedByTraits) {
            return false
        }
        return super.isVisible(sessionPlayer, cause)
    }

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(SWAB.apply { amount = 8 })
        }
    }

    sealed interface DNASample {
        val appearance: Appearance

        data class IdentifiableSample(override val appearance: Appearance) : DNASample
        data class IdentifiableCorpseSample(val corpse: SessionCorpse) : DNASample {
            override val appearance: Appearance
                get() = corpse.appearance
        }
        data class CorpseSample(val corpse: SessionCorpse, val potentials: List<Appearance>) : DNASample {
            override val appearance: Appearance
                get() = corpse.appearance
        }
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "swab") {
            val samples = event.session.data.getOrPut(SAMPLES_KEY) { mutableListOf() }
            val clickedCorpse = event.session.corpses[event.clickedEntity?.uniqueId]


            val swab = if (event.player.entity.isSneaking && event.clickedEntity == null) {
                val appearance = event.player.getAppearance()

                samples.add(DNASample.IdentifiableSample(appearance))
                event.itemStack.amount -= 1

                if (appearance == event.player.getDefaultAppearance()) {
                    event.player.entity.sendMessage("Swabbed yourself".colored(Colors.MID_GRAY))
                } else {
                    event.player.entity.sendMessage("Swabbed yourself as ${appearance.name}".colored(Colors.MID_GRAY))
                }

                ItemStacks.usedSwab("Swab of ${appearance.name}".component, samples.size - 1)
            } else if (!event.player.entity.isSneaking && event.clickedPlayer != null) {
                val appearance = event.clickedPlayer.getAppearance()
                samples.add(DNASample.IdentifiableSample(appearance))
                event.itemStack.amount -= 1

                event.player.entity.sendMessage("Swabbed ${appearance.name}".colored(Colors.MID_GRAY))

                ItemStacks.usedSwab("Swab of ${appearance.name}".component, samples.size - 1)
            } else if (!event.player.entity.isSneaking && clickedCorpse != null) {
                event.itemStack.amount -= 1

                val contaminators = clickedCorpse.contaminators.values.toList()
                if (contaminators.isNotEmpty()) {
                    samples.add(DNASample.CorpseSample(clickedCorpse, contaminators))
                } else {
                    samples.add(DNASample.IdentifiableCorpseSample(clickedCorpse))
                }

                event.player.entity.sendMessage("Swabbed ${clickedCorpse.appearance.name}'s corpse".colored(Colors.MID_GRAY))

                ItemStacks.usedSwab(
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

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SAMPLES_KEY = ClassKey<MutableList<DNASample>>(TraitorGamePlugin.key("samples"))

        val SWAB: ItemStack
            get() = ItemStack.of(Material.WHITE_DYE).apply {
                this.setData(DataComponentTypes.ITEM_NAME, "Swab".component)
                this.setData(DataComponentTypes.ITEM_MODEL, NamespacedKey.minecraft("bone"))
                this.lore(listOf("Click a player to swab them".colored(Colors.VERY_YELLOW)))
                this.special = "swab"
                this.isConcealed = true
            }


        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("swabber"),
            name = "Swabber",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.BOOK),
            descriptionProvider = { "You can swab corpses." },
            provider = { Swabber() }
        )
    }
}