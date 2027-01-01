package io.github.metrolung.traitorgame

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemSwingAnimation
import com.github.retrooper.packetevents.protocol.player.InteractionHand
import com.github.retrooper.packetevents.wrapper.PacketWrapper
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityAnimation
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSwingAnimation
import io.papermc.paper.datacomponent.item.SwingAnimation
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.title.Title
import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.Registry
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.map.MinecraftFont
import org.bukkit.scoreboard.Team
import org.bukkit.util.Transformation
import org.joml.AxisAngle4f
import org.joml.Vector3f
import java.time.Duration
import java.util.Optional
import kotlin.math.ceil
import kotlin.math.max
import kotlin.time.Duration.Companion.seconds


val MiniMessage: MiniMessage
    get() = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()

val String.component: TextComponent
    get() = Component.text(this)

fun String.colored(color: TextColor) = Component.text(this, color)
fun String.colored(color: Int) = Component.text(this, TextColor.color(color))

fun Component.append(s: String) = this.append(Component.text(s))

fun EquipmentSlot.getIndex(player: Player): Int {
    return when (this) {
        EquipmentSlot.HAND -> player.inventory.heldItemSlot
        EquipmentSlot.OFF_HAND -> 40
        EquipmentSlot.FEET -> 36
        EquipmentSlot.LEGS -> 37
        EquipmentSlot.CHEST -> 38
        EquipmentSlot.HEAD -> 39
        EquipmentSlot.BODY -> 41
        EquipmentSlot.SADDLE -> -1
    }
}

fun Transformation(
    translation: Vector3f = Vector3f(),
    leftRotation: AxisAngle4f = AxisAngle4f(),
    scale: Vector3f = Vector3f(1f, 1f, 1f),
    rightRotation: AxisAngle4f = AxisAngle4f()
): Transformation = Transformation(translation, leftRotation, scale, rightRotation)

fun Location.isSameBlockAs(other: Location): Boolean
    = this.world.key == other.world.key
        && this.blockX == other.blockX
        && this.blockY == other.blockY
        && this.blockZ == other.blockZ

fun String.camelToSnakeCase(): String {
    val pattern = "(?<=.)[A-Z]".toRegex()
    return this.replace(pattern, "_$0").lowercase()
}

fun <T : Any> T?.optional(): Optional<T> = Optional.ofNullable(this)


// if this works im a genius
fun getImperfectComponentWidth(component: Component): Int {
    fun recursive(component: Component, parentIsBold: Boolean): Int {
        var width = 0

        val isBold = parentIsBold || component.hasDecoration(TextDecoration.BOLD)

        if (component is TextComponent) {
            val s = component.content()

            if (s.isNotEmpty()) {
                width += MinecraftFont.Font.getWidth(s)
                if (isBold) {
                    width += s.count { it != ' ' }
                }

                width += 1
            }
        }

        for (child in component.children()) {
            val childWidth = recursive(child, isBold)
            width += childWidth
        }

        return width
    }

    return max(recursive(component, false) - 1, 0)
}

fun Player.resetStats(
    skipBasicStats: Boolean = false,
    skipAttributes: Boolean = false,
    skipAdvancements: Boolean = false,
    skipInventory: Boolean = false,
    skipEnderChest: Boolean = false,
    skipResetEnvironment: Boolean = false,
) {
    this.resetSpecificStats(
        resetBasicStats = !skipBasicStats,
        resetAttributes = !skipAttributes,
        resetAdvancements = !skipAdvancements,
        resetInventory = !skipInventory,
        resetEnderChest = !skipEnderChest,
        resetEnvironment = !skipResetEnvironment
    )
}


private val BLACKLISTED_ATTRIBUTES = setOf(
    Attribute.WAYPOINT_TRANSMIT_RANGE.key,
    Attribute.WAYPOINT_RECEIVE_RANGE.key
)
fun Player.resetSpecificStats(
    resetBasicStats: Boolean = false,
    resetAttributes: Boolean = false,
    resetAdvancements: Boolean = false,
    resetInventory: Boolean = false,
    resetEnderChest: Boolean = resetInventory,
    resetEnvironment: Boolean = false,
) {
    if (resetAttributes) {
        val type = this.type

        for (attribute in Registry.ATTRIBUTE.stream()) {
            if (attribute.key in BLACKLISTED_ATTRIBUTES) {
                continue
            }

            val attributeInstance = getAttribute(attribute) ?: continue
            for (modifier in attributeInstance.modifiers) {
                attributeInstance.removeModifier(modifier)
            }

            val defaultAttribute = type.defaultAttributes.getAttribute(attribute) ?: continue
            attributeInstance.baseValue = defaultAttribute.baseValue
        }

        this.setWaypointVisibility(false)
    }

    if (resetBasicStats) {
        if (this.isDead) {
            this.spigot().respawn()
        }

        health = getAttribute(Attribute.MAX_HEALTH)!!.attribute.defaultValue
        foodLevel = 20
        saturation = 5.0f

        level = 0
        exp = 0f
        totalExperience = 0

        clearActivePotionEffects()
    }

    if (resetInventory) {
        inventory.clear()
    }

    if (resetEnderChest) {
        enderChest.clear()
    }

    if (resetAdvancements) {
        for (advancement in server.advancementIterator()) {
            val progress = getAdvancementProgress(advancement)
            for (criteria in progress.awardedCriteria) {
                progress.revokeCriteria(criteria)
            }
        }
    }

    if (resetEnvironment) {
        for (attribute in Environment.ValueAttribute.entries) {
            Environment.setValue(this, attribute, null)
        }
        for (attribute in Environment.ColorAttribute.entries) {
            Environment.setColor(this, attribute, null)
        }
    }
}

