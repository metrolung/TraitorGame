package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.Session
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TGEnchantments
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.server
import io.github.metrolung.traitorgame.trait.traits.IncognitoTrait.Companion.DISGUISER
import io.github.metrolung.traitorgame.trait.traits.Mystic.MysticSection
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.persistence.PersistentDataKey
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Tag
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.ItemType
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.commons.provider.mutableProvider
import xyz.xenondevs.invui.dsl.ExperimentalDslApi
import xyz.xenondevs.invui.dsl.gui
import xyz.xenondevs.invui.dsl.item
import xyz.xenondevs.invui.dsl.window
import xyz.xenondevs.invui.inventory.VirtualInventory
import xyz.xenondevs.invui.inventory.get
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.*
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class Mystic(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    var curse: Double by data.fieldNotNull(key("curse"), PersistentDataType.DOUBLE) { 0.0 }

    var curseSection: Section? by data.field(key("section"), Section.RefDataType(player.session.actionBarManager))

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(ORB)
        }

        curseSection = event.session.actionBarManager.newSection(MysticSection(this))
        curseSection?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        curseSection?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "orb") {
            openMysticGui(event.player)
            event.isAnimated = true
            event.handleAndCancel()
        }
    }

    fun hasEnchantments(item: ItemStack): Boolean {
        for (enchantment in RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) {
            if (enchantment.canEnchantItem(item) && !enchantment.isCursed) {
                return true
            }
        }

        return false
    }

    fun getEnchantments(item: ItemStack): List<Enchantment> {
        val enchantments = mutableListOf<Enchantment>()

        for (enchantment in RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) {
            if (enchantment.canEnchantItem(item) && !enchantment.isCursed) {
                enchantments.add(enchantment)
            }
        }

        return enchantments
    }

    fun hasCurses(item: ItemStack): Boolean {
        for (enchantment in RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) {
            if (enchantment.canEnchantItem(item) && enchantment.isCursed) {
                return true
            }
        }

        return false
    }

    fun getCurses(item: ItemStack): List<Enchantment> {
        val enchantments = mutableListOf<Enchantment>()

        for (enchantment in RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) {
            if (enchantment.canEnchantItem(item) && enchantment.isCursed) {
                enchantments.add(enchantment)
            }
        }

        return enchantments
    }

    override fun onTick(event: TraitEvent.TickEvent) {
        curse = max(0.0, curse - 1.0 / (20 * 60 * 5)) // 100% curse becomes 0% curse in 5 minutes
    }

    @OptIn(ExperimentalDslApi::class)
    fun openMysticGui(player: OnlineSessionPlayer) {
        val session = player.session
        val entity = player.entity

        val canEnchant = mutableProvider { false }

        val useSlot = VirtualInventory(1)
        useSlot.addPreUpdateHandler { event ->
            val item = event.newItem
            if (item != null && item.enchantments.isNotEmpty()) {
                canEnchant.set(false)
                return@addPreUpdateHandler
            }

            if (item == null) {
                canEnchant.set(false)
                return@addPreUpdateHandler
            }

            if (!hasCurses(item) || !hasEnchantments(item)) {
                canEnchant.set(false)
                return@addPreUpdateHandler
            }

            canEnchant.set(true)
        }

        val getTitle = {
            if (Geyser.isGeyserPlayer(player.uniqueId)) {
                "Orb".component
            } else {
                val ch = when {
                    curse <= 0 -> 'd'
                    curse >= 0.5 -> 'f'
                    else -> 'e'
                }
                "5${ch}8".colored(Colors.WHITE).font(key("gui"))
            }
        }

        val platformTitle = mutableProvider { getTitle() }

        window(entity) {
            upperGui by gui(
                "# # # # # # # # #",
                "# # # # . # # # #",
                "# # # # # # # # #",
                "# # # # s # # # #",
            ) {
                title by platformTitle

                '#' by ItemBuilder(ItemType.PURPLE_STAINED_GLASS_PANE)
                    .setName("".component)
                    .hideTooltip(true)
                    .set(DataComponentTypes.ITEM_MODEL, key("gui/empty"))
                '.' by useSlot
                's' by item {
                    itemProvider by canEnchant.map { canEnchant ->
                        if (canEnchant) {
                            return@map ItemBuilder(ItemType.PURPLE_STAINED_GLASS_PANE)
                                .setName("Enchant".colored(settings.traitColor))
                                .set(DataComponentTypes.ITEM_MODEL, key("gui/enchant"))
                        } else {
                            return@map ItemBuilder(ItemType.GRAY_STAINED_GLASS_PANE)
                                .setName("Cannot enchant".component)
                                .set(DataComponentTypes.ITEM_MODEL, key("gui/empty"))
                        }
                    }

                    onClick {
                        if (!canEnchant.get()) {
                            return@onClick
                        }

                        val item = useSlot[0] ?: return@onClick

                        if (Random.nextDouble() > curse) {
                            item.addEnchantment(getEnchantments(item).random(), 1)
                        } else {
                            item.addEnchantment(getCurses(item).random(), 1)
                        }

                        curse = min(1.0, curse + 0.2)

                        player.entity.playSound(Sound.sound {
                            it.type(NamespacedKey.minecraft("block.enchantment_table.use"))
                            it.source(Sound.Source.UI)
                        })

                        platformTitle.set(getTitle())
                        useSlot.setItem(null, 0, null)
                        entity.give(item)
                    }
                }
            }

            onClose {
                entity.give(useSlot.items.mapNotNull { it })
            }
        }.open()
    }

    class MysticSection(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(
            trait: Mystic
        ): this(MutableDataContainer().apply {
            this[playerKey(trait.player.session)] = trait.player
            this[traitKey(trait.player)] = trait
        })

        override val settings: PersistentProvider.Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider { manager ->
            val player = data[playerKey(manager.session)] ?: return@MessageProvider null
            val mysticTrait = data[traitKey(player)] as? Mystic ?: return@MessageProvider null

            val mainHand = player.entity?.inventory?.itemInMainHand
            val offHand = player.entity?.inventory?.itemInOffHand
            if (mainHand?.special != "orb" && offHand?.special != "orb") {
                return@MessageProvider null
            }

            return@MessageProvider "Curse: ${(mysticTrait.curse*100).toInt()}%".colored(Mystic.SETTINGS.traitColor)
        }

        companion object {
            fun playerKey(session: Session) = PersistentDataKey.of(key("player"), SessionPlayer.RefDataType(session))
            fun traitKey(player: SessionPlayer) = PersistentDataKey.of(key("trait"), Trait.RefDataType(player))

            val SETTINGS = PersistentProvider.Settings(
                key = key("shapeshifter_section"),
                provider = ::MysticSection
            )
        }
    }

