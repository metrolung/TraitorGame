package io.github.metrolung.traitorgame

import com.destroystokyo.paper.profile.PlayerProfile
import com.destroystokyo.paper.profile.ProfileProperty
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ResolvableProfile
import io.papermc.paper.datacomponent.item.TooltipDisplay
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BundleMeta
import org.bukkit.persistence.PersistentDataType


object ItemStacks {
    // Whether other people can see this in your hands
    val CONCEALED_KEY = TraitorGamePlugin.key("concealed")

    // Whether this item can be dropped
    val BOUND_KEY = TraitorGamePlugin.key("bound")

    // Whether this item is lost when death
    val EPHEMERAL_KEY = TraitorGamePlugin.key("ephemeral")

    // Custom item identifier
    val SPECIAL_KEY = TraitorGamePlugin.key("special")

    // Whether this item is lost when the trait is removed
    val TRAIT_ITEM_KEY = TraitorGamePlugin.key("trait_item")

    var ItemStack.isConcealed: Boolean
        set(value) {
            this.editPersistentDataContainer { pdc ->
                if (value) {
                    pdc.set(CONCEALED_KEY, PersistentDataType.BOOLEAN, true)
                } else {
                    pdc.remove(CONCEALED_KEY)
                }
            }
        }
        get() = this.persistentDataContainer.get(CONCEALED_KEY, PersistentDataType.BOOLEAN) == true

    var ItemStack.isBound: Boolean
        set(value) {
            this.editPersistentDataContainer { pdc ->
                if (value) {
                    pdc.set(BOUND_KEY, PersistentDataType.BOOLEAN, true)
                } else {
                    pdc.remove(BOUND_KEY)
                }
            }
        }
        get() = this.persistentDataContainer.get(BOUND_KEY, PersistentDataType.BOOLEAN) == true

    var ItemStack.isEphemeral: Boolean
        set(value) {
            this.editPersistentDataContainer { pdc ->
                if (value) {
                    pdc.set(EPHEMERAL_KEY, PersistentDataType.BOOLEAN, true)
                } else {
                    pdc.remove(EPHEMERAL_KEY)
                }
            }
        }
        get() = this.persistentDataContainer.get(EPHEMERAL_KEY, PersistentDataType.BOOLEAN) == true

    var ItemStack.special: String?
        set(value) {
            this.editPersistentDataContainer { pdc ->
                if (value != null) {
                    pdc.set(SPECIAL_KEY, PersistentDataType.STRING, value)
                } else {
                    pdc.remove(SPECIAL_KEY)
                }
            }
        }
        get() = this.persistentDataContainer.get(SPECIAL_KEY, PersistentDataType.STRING)

    var ItemStack.traitItem: Key?
        set(value) {
            this.editPersistentDataContainer { pdc ->
                if (value != null) {
                    pdc.set(TRAIT_ITEM_KEY, PersistentDataType.STRING, value.toString())
                } else {
                    pdc.remove(TRAIT_ITEM_KEY)
                }
            }
        }
        get() = this.persistentDataContainer.get(TRAIT_ITEM_KEY, PersistentDataType.STRING)?.let { Key.key(it) }

    fun manifesto(codeword: String): ItemStack = ItemStack.of(Material.BOOK).apply {
        this.setData(DataComponentTypes.ITEM_NAME, Component.text("Traitor's Manifesto").color(Colors.TRAITOR_RED.textColor))
        this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        this.lore(
            listOf(
                "DO NOT LET ANYONE SEE THIS"
                    .colored(Colors.VERY_YELLOW)
                    .decorate(TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false),
                "Code Word: $codeword"
                    .colored(Colors.WHITE)
                    .decoration(TextDecoration.ITALIC, false)
            )
        )
        this.special = "manifesto"
    }

    val notebook: ItemStack
        get() = ItemStack.of(Material.BOOK).apply {
            this.setData(DataComponentTypes.ITEM_NAME, Component.text("Notebook"))
            this.setData(DataComponentTypes.ITEM_MODEL, NamespacedKey.minecraft("writable_book"))
            this.lore(listOf("Shift + click to open".colored(Colors.VERY_YELLOW)))
            this.special = "notebook"
            this.isBound = true
        }

    val merchandiseBox: ItemStack
        get() = ItemStack.of(Material.CHEST).apply {
            this.setData(DataComponentTypes.ITEM_NAME, Component.text("Merchandise Box"))
            this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
            this.lore(listOf("Click to open".colored(Colors.VERY_YELLOW)))
            this.special = "merchandise_box"
            this.isConcealed = true
        }

    val SAMPLE_KEY = TraitorGamePlugin.key("used_swab")
    fun usedSwab(name: Component, index: Int) = ItemStack.of(Material.WHITE_DYE).apply {
        this.setData(DataComponentTypes.ITEM_NAME, name)
        this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        this.setData(DataComponentTypes.ITEM_MODEL, NamespacedKey.minecraft("bone"))
        this.editPersistentDataContainer { pdc ->
            pdc.set(SAMPLE_KEY, PersistentDataType.INTEGER, index)
        }
        this.special = "used_swab"
        this.isEphemeral = true
    }

