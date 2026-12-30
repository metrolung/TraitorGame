package io.github.metrolung.traitorgame.trait.traits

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
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.data.SetDataType
import io.github.metrolung.traitorgame.data.UUIDDataType
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.event.inventory.ItemCraftedEvent
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.event.inventory.CraftItemEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.ItemType
import org.bukkit.persistence.PersistentDataContainer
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

data class Detective(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    var identifiedPlayers by data.fieldNotNull(key("identified_players"), SetDataType(UUIDDataType)) { mutableSetOf() }
    val resultGui = Gui.empty(5, 3)

    override fun getAuxiliaryTraits(): List<Trait.Provider>
        = super.getAuxiliaryTraits() + listOf(
            Swabber.SETTINGS.provider,
            Swabber.SETTINGS.provider
        )

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(SAMPLE_CHECKER)
        }
        identifiedPlayers += event.player.uniqueId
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
            val sample = item.persistentDataContainer.get(Swabber.SAMPLE_KEY, PersistentDataType.INTEGER)
            if (sample == null) {
                event.isCancelled = true
                return@addPreUpdateHandler
            }
            itemSample.set(session.data.getOrElse(Swabber.SAMPLES_KEY) { mutableListOf() } [sample])
        }

        val platformTitle = if (Geyser.isGeyserPlayer(player.uniqueId)) {
            "Sample Checker".component
        } else {
            Component.text {
                it.append("0b7".colored(Colors.WHITE).font(key("gui")))
                it.append("Sample Checker".colored(Colors.WHITE))
            }
        }

        window(entity) {
            upperGui by gui(
                "# # # # # # # # #",
                "# . # , , , , , #",
                "# # # , , , , , #",
                "# s # , , , , , #",
                "# # # # # # # # #"
            ) {
                title by platformTitle

                '#' by ItemBuilder(ItemType.WHITE_STAINED_GLASS_PANE)
                    .setName("".component)
                    .hideTooltip(true)
                    .set(DataComponentTypes.ITEM_MODEL, key("gui/empty"))
                '.' by useSlot
                ',' by resultGui
                's' by item {
                    itemProvider by itemSample.map { sample ->
                        if (sample == null) {
                            ItemBuilder(ItemType.RED_STAINED_GLASS_PANE)
                                .setName("Please input a swab".component)
                                .set(DataComponentTypes.ITEM_MODEL, key("gui/no_change"))
                        } else {
                            ItemBuilder(ItemType.LIME_STAINED_GLASS_PANE)
                                .setName("Scan".colored(Colors.VERY_GREEN))
                                .set(DataComponentTypes.ITEM_MODEL, key("gui/scan"))
                                .setLore(listOf(
                                    "Warning! ".colored(Colors.VERY_RED).append("This consumes the sample!".colored(Colors.WHITE)),
                                ))
                        }
                    }

                    onClick {
                        itemSample.get()?.let { sample ->
                            useSlot.setItem(null, 0, null)
//                            itemSample.set(null)

                            when (sample) {
                                is Swabber.DNASample.IdentifiableSample -> {
                                    identifiedPlayers += sample.appearance.uuid
                                    resultGui.fill(null)
                                    resultGui[0] = Item.simple(ItemStacks.Gui.identifiedPlayer(
                                        sample.appearance.name.colored(Colors.VERY_GREEN),
                                        sample.appearance.skin
                                    ))
                                }
                                is Swabber.DNASample.IdentifiableCorpseSample -> {
                                    identifiedPlayers += sample.appearance.uuid
                                    resultGui.fill(null)
                                    resultGui[0] = Item.simple(ItemStacks.Gui.identifiedPlayer(
                                        sample.appearance.name.colored(Colors.VERY_GREEN),
                                        sample.appearance.skin
                                    ))
                                }
                                is Swabber.DNASample.CorpseSample -> {
                                    resultGui.fill(null)

                                    val appearances = mutableListOf<Appearance>()
                                    appearances.addAll(sample.contaminators)
//                                    appearances.add(sample.corpse.appearance)
                                    while (appearances.size > 10) {
                                        appearances.removeLast()
                                    }

                                    for ((i, appearance) in appearances.withIndex()) {
                                        resultGui[i] = if (identifiedPlayers.contains(appearance.uuid)) {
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
                entity.give(useSlot.items.mapNotNull { it }, true)
            }
        }.open()
    }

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
            key = key("detective"),
            name = "Detective",
            traitColor = Colors.DETECTIVE_BLUE,
            itemProvider = ItemBuilder(Material.BOOK),
            descriptionProvider = { "You can identify who contaminated a corpse." },
            provider = ::Detective
        )
    }
}