//    val random =

//    override fun onCraftItem(event: TraitEvent.CraftItem) {
////        event.resultItem?.
//        val item = event.resultItem ?: return
//
////        val enchants = mutableListOf()
////
////        Tag.ITEMS_ENCHANTABLE_ARMOR.isTagged()
//
////        if (event.resultItem?.type)
//
////        when (event.resultItem?.type) {
////             Material.BREAD -> {
////                event.resultItem?.setData(DataComponentTypes.ITEM_NAME, "Superior Bread".component)
////                event.resultItem?.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(6).saturation(7f))
////                event.resultItem?.setData(DataComponentTypes.RARITY, ItemRarity.UNCOMMON)
////            }
////            Material.COOKIE -> {
////                event.resultItem?.setData(DataComponentTypes.ITEM_NAME, "Superior Cookie".component)
////                event.resultItem?.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(0.8f))
////                event.resultItem?.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(3).saturation(2f))
////                event.resultItem?.setData(DataComponentTypes.RARITY, ItemRarity.UNCOMMON)
////            }
////            Material.PUMPKIN_PIE -> {
////                event.resultItem?.setData(DataComponentTypes.ITEM_NAME, "Superior Pie".component)
////                event.resultItem?.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(8).saturation(11f))
////                event.resultItem?.setData(DataComponentTypes.RARITY, ItemRarity.UNCOMMON)
////            }
////            else -> {}
////        }
//    }

    companion object {
        val ORB: ItemStack
            get() = ItemStack.of(Material.ENDER_EYE).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Orb"))
                this.lore(listOf("Click to open".colored(Colors.LORE)))
                this.setData(DataComponentTypes.ITEM_MODEL, key("orb"))
                this.special = "orb"
                this.isConcealed = true
                this.traitItem = Mystic.SETTINGS.key
                this.isEphemeral = true
                this.isBound = true
            }

        val SETTINGS = Trait.Settings(
            key = key("mystic"),
            name = "Mystic",
            traitColor = Colors.MYSTIC_PURPLE,
            itemProvider = ItemBuilder(Material.ENCHANTED_BOOK),
            descriptionProvider = { "You can easily enchant items." },
            provider = ::Mystic
        )
    }
}