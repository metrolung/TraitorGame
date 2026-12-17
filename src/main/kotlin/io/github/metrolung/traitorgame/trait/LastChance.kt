package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.MiniMessage
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.title.Title
import net.kyori.adventure.title.TitlePart
import org.bukkit.EntityEffect
import org.bukkit.Material
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import xyz.xenondevs.invui.item.ItemBuilder
import java.time.Duration

class LastChance: Trait {
    var used: Boolean = false

    override fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) {
        if (used) {
            return
        }

        if (!event.isKilling) {
            return
        }

        if (event.attackingPlayer != null) {
            return
        }

        used = true
        event.handleAndCancel()

        event.player.entity?.sendTitlePart(
            TitlePart.TIMES,
            Title.Times.times(
                Duration.ofMillis(100),
                Duration.ofMillis(1500),
                Duration.ofSeconds(1)
            )
        )

        event.player.entity?.sendTitlePart(
            TitlePart.TITLE,
            MiniMessage.deserialize("<gradient:#88f0fc:#ccffff><b>Last chance!</b></gradient>")
        )

        event.player.entity?.playEffect(EntityEffect.PROTECTED_FROM_DEATH)

        event.player.entity?.health = 5.0
        event.player.entity?.addPotionEffect(PotionEffect(PotionEffectType.RESISTANCE, 200, 2, true, true))
        event.player.entity?.addPotionEffect(PotionEffect(PotionEffectType.WEAKNESS, 200, 2, true, true))
        event.player.entity?.addPotionEffect(PotionEffect(PotionEffectType.GLOWING, 200, 0, true, true))
        event.player.entity?.addPotionEffect(PotionEffect(PotionEffectType.SPEED, 100, 0, true, true))
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("last_chance"),
            name = "Last Chance",
            traitColor = Colors.LAST_CHANCE,
            itemProvider = ItemBuilder(Material.TOTEM_OF_UNDYING),
            descriptionProvider = { "You will have one more chance after dying by natural causes." },
            provider = { LastChance() }
        )
    }
}