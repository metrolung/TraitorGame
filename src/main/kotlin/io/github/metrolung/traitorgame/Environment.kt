package io.github.metrolung.traitorgame

import com.github.retrooper.packetevents.protocol.world.clock.ClockNetworkState
import com.github.retrooper.packetevents.protocol.world.clock.WorldClock
import com.github.retrooper.packetevents.protocol.world.clock.WorldClocks
import com.github.retrooper.packetevents.util.Either
import com.github.retrooper.packetevents.util.mappings.IRegistry
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTimeUpdate
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import net.kyori.adventure.key.Key
import net.minecraft.core.BlockPos
import net.minecraft.world.attribute.EnvironmentAttribute
import net.minecraft.world.attribute.EnvironmentAttributes
import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.Server
import org.bukkit.craftbukkit.CraftWorld
import org.bukkit.entity.Player
import org.joml.Vector3fc
import org.joml.Vector4fc
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

object Environment {
    enum class ColorAttribute(val attributeName: String, internal val nmsEnvironmentAttribute: Either<EnvironmentAttribute<Vector3fc>, EnvironmentAttribute<Vector4fc>>) {
        FogColor("fog_color", Either.createLeft(EnvironmentAttributes.FOG_COLOR)),
        SkyColor("sky_color", Either.createLeft(EnvironmentAttributes.SKY_COLOR) ),
        AmbientLightColor("ambient_light_color", Either.createLeft(EnvironmentAttributes.AMBIENT_LIGHT_COLOR) ),
        BlockLightTint("block_light_tint", Either.createLeft(EnvironmentAttributes.BLOCK_LIGHT_TINT) ),
    }

    enum class ValueAttribute(val attributeName: String, internal val nmsEnvironmentAttribute: EnvironmentAttribute<Float>) {
        CloudFogEndDistance("cloud_fog_end_distance", EnvironmentAttributes.CLOUD_FOG_END_DISTANCE),
        FogEndDistance("fog_end_distance", EnvironmentAttributes.FOG_END_DISTANCE),
        FogStartDistance("fog_start_distance", EnvironmentAttributes.FOG_START_DISTANCE)
    }

    fun initClocks(server: Server) {
        // yeah lets just have 2 billion different ways to access the registries to do achieve different things
        val clocks = RegistryAccess.registryAccess().getRegistry(RegistryKey.WORLD_CLOCK)

        for (attribute in ColorAttribute.entries) {
            val resetClock = clocks[Key.key("environment:${attribute.attributeName}/reset")]!!
            val redClock = clocks[Key.key("environment:${attribute.attributeName}/r")]!!
            val greenClock = clocks[Key.key("environment:${attribute.attributeName}/g")]!!
            val blueClock = clocks[Key.key("environment:${attribute.attributeName}/b")]!!

            for (world in server.worlds) {
                world.setClockPaused(resetClock, true)
                world.setFullTime(resetClock, 0L)
                world.setClockPaused(redClock, true)
                world.setFullTime(redClock, 0L)
                world.setClockPaused(greenClock, true)
                world.setFullTime(greenClock, 0L)
                world.setClockPaused(blueClock, true)
                world.setFullTime(blueClock, 0L)
            }
        }

        for (attribute in ValueAttribute.entries) {
            val resetClock = clocks[Key.key("environment:${attribute.attributeName}/reset")]!!
            val valueClock = clocks[Key.key("environment:${attribute.attributeName}/value")]!!

            for (world in server.worlds) {
                world.setClockPaused(resetClock, true)
                world.setFullTime(resetClock, 0L)
                world.setClockPaused(valueClock, true)
                world.setFullTime(valueClock, 0L)
            }
        }

    }

    fun getValueAt(location: Location, attribute: ValueAttribute): Float {
        val nmsLevel = (location.world as CraftWorld).handle
        val nmsBlockPos = BlockPos(location.blockX, location.blockY, location.blockZ)

        val value = nmsLevel.environmentAttributes().getValue(attribute.nmsEnvironmentAttribute, nmsBlockPos) as Float
        return value
    }

    fun getColorAt(location: Location, attribute: ColorAttribute): Color {
        val nmsLevel = (location.world as CraftWorld).handle
        val nmsBlockPos = BlockPos(location.blockX, location.blockY, location.blockZ)

        val nmsAttr = attribute.nmsEnvironmentAttribute

        val a: Int
        val r: Int
        val g: Int
        val b: Int
        if (nmsAttr.isLeft) {
            val color = nmsLevel.environmentAttributes().getValue(nmsAttr.left!!, nmsBlockPos)

            a = 0xFF
            r = (color.x() * 255).roundToInt() and 0xFF
            g = (color.y() * 255).roundToInt() and 0xFF
            b = (color.z() * 255).roundToInt() and 0xFF
        } else {
            val color = nmsLevel.environmentAttributes().getValue(nmsAttr.right!!, nmsBlockPos)

            a = (color.w() * 255).roundToInt() and 0xFF
            r = (color.x() * 255).roundToInt() and 0xFF
            g = (color.y() * 255).roundToInt() and 0xFF
            b = (color.z() * 255).roundToInt() and 0xFF
        }

        return Color.fromARGB(a, r, g, b)
    }

    private fun sendPacket(player: Player, update: Map<WorldClock, ClockNetworkState>) {
        val gameTime = player.world.gameTime
        sendPacket(player, WrapperPlayServerTimeUpdate(gameTime, update))
    }

    fun setValue(player: Player, attribute: ValueAttribute, value: Float?) {
        val clocks = player.user.getRegistry(WorldClocks.getRegistry().registryKey)!! as IRegistry<WorldClock>

        val resetClock = clocks.getByName("environment:${attribute.attributeName}/reset")!!
        val valueClock = clocks.getByName("environment:${attribute.attributeName}/value")!!

        val update = if (value == null) {
            mapOf(
                resetClock to ClockNetworkState(0, 0f, 0f),
                valueClock to ClockNetworkState(0, 0f, 0f),
            )
        } else {
            val wholeValue = value.toLong()
            val fractional = (value - wholeValue).absoluteValue

            val wholeOffset = (wholeValue + 10000001L).coerceIn(1, 20000001L)

            mapOf(
                resetClock to ClockNetworkState(1, 0f, 0f),
                valueClock to ClockNetworkState(wholeOffset, fractional, 0f),
            )
        }

        sendPacket(player, update)
    }

    fun setColor(player: Player, attribute: ColorAttribute, color: Color?) {
        val clocks = player.user.getRegistry(WorldClocks.getRegistry().registryKey)!! as IRegistry<WorldClock>

        val resetClock = clocks.getByName("environment:${attribute.attributeName}/reset")!!
        val redClock = clocks.getByName("environment:${attribute.attributeName}/r")!!
        val greenClock = clocks.getByName("environment:${attribute.attributeName}/g")!!
        val blueClock = clocks.getByName("environment:${attribute.attributeName}/b")!!

        val update =  if (color == null) {
            mapOf(
                resetClock to ClockNetworkState(0, 0f, 0f),
                redClock to ClockNetworkState(0, 0f, 0f),
                greenClock to ClockNetworkState(0, 0f, 0f),
                blueClock to ClockNetworkState(0, 0f, 0f),
            )
        } else {
            mapOf(
                resetClock to ClockNetworkState(1, 0f, 0f),
                redClock to ClockNetworkState(color.red.toLong(), 0f, 0f),
                greenClock to ClockNetworkState(color.green.toLong(), 0f, 0f),
                blueClock to ClockNetworkState(color.blue.toLong(), 0f, 0f),
            )
        }

        sendPacket(player, update)
    }

}