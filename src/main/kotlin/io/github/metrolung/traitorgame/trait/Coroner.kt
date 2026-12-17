package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.item.ItemBuilder
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlin.time.toDuration

class Coroner : Trait {
    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(MAGNIFIER)
        }
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "magnifier") {
            event.handleAndCancel()

            val corpse = event.session.corpses[event.clickedEntity?.uniqueId] ?: return

            val timeSince = Clock.System.now().minus(corpse.timeOfDeath)
            val minutesSince = (timeSince.inWholeMinutes + 1).toDuration(DurationUnit.MINUTES)

            val deathInteraction = if (corpse.killerPlayer != null) {
                "Player \uD83D\uDDE1 ${corpse.appearance.name}"
            } else if (corpse.killerEntity != null) {
                "Mob ☠ ${corpse.appearance.name}"
            } else {
                "☠ ${corpse.appearance.name}"
            }

            event.player.entity.sendMessage(Component.text {
                it.append(deathInteraction.component)
                it.append(" | ".colored(Colors.MID_GRAY))
                it.append("~${minutesSince} ago".component)
                it.append(" | ".colored(Colors.MID_GRAY))
                it.append(corpse.causeOfDeath.component)
            })
        }
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val MAGNIFIER: ItemStack
            get() = ItemStack.of(Material.SPYGLASS).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Magnifier"))
                this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                this.special = "magnifier"
                this.isConcealed = true
                this.traitItem = SETTINGS.key
                this.isEphemeral = true
                this.isBound = true
            }

        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("coroner"),
            name = "Coroner",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.SPYGLASS),
            descriptionProvider = { "You can identify cause of death." },
            provider = { Coroner() }
        )
    }
}