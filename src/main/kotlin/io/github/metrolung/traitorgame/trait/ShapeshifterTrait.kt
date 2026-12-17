package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.*
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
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
import xyz.xenondevs.invui.inventory.VirtualInventory
import xyz.xenondevs.invui.inventory.event.UpdateReason
import xyz.xenondevs.invui.item.ItemBuilder

class ShapeshifterTrait : Trait {
    var disguiseId: Int? = null


    var currentDisguiseSection: Section? = null

    override fun getAuxiliaryTraits(): List<(SessionPlayer?) -> Trait>
        = super.getAuxiliaryTraits() + { Swabber() }

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(DISGUISER)
        }
        val player = event.player
        currentDisguiseSection = event.plugin.actionBarManager.newSection {
            this.disguiseId ?: return@newSection null

            val name = player.getAppearance(this.disguiseId).name

            "Disguised as $name".colored(Colors.TRAITOR_RED)
        }
        currentDisguiseSection?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        undisguise(event.player)
        currentDisguiseSection?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }

    override fun onMeetingStarted(event: TraitEvent.MeetingStartedEvent) {
        undisguise(event.player)
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "disguiser") {
            openDisguiserGui(event.player)
            event.isAnimated = true
            event.handleAndCancel()
        }
    }

    override fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) {
        if (event.isKilling) {
            undisguise(event.player)
        }
    }

    fun disguise(player: SessionPlayer, appearance: Appearance) {
        if (disguiseId != null) {
            undisguise(player)
        }

        disguiseId = player.setAppearance(appearance)
    }

    fun undisguise(player: SessionPlayer) {
        disguiseId?.let { player.removeAppearance(it) }
        disguiseId = null
    }

    @OptIn(ExperimentalDslApi::class)
    fun openDisguiserGui(player: OnlineSessionPlayer) {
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
                "# # #",
                "# . #",
                "# s #"
            ) {
                title by "           ↓ sᴡᴀʙ ↓           ".component

                '#' by ItemBuilder(ItemType.WHITE_STAINED_GLASS_PANE)
                    .setName("".component)
                '.' by useSlot
                's' by item {
                    itemProvider by itemSample.map { sample ->
                        val disguiseId = disguiseId
                        if (disguiseId == null) {
                            // not disguised
                            if (sample == null) {
                                // no sample
                                return@map ItemBuilder(ItemType.GRAY_STAINED_GLASS_PANE)
                                    .setName("You are not disguised".component)
                            }
                        } else {
                            // currently disguised
                            if (sample == null || sample.appearance == player.getAppearance(disguiseId-1)) {
                                // no sample or sample is the same as your sample undisguised
                                return@map ItemBuilder(ItemType.PURPLE_STAINED_GLASS_PANE)
                                    .setName("Undisguise".colored(Colors.PURPLE))
                            }
                        }

                        if (sample.appearance == player.getAppearance(disguiseId)) {
                            // yes sample, but it is the same appearance as you
                            if (disguiseId == null) {
                                return@map ItemBuilder(ItemType.RED_STAINED_GLASS_PANE)
                                    .setName("You cannot disguise as yourself".colored(Colors.VERY_RED))
                            } else {
                                return@map ItemBuilder(ItemType.RED_STAINED_GLASS_PANE)
                                    .setName("You are already disguised as this player".colored(Colors.VERY_RED))
                            }
                        }

                        // yes sample
                        return@map ItemBuilder(ItemType.LIME_STAINED_GLASS_PANE)
                            .setName("Disguise".colored(Colors.VERY_GREEN))
                            .setLore(listOf(
                                "Warning! ".colored(Colors.VERY_RED).append("This consumes the sample!".colored(Colors.WHITE)),
                            ))
                    }

                    onClick {
                        val sample = itemSample.get()

                        val disguiseId = disguiseId
                        if (disguiseId == null) {
                            // not disguised
                            if (sample == null) {
                                // no sample
                                return@onClick
                            }
                        } else {
                            // currently disguised
                            if (sample == null || sample.appearance == player.getAppearance(disguiseId-1)) {
                                // no sample or sample is the same as your sample undisguised
                                undisguise(player)
                                return@onClick
                            }

                        }

                        if (sample.appearance == player.getAppearance(disguiseId)) {
                            // yes sample, but it is the same appearance as you
                            return@onClick
                        }

                        useSlot.setItem(UpdateReason.SUPPRESSED, 0, null)
                        player.entity.closeInventory()

                        disguise(player, sample.appearance)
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
        val DISGUISER: ItemStack
            get() = ItemStack.of(Material.RED_SHULKER_BOX).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Disguiser"))
                this.lore(listOf("Click to open".colored(Colors.VERY_YELLOW)))
                this.special = "disguiser"
                this.isConcealed = true
                this.traitItem = SETTINGS.key
                this.isEphemeral = true
                this.isBound = true
            }

        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("shapeshift"),
            name = "Shapeshift",
            traitColor = Colors.TRAITOR_RED,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "You can shapeshift." },
            provider = { ShapeshifterTrait() }
        )
    }
}