    val bell: ItemStack
        get() = ItemStack.of(Material.PLAYER_HEAD).apply {
            this.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile().addProperty(ProfileProperty("textures", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjM4MWQwYTYwNmRkMmVjNTZjYTFhMmJiYTU4MzAxNTc4MTc0MzFmM2ZlNjk2MzQxMTI2OWJhOTQ4ZGU5NzFkMCJ9fX0=")))
        }

    fun bundle(arrows: MutableList<ItemStack>): ItemStack = ItemStack.of(Material.BUNDLE).apply {
        this.editMeta { meta ->
            (meta as BundleMeta).setItems(arrows)
        }
    }


//    val MERCHANDISE_INDEX_KEY = TraitorGamePlugin.key("merchandise_index")
    fun merchandise(name: Component, amount: Int, material: Material) = ItemStack.of(material).apply {
        this.setData(DataComponentTypes.ITEM_NAME, name)
        this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        this.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
            DataComponentTypes.BUNDLE_CONTENTS))
        this.setData(DataComponentTypes.MAX_STACK_SIZE, amount)
        this.amount = amount
        this.lore(listOf("Click twice to give to someone".colored(Colors.VERY_YELLOW)))
//        this.editPersistentDataContainer { pdc ->
//            pdc.set(MERCHANDISE_INDEX_KEY, PersistentDataType.INTEGER, index)
//        }
    }

    object Gui {
        fun identifiedPlayer(name: Component, skin: PlayerProfile): ItemStack
            = ItemStack.of(Material.PLAYER_HEAD).apply {
                this.setData(
                    DataComponentTypes.PROFILE,
                    ResolvableProfile.resolvableProfile(skin)
                )
                this.setData(DataComponentTypes.ITEM_NAME, name)
                this.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                    DataComponentTypes.PROFILE))
            }

        val unidentifiedPlayerBedrock: ItemStack
            get() = ItemStack.of(Material.COAL).apply {
                this.setData(DataComponentTypes.ITEM_NAME, "Unidentified Player".component)
                this.lore(listOf(
                    "Scan this player's swab to identify them".colored(Colors.VERY_YELLOW)
                ))
            }

        val unidentifiedPlayer: ItemStack
            get() = ItemStack.of(Material.PLAYER_HEAD).apply {
                this.setData(DataComponentTypes.ITEM_NAME, "Unidentified Player".component)
                this.lore(listOf(
                    "Scan this player's swab to identify them".colored(Colors.VERY_YELLOW)
                ))
                this.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                    DataComponentTypes.PROFILE))
                this.setData(
                    DataComponentTypes.PROFILE,
                    ResolvableProfile.resolvableProfile()
                        .addProperty(ProfileProperty(
                            "textures",
                            "ewogICJ0aW1lc3RhbXAiIDogMTYyMjIxNTgxMzMyMywKICAicHJvZmlsZUlkIiA6ICI0ZTMwZjUwZTdiYWU0M2YzYWZkMmE3NDUyY2ViZTI5YyIsCiAgInByb2ZpbGVOYW1lIiA6ICJfdG9tYXRvel8iLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODBjYmRkNGY0NTRmM2U4MzU5YmNjMmI0Y2I4Njk1NWYwZDZkNmM1OGY5Y2E0ZDNjMGI2ZDkzNjRkMTAwYTljNiIKICAgIH0KICB9Cn0=",
                            "VhpsnOF3KctvjkmwMrnJrAUXT9VRk2h80ekcrghXHw/8HtHIX1C3BUJ+Jq5WHPN7C36LyhHOAvpBRKM2pPilbk3Ry7McJoPWHi1D4Xs2/7qWYJIFxfOSnF36hD01zgyuomk9Tu09n8QDZzumvlL6CchzaFxgpavJB8SknoE+0Aa21aeZPSfNxjCDjAAcZH/fmUBSEDSdRIAXQbQXs1jfsdRRYiDzArlaQQ1yK2pucwsnoF1NzmcD7wQf+wn9jzTDUGsX3hEjCnsCHgR2gVEb9v3m6uuYjN9EFRdJS67i3TivhHW95D04zeC6KvYimPGymmGIWjn8b/KN+ucze3XUJfrnuFW/TtYzpOF9gwd6CnZr/m5jttEsQ/56xATdYd6pIIpV4EBtKDhmtvs2ZGo606KZAszS8r9J0M9itMGiSgKFDShwsutwctlOHGAGD21CD2n5Q55O79Xhr53EQ/BOWGsGGvfhxL1kkjc0n3QIg8D4ySYotDvC/iWPMa8LceWUftG9nY52mH95ZFa0wf+I1Chxb7qsl33ouzuXGXuTV0SgfUmKaSG00ROmJfAcO0JBGBdE+dQdOCiAPiU2Xu72znaaxYB90RRxfFTAg3B+0qZtMzoloFHqnVsJnWLYpYpA+8RaR0TAyBCbB9kettWk8w/u9bNc10XZi9Z1k0s9xcM="
                        ))
                )
            }
    }
}