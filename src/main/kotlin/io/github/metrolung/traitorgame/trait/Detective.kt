package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Appearance
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.api.Floodgate
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.ItemType
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.commons.provider.mutableProvider
import xyz.xenondevs.invui.dsl.ExperimentalDslApi
import xyz.xenondevs.invui.dsl.gui
import xyz.xenondevs.invui.dsl.item
import xyz.xenondevs.invui.dsl.window
import xyz.xenondevs.invui.gui.Gui
import xyz.xenondevs.invui.gui.set
import xyz.xenondevs.invui.inventory.VirtualInventory
import xyz.xenondevs.invui.inventory.event.UpdateReason
import xyz.xenondevs.invui.item.Item
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID
import kotlin.collections.listOf
import kotlin.collections.mutableListOf

class Detective : Trait {
    val identifiedPlayers = mutableSetOf<UUID>()
    val resultGui = Gui.empty(5, 2)

    override fun getAuxiliaryTraits(): List<(SessionPlayer?) -> Trait>
        = super.getAuxiliaryTraits() + listOf(
            { Swabber() },
            { Forensic }
        )

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(SAMPLE_CHECKER)
        }
        identifiedPlayers.add(event.player.uniqueId)
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "sample_checker") {
            event.handleAndCancel()
            openScannerGui(event.player)
            event.isAnimated = true
        }
    }

    @OptIn(ExperimentalDslApi::class)
    fun openScannerGui(player: OnlineSessionPlayer) {
        val session = player.session
        val entity = player.entity

        val itemSample = mutableProvider<Swabber.DNASample?> { null }

        val useSlot = VirtualInventory(1)
        useSlot.addPreUpdateHandler { event ->
            val item = event.newItem
            if (item == null) {
                itemSample.set(null)
                return@addPreUpdateHandler
            }
            val sample = item.persistentDataContainer.get(ItemStacks.SAMPLE_KEY, PersistentDataType.INTEGER)
            if (sample == null) {
                event.isCancelled = true
                return@addPreUpdateHandler
            }
            itemSample.set(session.data.getOrDefault(Swabber.SAMPLES_KEY) { mutableListOf() } [sample])
        }

        window(entity) {
            upperGui by gui(
                "# # # # # # # # #",
                "# . # , , , , , #",
                "# s # , , , , , #",
                "# # # # # # # # #"
            ) {
                title by " ↓ sᴡᴀʙ ↓         Sample Checker".component

                '#' by ItemBuilder(ItemType.WHITE_STAINED_GLASS_PANE)
                    .setName("".component)
                '.' by useSlot
                ',' by resultGui
                's' by item {
                    itemProvider by itemSample.map { sample ->
                        if (sample == null) {
                            ItemBuilder(ItemType.RED_STAINED_GLASS_PANE)
                                .setName("Cannot scan".colored(Colors.VERY_RED))
                        } else {
                            ItemBuilder(ItemType.LIME_STAINED_GLASS_PANE)
                                .setName("Scan".colored(Colors.VERY_GREEN))
                                .setLore(listOf(
                                    "Warning! ".colored(Colors.VERY_RED).append("This consumes the sample!".colored(Colors.WHITE)),
                                ))
                        }
                    }

                    onClick {
                        itemSample.get()?.let { sample ->
                            useSlot.setItem(UpdateReason.SUPPRESSED, 0, null)
                            when (sample) {
                                is Swabber.DNASample.IdentifiableSample -> {
                                    identifiedPlayers.add(sample.appearance.uniqueId)
                                    resultGui.fill(null)
                                    resultGui[0] = Item.simple(ItemStacks.Gui.identifiedPlayer(
                                        sample.appearance.name.colored(Colors.VERY_GREEN),
                                        sample.appearance.skin
                                    ))
                                }
                                is Swabber.DNASample.IdentifiableCorpseSample -> {
                                    identifiedPlayers.add(sample.appearance.uniqueId)
                                    resultGui.fill(null)
                                    resultGui[0] = Item.simple(ItemStacks.Gui.identifiedPlayer(
                                        sample.corpse.appearance.name.colored(Colors.VERY_GREEN),
                                        sample.corpse.appearance.skin
                                    ))
                                }
                                is Swabber.DNASample.CorpseSample -> {
                                    resultGui.fill(null)

                                    val appearances = mutableListOf<Appearance>()
                                    appearances.addAll(sample.potentials)
//                                    appearances.add(sample.corpse.appearance)
                                    while (appearances.size > 10) {
                                        appearances.removeLast()
                                    }

                                    for ((i, appearance) in appearances.withIndex()) {
                                        resultGui[i] = if (identifiedPlayers.contains(appearance.uniqueId)) {
                                            Item.simple(ItemStacks.Gui.identifiedPlayer(appearance.name.component, appearance.skin))
                                        } else {
                                            if (Floodgate.api?.isFloodgatePlayer(player.uniqueId) == true) {
                                                Item.simple(ItemStacks.Gui.unidentifiedPlayerBedrock)
                                            } else {
                                                Item.simple(ItemStacks.Gui.unidentifiedPlayer)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            onClose {
                useSlot.items.first()?.let {
                    entity.give(it)
                }
            }
        }.open()
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SAMPLE_CHECKER: ItemStack
            get() = ItemStack.of(Material.WHITE_SHULKER_BOX).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Sample Checker"))
                this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                this.lore(listOf("Click to open".colored(Colors.VERY_YELLOW)))
                this.special = "sample_checker"
                this.isConcealed = true
                this.traitItem = SETTINGS.key
                this.isEphemeral = true
                this.isBound = true
            }

        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("detective"),
            name = "Detective",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.BOOK),
            descriptionProvider = { "You can identify who contaminated a corpse." },
            provider = { Detective() }
        )
    }
}