fun Player.setNametagVisibility(shown: Boolean) {
    val scoreboard = scoreboard
    val team = scoreboard.getTeam("nametag_hidden") ?: scoreboard.registerNewTeam("nametag_hidden")
    team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER)
    if (shown)
        team.removePlayer(this)
    else
        team.addPlayer(this)
}

fun Player.setWaypointVisibility(shown: Boolean) {
    val attribute = this.getAttribute(Attribute.WAYPOINT_TRANSMIT_RANGE)!!
    val waypointIdentifier = key("hide_waypoint")

    attribute.removeModifier(waypointIdentifier)
    if (!shown) {
        attribute.addModifier(AttributeModifier(waypointIdentifier, -60_000_000.0, AttributeModifier.Operation.ADD_NUMBER))
    }
}

//fun LivingEntity.setHeadYaw(yaw: Float) {
//    for (entity in this.getNearbyEntities(100.0, 100.0, 100.0)) {
//        if (entity is Player) {
//            PacketEvents.getAPI().playerManager.sendPacket(entity,
//                WrapperPlayServerEntityHeadLook(entityId, server.currentTick.toFloat()))
//        }
//    }
//}

fun Audience.sendTitle(
    title: Component = Component.text(""),
    subtitle: Component = Component.text(""),
    fadeIn: Double = 0.0,
    stay: Double = 4.0,
    fadeOut: Double = 0.0
) {
    val title = Title.title(
        title,
        subtitle,
        Title.Times.times(
            Duration.ofMillis((fadeIn * 1000).toLong()),
            Duration.ofMillis((stay * 1000).toLong()),
            Duration.ofMillis((fadeOut * 1000).toLong())
        )
    )
    this.showTitle(title)
}


inline fun Boolean.then(other: () -> Unit) {
    if (this) {
        other()
    }
}

inline fun Boolean?.then(other: () -> Unit) {
    if (this == true) {
        other()
    }
}

fun <T> Collection<T>.anyNoShortCircuit(predicate: (T) -> Boolean): Boolean {
    var pass = false
    for (item in this) {
        if (predicate(item))
            pass = true
    }
    return pass
}

fun <T> Collection<T>.allNoShortCircuit(predicate: (T) -> Boolean): Boolean {
    var pass = true
    for (item in this) {
        if (!predicate(item))
            pass = false
    }
    return pass
}

fun <T> Collection<T>.noneNoShortCircuit(predicate: (T) -> Boolean): Boolean {
    var pass = true

    for (item in this) {
        if (predicate(item))
            pass = false
    }
    return pass
}

fun ticksAsText(ticks: Int): String = ceil(ticks / 20.0).toInt().seconds.toString()

fun sendPacket(player: Player, wrapper: PacketWrapper<*>) = PacketEvents.getAPI().playerManager.sendPacket(player, wrapper)
val Player.user get() = PacketEvents.getAPI().playerManager.getUser(this)!!


fun Player.sendWakeupAnimation() {
    sendPacket(this, WrapperPlayServerEntityAnimation(this.entityId, WrapperPlayServerEntityAnimation.EntityAnimationType.WAKE_UP))
}

fun Player.swingHandClientside(equipmentSlot: EquipmentSlot, swingAnimation: SwingAnimation? = null) {
    val swingAnimation = if (swingAnimation != null) {
        when (swingAnimation.type()) {
            SwingAnimation.Animation.NONE -> ItemSwingAnimation(ItemSwingAnimation.Type.NONE, swingAnimation.duration())
            SwingAnimation.Animation.WHACK -> ItemSwingAnimation(ItemSwingAnimation.Type.WHACK, swingAnimation.duration())
            SwingAnimation.Animation.STAB -> ItemSwingAnimation(ItemSwingAnimation.Type.STAB, swingAnimation.duration())
        }
    } else {
        ItemSwingAnimation(ItemSwingAnimation.Type.WHACK, 6)
    }

    if (equipmentSlot == EquipmentSlot.HAND) {
        sendPacket(
            this, WrapperPlayServerSwingAnimation(
                this.entityId,
                InteractionHand.MAIN_HAND,
                swingAnimation
            )
        )
    } else if (equipmentSlot == EquipmentSlot.OFF_HAND) {
        sendPacket(
            this, WrapperPlayServerSwingAnimation(
                this.entityId,
                InteractionHand.MAIN_HAND,
                swingAnimation
            )
        )
    }
}

fun Component.onClick(options: ClickCallback.Options = ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build(), callback: (Audience) -> Unit): Component {
    return this.clickEvent(ClickEvent.callback(callback, options))
}

fun Component.onClick(command: String): Component {
    return this.clickEvent(ClickEvent.runCommand(command))
}

fun Color.lerp(other: Color, time: Float): Color = Color.fromARGB(
    this.alpha.lerp(other.alpha, time).coerceIn(0, 255),
    this.red.lerp(other.red, time).coerceIn(0, 255),
    this.green.lerp(other.green, time).coerceIn(0, 255),
    this.blue.lerp(other.blue, time).coerceIn(0, 255),
)

fun Double.lerp(other: Double, time: Double): Double = (other - this) * time + this
fun Int.lerp(other: Int, time: Float): Int = ((other - this) * time + this).toInt()
fun Float.lerp(other: Float, time: Float): Float = (other - this) * time + this

operator fun Int.times(boolean: Boolean): Int = if (boolean) this else 0
operator fun Long.times(boolean: Boolean): Long = if (boolean) this else 0
operator fun Byte.times(boolean: Boolean): Byte = if (boolean) this else 0
operator fun Short.times(boolean: Boolean): Short = if (boolean) this else 0
operator fun Float.times(boolean: Boolean): Float = if (boolean) this else 0F
operator fun Double.times(boolean: Boolean): Double = if (boolean) this else 0.0