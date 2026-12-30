package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.FoodProperties
import net.kyori.adventure.sound.Sound
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.inventory.ItemRarity
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.util.Vector
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class Bouncy(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        event.player.whenOnline { player ->
            val attribute = player.entity.getAttribute(Attribute.BOUNCINESS)
            if (attribute?.getModifier(settings.key) != null) {
                attribute.removeModifier(settings.key)
            }
        }
    }

    override fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) {
        if (event.cause == EntityDamageEvent.DamageCause.FALL) {
            val entity = event.player.entity

            if (entity.isSneaking) {
                event.damageAmount *= 0.75
                return
            } else {
                event.damageAmount *= 0.25
                event.player.entity.playSound(Sound.sound {
                    it.type(NamespacedKey.minecraft("entity.slime.attack"))
                    it.source(Sound.Source.PLAYER)
                    it.pitch(2f)
                })
            }

            val direction = Vector(entity.sidewaysMovement, 0f, entity.forwardsMovement)
                .rotateAroundY(-Math.toRadians(entity.yaw.toDouble()))

            if (direction.lengthSquared() > 1) {
                direction.normalize()
            }

            entity.server.scheduler.runTaskLater(event.session.plugin, { ->
                entity.velocity = entity.velocity.add(direction.multiply(entity.walkSpeed * 1.8))
            }, 2L)

//            entity.velocity.x *= 10
//            entity.velocity.z *= 10
//            entity.velocity = entity.velocity
        }
    }

    override fun onTick(event: TraitEvent.TickEvent) {
        val entity = event.player.entity ?: return

        if (entity.fallDistance > 2.2) {
            val attribute = entity.getAttribute(Attribute.BOUNCINESS)
            if (attribute?.getModifier(settings.key) != null) {
                attribute.removeModifier(settings.key)
            }
            attribute?.addModifier(AttributeModifier(settings.key, 0.98, AttributeModifier.Operation.ADD_NUMBER))
        }

        if (entity.isOnGround) {
            val attribute = entity.getAttribute(Attribute.BOUNCINESS)
            if (attribute?.getModifier(settings.key) != null) {
                attribute.removeModifier(settings.key)
            }
        }
    }

    companion object {
        val SETTINGS = Trait.Settings(
            key = key("bouncy"),
            name = "Bouncy",
            traitColor = Colors.VERY_GREEN,
            itemProvider = ItemBuilder(Material.SLIME_BALL),
            descriptionProvider = { "You are very bouncy." },
            provider = ::Bouncy
        )
    }
}