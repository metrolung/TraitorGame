package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.*
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Incognito
import io.github.metrolung.traitorgame.trait.RoleTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.persistence.PersistentDataKey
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
import java.util.UUID

data class IncognitoTrait(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : RoleTrait {
    override val settings: Trait.Settings
        get() = SETTINGS
    override val roleSettings: Role.Settings
        get() = Incognito.SETTINGS

    var disguiseId: Int? by data.field(key("currently_disguised"), PersistentDataType.INTEGER)
    var currentDisguiseSection: Section? by data.field(key("section"), Section.RefDataType(player.session.actionBarManager))

    override fun getAuxiliaryTraits(): List<Trait.Provider>
        = super.getAuxiliaryTraits() + Swabber.SETTINGS.provider

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(DISGUISER)
        }

        currentDisguiseSection = event.session.actionBarManager.newSection(IncognitoSection(this))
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
            val sample = item.persistentDataContainer.get(Swabber.SAMPLE_KEY, PersistentDataType.INTEGER)
            if (sample == null) {
                event.isCancelled = true
                return@addPreUpdateHandler
            }
            itemSample.set(session.data.getOrElse(Swabber.SAMPLES_KEY) { mutableListOf() } [sample])
        }

        val platformTitle = if (Geyser.isGeyserPlayer(player.uniqueId)) {
            "Disguiser".component
        } else {
            Component.text {
                it.append("0a7".colored(Colors.WHITE).font(key("gui")))
                it.append("Disguiser".colored(Colors.WHITE))
            }
        }

        window(entity) {
            upperGui by gui(
                "# # # # . # s # #",
                "# # # # # # # # #",
            ) {
                title by platformTitle

                '#' by ItemBuilder(ItemType.WHITE_STAINED_GLASS_PANE)
                    .setName("".component)
                    .hideTooltip(true)
                    .set(DataComponentTypes.ITEM_MODEL, key("gui/empty"))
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
                                    .set(DataComponentTypes.ITEM_MODEL, key("gui/no_change"))
                            }
                        } else {
                            // currently disguised
                            if (sample == null || sample.appearance == player.getAppearance(disguiseId-1)) {
                                // no sample or sample is the same as your sample undisguised
                                return@map ItemBuilder(ItemType.PURPLE_STAINED_GLASS_PANE)
                                    .setName("Undisguise".colored(Colors.PURPLE))
                                    .set(DataComponentTypes.ITEM_MODEL, key("gui/undisguise"))
                            }
                        }

                        if (sample.appearance == player.getAppearance(disguiseId)) {
                            // yes sample, but it is the same appearance as you
                            if (disguiseId == null) {
                                return@map ItemBuilder(ItemType.RED_STAINED_GLASS_PANE)
                                    .setName("You cannot disguise as yourself".colored(Colors.VERY_RED))
                                    .set(DataComponentTypes.ITEM_MODEL, key("gui/not_permitted"))
                            } else {
                                return@map ItemBuilder(ItemType.RED_STAINED_GLASS_PANE)
                                    .setName("You are already disguised as this player".colored(Colors.VERY_RED))
                                    .set(DataComponentTypes.ITEM_MODEL, key("gui/not_permitted"))
                            }
                        }

                        // yes sample
                        return@map ItemBuilder(ItemType.LIME_STAINED_GLASS_PANE)
                            .setName("Disguise".colored(Colors.VERY_GREEN))
                            .set(DataComponentTypes.ITEM_MODEL, key("gui/disguise"))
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
                entity.give(useSlot.items.mapNotNull { it }, true)
            }
        }.open()
    }

    class IncognitoSection(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(
            trait: IncognitoTrait
        ): this(MutableDataContainer().apply {
            this[playerKey(trait.player.session)] = trait.player
            this[traitKey(trait.player)] = trait
        })

        override val settings: PersistentProvider.Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider { manager ->
            val player = data[playerKey(manager.session)] ?: return@MessageProvider null
            val incognitoTrait = data[traitKey(player)] as? IncognitoTrait ?: return@MessageProvider null

            incognitoTrait.disguiseId ?: return@MessageProvider null

            val name = player.getAppearance(incognitoTrait.disguiseId).name

            return@MessageProvider "Disguised as $name".colored(IncognitoTrait.SETTINGS.traitColor)
        }

        companion object {
            fun playerKey(session: Session) = PersistentDataKey.of(key("player"), SessionPlayer.RefDataType(session))
            fun traitKey(player: SessionPlayer) = PersistentDataKey.of(key("trait"), Trait.RefDataType(player))

            val SETTINGS = PersistentProvider.Settings(
                key = key("incognito_section"),
                provider = ::IncognitoSection
            )
        }
    }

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
            key = key("incognito"),
            name = "Incognito",
            traitColor = Incognito.SETTINGS.roleColor,
            itemProvider = ItemBuilder(Material.PARROT_SPAWN_EGG),
            descriptionProvider = { "You can disguise as players using their DNA." },
            provider = ::IncognitoTrait
        )
    }
}