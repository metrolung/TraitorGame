package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.*
import io.github.metrolung.traitorgame.Entities.noHopperPickup
import io.github.metrolung.traitorgame.Entities.noMerge
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Mogul
import io.github.metrolung.traitorgame.trait.RoleTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.PotionContents
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.ItemType
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.potion.PotionType
import xyz.xenondevs.invui.dsl.ExperimentalDslApi
import xyz.xenondevs.invui.dsl.gui
import xyz.xenondevs.invui.dsl.item
import xyz.xenondevs.invui.dsl.stonecutterWindow
import xyz.xenondevs.invui.gui.Gui
import xyz.xenondevs.invui.gui.set
import xyz.xenondevs.invui.item.Item
import xyz.xenondevs.invui.item.ItemBuilder
import xyz.xenondevs.invui.item.ItemWrapper
import java.util.UUID
import kotlin.math.min
import kotlin.random.Random
import kotlin.text.iterator

data class MogulTrait(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer,
    val mogulMoneyGoal: Long = -1
) : RoleTrait {
    override val settings: Trait.Settings
        get() = SETTINGS
    override val roleSettings: Role.Settings
        get() = Mogul.SETTINGS

    override fun canBeGivenTo(sessionPlayer: SessionPlayer, cause: TraitCause): Boolean {
        if (mogulMoneyGoal < 0) {
            return false
        }
        return super.canBeGivenTo(sessionPlayer, cause)
    }

    // fix this to work with configs
    override fun getWinCondition(sessionPlayer: SessionPlayer): Trait.WinCondition {
        if (totalCash > mogulMoneyGoal) {
            return Trait.WinCondition.Passive
        }
        return super.getWinCondition(sessionPlayer)
    }

    var cashAtLastSale: Long by data.fieldNotNull(key("cash_at_last_sale"), PersistentDataType.LONG) { 0 }
    var totalCash: Long by data.fieldNotNull(key("total_cash"), PersistentDataType.LONG) { 0 }

    var balanceSection: Section? by data.field(key("section"), Section.RefDataType(player.session.actionBarManager))


    val merchandiseList: MutableList<Merchandise> = MutableList(14) { i ->
        Merchandise(possibleMerchandise.random().random())
    }.apply { sortByDescending {
        it.material.name + it.amount
    } }

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(ItemStacks.merchandiseBox)
        }
        balanceSection = event.session.actionBarManager.newSection(MogulSection(this))
        balanceSection?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        balanceSection?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }

    override fun onItemPickup(event: TraitEvent.ItemPickup) {
        if (event.item.persistentDataContainer.get(key("merchandise"), PersistentDataType.STRING) == event.player.uniqueId.toString()) {
            event.handleAndCancel()
            event.player.entity.playPickupItemAnimation(event.item)
            event.item.remove()
            merchandiseList.add(Merchandise(event.item.itemStack))
        }
    }

    private fun valueOf(stack: ItemStack?): Long {
        var sum = 0L

        stack?.getData(DataComponentTypes.BUNDLE_CONTENTS)?.let { contents ->
            for (itemStack in contents.contents()) {
                sum += valueOf(itemStack)
            }
        }

        stack?.getData(DataComponentTypes.CONTAINER)?.let { contents ->
            for (itemStack in contents.contents()) {
                sum += valueOf(itemStack)
            }
        }

        sum += when (stack?.type) {
            Material.AMETHYST_SHARD -> 1
            Material.COPPER_NUGGET -> 1

            Material.LAPIS_LAZULI -> 5
            Material.LAPIS_BLOCK -> 45

            Material.COPPER_INGOT -> 10
            Material.COPPER_BLOCK -> 90

            Material.GOLD_NUGGET -> 50
            Material.COAL -> 50
            Material.COAL_BLOCK -> 4_50

            Material.EMERALD -> 1_00
            Material.EMERALD_BLOCK -> 9_00
            Material.IRON_NUGGET -> 1_00

            Material.GOLD_INGOT -> 5_00
            Material.GOLD_BLOCK -> 45_00
            Material.IRON_INGOT -> 10_00
            Material.IRON_BLOCK -> 90_00
            Material.DIAMOND -> 40_00
            Material.DIAMOND_BLOCK -> 360_00
            Material.NETHERITE_INGOT -> 250_00
            Material.NETHERITE_BLOCK -> 2250_00

            else -> 0
        } * (stack?.amount ?: 0)

        return sum
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "merchandise_box") {
            openMerchandiseGui(event.player.entity)
            event.isAnimated = true
            event.handleAndCancel()
        }
    }

    private fun littleNumber(s: String): String = buildString {
        for (ch in s) {
            val nch = when (ch) {
                '.' -> ','
                '+' -> '₊'
                '=' -> '₌'
                '-' -> '₋'
                '0' -> '₀'
                '1' -> '₁'
                '2' -> '₂'
                '3' -> '₃'
                '4' -> '₄'
                '5' -> '₅'
                '6' -> '₆'
                '7' -> '₇'
                '8' -> '₈'
                '9' -> '₉'
                else -> ch
            }
            append(nch)
        }
    }

    fun getBalanceComponent() = Component.text {
        if (totalCash != cashAtLastSale) {
            val recentCash = String.format("%.2f", (totalCash-cashAtLastSale)/100.0)
            it.append(if (totalCash < cashAtLastSale) {
                littleNumber("$recentCash = ").colored(Colors.VERY_RED)
            } else {
                littleNumber("+$recentCash = ").colored(Colors.MID_GRAY)
            })
        }
        it.append("$${String.format("%.2f", totalCash/100.0)}".colored(Colors.VERY_YELLOW))



        it.append(" / $${String.format("%.2f", mogulMoneyGoal / 100.0)}".colored(if (totalCash > mogulMoneyGoal) Colors.VERY_GREEN else Colors.ORANGE))
    }

    override fun onTick(event: TraitEvent.TickEvent) {
        event.player.ifOnline { player ->
            if (event.tick % 10 == 0) {
                updateCash(player.entity)
            }
        }
    }

    fun updateCash(player: Player, purchaseMade: Boolean = false) {
        totalCash = player.inventory.sumOf { valueOf(it) }
        if (purchaseMade) {
            cashAtLastSale = totalCash
        }
    }

    @OptIn(ExperimentalDslApi::class)
    fun openMerchandiseGui(player: Player) {
        val platformTitle = if (Geyser.isGeyserPlayer(player.uniqueId)) {
            "Merchandise               ↓ ᴅʀᴏᴘ ↓".component
        } else {
            Component.text {
                it.append("0c7".colored(Colors.WHITE).font(key("gui")))
                it.append("Merchandise".colored(Colors.WHITE))
            }
        }

        stonecutterWindow(player) {
            val buttons = Gui.empty(4, Math.ceilDiv(merchandiseList.size, 4))

            fun updateButtons() {
                buttons.fill(null)

                for (i in merchandiseList.indices) {
                    val merchandise = merchandiseList[i]


                    buttons[i] = Item.simple(ItemStacks.merchandise(
                        if (merchandise.amount > 1)
                            "${merchandise.amount}x ".component.append(merchandise.name)
                        else
                            merchandise.name,
                        merchandise.amount,
                        merchandise.material
                    ))
                }
            }

            title by platformTitle

            buttonsGui by buttons.also { updateButtons() }

            upperGui by gui("ab") {
                'a' by ItemBuilder(ItemType.WHITE_STAINED_GLASS_PANE)
                    .setName("".component)
                    .hideTooltip(true)
                    .set(DataComponentTypes.ITEM_MODEL, key("gui/empty"))
//                'a' by item {
//                    itemProvider by itemProvider(ItemType.YELLOW_BUNDLE) {
//                        amount by 1
//                        name by "Permanent Deposit".colored(Colors.VERY_YELLOW)
//                        data[DataComponentTypes.TOOLTIP_DISPLAY] by TooltipDisplay.tooltipDisplay().addHiddenComponents(DataComponentTypes.BUNDLE_CONTENTS).build()
//                        lore by listOf(
//                            "Warning! ".colored(Colors.VERY_RED).append("This action is irreversible!".colored(Colors.WHITE)),
//                            "".component,
//                            getBalanceComponent()
//                        )
//                    }
//
//                    onClick {
//                        val value = valueOf(player.itemOnCursor)
//                        if (value > 0) {
//                            player.setItemOnCursor(null)
//                            depositedCash += value
//                            updateCash(player, false)
//                        }
//                    }
//                }
                'b' by item {
                    itemProvider by selectedSlot.map { slot ->
                        val merchandise =
                            merchandiseList.getOrNull(slot) ?: return@map ItemBuilder(ItemType.WHITE_STAINED_GLASS_PANE)
                                .setName("".component)
                                .hideTooltip(true)
                                .set(DataComponentTypes.ITEM_MODEL, key("gui/empty"))
                        ItemWrapper(merchandise.get())
                    }

                    onClick {
                        if (selectedSlot.get() >= merchandiseList.size)
                            return@onClick
                        val merchandise = merchandiseList.removeAt(selectedSlot.get())

                        updateCash(player, true)
                        val dropped = player.dropItem(merchandise.get()) ?: return@onClick
                        dropped.persistentDataContainer.set(key("merchandise"), PersistentDataType.STRING, player.uniqueId.toString())
                        dropped.noHopperPickup = true
                        dropped.noMerge = true

                        selectedSlot.set(selectedSlot.get())
                        updateButtons()
                    }
                }
            }
        }.open()
    }



    class MogulSection(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(
            trait: MogulTrait
        ): this(MutableDataContainer().apply {
            this[playerKey(trait.player.session)] = trait.player
            this[traitKey(trait.player)] = trait
        })

        override val settings: PersistentProvider.Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider { manager ->
            val player = data[playerKey(manager.session)] ?: return@MessageProvider null
            val mogulTrait = data[traitKey(player)] as? MogulTrait ?: return@MessageProvider null

            return@MessageProvider mogulTrait.getBalanceComponent()
        }

        companion object {
            fun playerKey(session: Session) = PersistentDataKey.of(key("player"), SessionPlayer.RefDataType(session))
            fun traitKey(player: SessionPlayer) = PersistentDataKey.of(key("trait"), Trait.RefDataType(player))

            val SETTINGS = PersistentProvider.Settings(
                key = key("mogul_section"),
                provider = ::MogulSection
            )
        }
    }

    companion object {
        data class MerchandiseType(
            val name: Component,
            val amount: Int = 1,
            val material: Material = itemProvider(Random).type,
            val itemProvider: (Random) -> ItemStack
        )

        interface Merchandise {
            val name: Component
            val amount: Int
            val material: Material
            fun get(): ItemStack
        }

        fun Merchandise(item: ItemStack) = object : Merchandise {
            override val name: Component
                get() = item.effectiveName()
            override val amount: Int
                get() = item.amount
            override val material: Material
                get() = item.type

            override fun get(): ItemStack = item
        }

        fun Merchandise(type: MerchandiseType) = object : Merchandise {
            override val name: Component
                get() = type.name
            override val amount: Int
                get() = type.amount
            override val material: Material
                get() = type.material
            val seed = Random.nextInt()

            override fun get(): ItemStack = type.itemProvider(Random(seed))
        }

        private val arrows = listOf(
            ItemStack.of(Material.ARROW),
            ItemStack.of(Material.SPECTRAL_ARROW),
            tippedArrow(PotionType.WEAKNESS),
            tippedArrow(PotionType.LONG_WEAKNESS),
            tippedArrow(PotionType.SLOWNESS),
            tippedArrow(PotionType.LONG_SLOWNESS),
            tippedArrow(PotionType.STRONG_SLOWNESS),
            tippedArrow("Arrow of Levitation".component, PotionEffect(PotionEffectType.LEVITATION, 20*10, 0)),
            tippedArrow("Arrow of Levitation".component, PotionEffect(PotionEffectType.LEVITATION, 20*5, 2)),
            tippedArrow(PotionType.HARMING),
            tippedArrow(PotionType.STRONG_HARMING),
            tippedArrow(PotionType.POISON),
            tippedArrow(PotionType.LONG_POISON),
            tippedArrow(PotionType.STRONG_POISON),
            tippedArrow(PotionType.WIND_CHARGED),
            tippedArrow(PotionType.WEAVING),
            tippedArrow(PotionType.OOZING),
            tippedArrow(PotionType.INFESTED),
        )
        private fun tippedArrow(name: Component, effect: PotionEffect) =
            ItemStack.of(Material.TIPPED_ARROW).apply {
                this.setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents()
                    .addCustomEffect(effect)
                    .build())
                this.setData(DataComponentTypes.ITEM_NAME, name)
            }
        private fun tippedArrow(potionType: PotionType) =
            ItemStack.of(Material.TIPPED_ARROW).apply {
                this.setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents()
                    .potion(potionType)
                    .build())
            }

        private fun mixedQuiver(size: Int, random: Random): ItemStack {
            var remaining = size
            val items = mutableListOf<ItemStack>()
            while (remaining > 0) {
                val arrow = arrows.random(random).clone()
                val amount = random.nextInt(1, 1 + min(8, remaining))
                arrow.amount = amount
                remaining -= amount
                items.add(arrow)
            }
            return ItemStacks.bundle(items)
        }

        val possibleMerchandise: List<List<MerchandiseType>> = listOf(
            listOf(
                MerchandiseType("TNT".colored(0xfc4c1b), 32) { ItemStack.of(Material.TNT, 32) },
                MerchandiseType("TNT".colored(0xfc4c1b), 16) { ItemStack.of(Material.TNT, 16) },
            ),
            listOf(
                MerchandiseType("Pearl".colored(0x12a882), 4) { ItemStack.of(Material.ENDER_PEARL, 4) },
                MerchandiseType("Pearl".colored(0x12a882), 2) { ItemStack.of(Material.ENDER_PEARL, 2) }
            ),
            listOf(
                MerchandiseType("Arrows".component, 32) { ItemStack.of(Material.ARROW, 32) },
                MerchandiseType("Arrows".component, 16) { ItemStack.of(Material.ARROW, 16) },
                MerchandiseType("Mixed Arrows".component, 32) { random -> mixedQuiver(32, random) },
                MerchandiseType("Mixed Arrows".component, 16) { random -> mixedQuiver(16, random) },
            ),
            listOf(
                MerchandiseType("Breeze Rod".component, 4) { ItemStack.of(Material.BREEZE_ROD, 4) },
                MerchandiseType("Breeze Rod".component, 2) { ItemStack.of(Material.BREEZE_ROD, 2) },
            ),
            listOf(
                MerchandiseType("Water Bucket".component) { ItemStack.of(Material.WATER_BUCKET) },
                MerchandiseType("Lava Bucket".component) { ItemStack.of(Material.LAVA_BUCKET) },
            ),
            listOf(
                MerchandiseType("Obsidian".component, 4) { ItemStack.of(Material.OBSIDIAN, 4) },
                MerchandiseType("Obsidian".component, 2) { ItemStack.of(Material.OBSIDIAN, 2) },
            ),
        )

        val SETTINGS = Trait.Settings(
            key = key("mogul"),
            name = "Mogul",
            traitColor = Mogul.SETTINGS.roleColor,
            canWinWhileDead = false,
            itemProvider = ItemBuilder(Material.ENDER_EYE),
            descriptionProvider = { "Mogul trait description" },
            provider = ::MogulTrait
        )
    }
}