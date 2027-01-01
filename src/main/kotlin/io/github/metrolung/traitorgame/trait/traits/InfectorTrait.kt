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
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Infector
import io.github.metrolung.traitorgame.trait.RoleTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
import io.github.metrolung.traitorgame.trait.event.server
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID
import kotlin.random.Random

data class InfectorTrait(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : RoleTrait {
    override val settings: Trait.Settings
        get() = SETTINGS
    override val roleSettings: Role.Settings
        get() = Infector.SETTINGS

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            player.entity.give(RESURRECT)
        }
    }

    override fun onDealDamage(event: TraitEvent.DamageEvent.Direct) {
        val mainHand = event.player.entity.inventory.itemInMainHand
        if (mainHand.special == "infect") {
            if (event.player.entity.hasCooldown(mainHand)) {
                return
            }

            val victimPlayer = event.victimPlayer ?: return
            if (victimPlayer.data.hasFlag(WAS_INFECTED_KEY)) {
                return
            }

            val cooldown = 20 * Random.nextInt(30, 120)

            event.player.entity.setCooldown(mainHand, cooldown)

            victimPlayer.data.addFlag(WAS_INFECTED_KEY)

            event.player.entity.playSound(Sound.sound {
                it.source(Sound.Source.PLAYER)
                it.type(NamespacedKey.minecraft("entity.puffer_fish.sting"))
            })

            event.server.scheduler.runTaskLater(event.plugin, { ->
                if (!event.session.isActive) {
                    return@runTaskLater
                }

                victimPlayer.whenOnline { victimPlayer ->
                    victimPlayer.entity.addPotionEffect(PotionEffect(PotionEffectType.WITHER, 20*120, 0))
                }

            }, cooldown.toLong())
        }
    }


    companion object {
        val WAS_INFECTED_KEY = PersistentDataKey.of(key("was_infected"), PersistentDataType.BOOLEAN)

        val RESURRECT: ItemStack
            get() = ItemStack.of(Material.INK_SAC).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Infect"))
                this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                this.lore(listOf(
                    "Hit a player to infect them".colored(Colors.LORE)
                ))
                this.special = "infect"
                this.isConcealed = true
                this.isBound = true
                this.traitItem = SETTINGS.key
            }

        val SETTINGS = Trait.Settings(
            key = key("infector"),
            name = "Infector",
            isVisible = false,
            activeWhileDead = true,
            traitColor = Infector.SETTINGS.roleColor,
            itemProvider = ItemBuilder(Material.BLACK_DYE),
            descriptionProvider = { "" },
            provider = ::InfectorTrait
        )
    }
}