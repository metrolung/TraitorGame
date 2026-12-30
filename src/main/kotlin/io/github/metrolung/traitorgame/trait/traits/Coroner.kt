package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID
import kotlin.collections.get
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlin.time.toDuration

data class Coroner(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(MAGNIFYING_GLASS)
        }
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "magnifying_glass") {
            event.handle()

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

            event.isAnimated = true

            event.player.entity.sendMessage(Component.text {
                it.append(deathInteraction.component)
                it.append(" | ".colored(Colors.MID_GRAY))
                it.append("~${minutesSince} ago".component)
                it.append(" | ".colored(Colors.MID_GRAY))
                it.append(corpse.causeOfDeath.component)
            })
        }
    }

    companion object {
        val MAGNIFYING_GLASS: ItemStack
            get() = ItemStack.of(Material.SPYGLASS).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Magnifying Glass"))
                this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                this.setData(DataComponentTypes.ITEM_MODEL, key("magnifying_glass"))
                this.lore(listOf("Right click a body to investigate it".colored(Colors.LORE)))
                this.special = "magnifying_glass"
                this.traitItem = SETTINGS.key
                this.isEphemeral = true
                this.isBound = true
            }

        val SETTINGS = Trait.Settings(
            key = key("coroner"),
            name = "Coroner",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.SPYGLASS),
            descriptionProvider = { "You can identify cause of death." },
            provider = ::Coroner
        )
    }
}