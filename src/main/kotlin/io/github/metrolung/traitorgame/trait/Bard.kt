package io.github.metrolung.traitorgame.trait

import com.xxmicloxx.NoteBlockAPI.model.SoundCategory
import com.xxmicloxx.NoteBlockAPI.songplayer.EntitySongPlayer
import com.xxmicloxx.NoteBlockAPI.songplayer.SongPlayer
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.isBedrock
import io.github.metrolung.traitorgame.plugin
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.util.HSVLike
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import xyz.xenondevs.invui.item.ItemBuilder

class Bard : Trait {
    var songPlayer: SongPlayer? = null
    var nowPlayingSection: Section? = null

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            if (player.isBedrock) {
                event.player.entity?.give(TRUMPET_NO_CONSUMABLE)
            } else {
                event.player.entity?.give(TRUMPET)
            }
        }

        val server = event.session.server
        nowPlayingSection = event.plugin.actionBarManager.newSection {
            val songPlayer = songPlayer ?: return@newSection null
            val song = songPlayer.song ?: return@newSection null

            "Now playing ${song.title}".colored(TextColor.color(HSVLike.hsvLike(server.currentTick / 360f % 1f, 1f, 1f)))
        }
        nowPlayingSection?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        stopPlaying(event.player)
        nowPlayingSection?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }

    override fun onInteract(event: TraitEvent.InteractionEvent) {
        if (event.itemStack?.special == "trumpet") {
            event.handle()

            if (event.player.isBedrock) {
                event.isAnimated = true
            }

            if (songPlayer == null) {
                startPlaying(event.player)
            } else {
                stopPlaying(event.player)
                startPlaying(event.player)
            }
        }
    }

    override fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) {
        if (event.isKilling || event.attackingEntity != null) {
            stopPlaying(event.player)
        }
    }

    override fun onStopUsing(event: TraitEvent.StopUsing) {
        if (songPlayer != null) {
            val attribute = event.player.entity.getAttribute(Attribute.MOVEMENT_SPEED) ?: return

            if (attribute.getModifier(settings.key) == null) {
                attribute.addModifier(
                    AttributeModifier(
                        settings.key,
                        -0.8,
                        AttributeModifier.Operation.MULTIPLY_SCALAR_1
                    )
                )
            }
        }
    }

    fun stopPlaying(player: SessionPlayer) {
        val songPlayer = this.songPlayer ?: return
        this.songPlayer = null

        songPlayer.isPlaying = false
        songPlayer.destroy()

        player.whenOnline { player ->
            val attribute = player.entity.getAttribute(Attribute.MOVEMENT_SPEED)
            attribute?.removeModifier(settings.key)
        }
    }

    fun startPlaying(player: OnlineSessionPlayer) {
        if (this.songPlayer != null) {
            return
        }

        val song = player.plugin.songManager.randomSong() ?: return
        val songPlayer = EntitySongPlayer(song, SoundCategory.RECORDS)
        songPlayer.addPlayer(player.entity)
        songPlayer.entity = player.entity
        songPlayer.isPlaying = true
        songPlayer.isEnable10Octave = true
        songPlayer.distance = RADIUS.toInt()


        for (player in player.session.players.values) {
            songPlayer.addPlayer(player.uniqueId)
        }

        if (player.isBedrock) {
            val attribute = player.entity.getAttribute(Attribute.MOVEMENT_SPEED)
            attribute?.addModifier(AttributeModifier(settings.key, -0.8, AttributeModifier.Operation.MULTIPLY_SCALAR_1))
        }

        this.songPlayer = songPlayer
    }

    override fun onTick(event: TraitEvent.TickEvent) {
        val songPlayer = this.songPlayer ?: return

        val player = event.player.onlineSessionPlayer ?: run {
            stopPlaying(event.player)
            return
        }

        val holdingTrumpet = player.entity.inventory.itemInMainHand.special == "trumpet" ||
            player.entity.inventory.itemInOffHand.special == "trumpet"

        if (!holdingTrumpet) {
            stopPlaying(event.player)
            return
        }

        if (!songPlayer.isPlaying) {
            // play next
            stopPlaying(event.player)
            event.player.ifOnline { player -> startPlaying(player) }
        }

        if (event.tick % 20 == 0) {
            val playingLocation = player.entity.location
            val nearbyPlayers = playingLocation.world.getNearbyPlayers(playingLocation, RADIUS) {
                it.location.distanceSquared(playingLocation) <= RADIUS_SQUARED
            }
            for (player in nearbyPlayers) {
                player.addPotionEffect(PotionEffect(PotionEffectType.REGENERATION, 40, 0))
                Particle.NOTE.builder()
                    .location(playingLocation.clone().add(0.0, 1.6, 0.0))
                    .receivers(player)
                    .spawn()
            }
        }
//        val nearby = event.player.entity?.(20, 20, 20)
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        const val RADIUS = 16.0
        const val RADIUS_SQUARED = RADIUS*RADIUS

        val TRUMPET_NO_CONSUMABLE: ItemStack
            get() = ItemStack.of(Material.GOLDEN_NAUTILUS_ARMOR).apply {
                this.setData(DataComponentTypes.ITEM_NAME, Component.text("Trumpet"))
                this.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)

                this.special = "trumpet"
                this.traitItem = SETTINGS.key
                this.isEphemeral = true
                this.isBound = true
            }

        val TRUMPET: ItemStack
            get() = TRUMPET_NO_CONSUMABLE.apply {
                this.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable()
                    .consumeSeconds(1000f)
                    .hasConsumeParticles(false)
                    .animation(ItemUseAnimation.BOW)
                    .build()
                )
            }


        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("bard"),
            name = "Bard",
            traitColor = Colors.SURVIVOR_TEAL,
            itemProvider = ItemBuilder(Material.GOLDEN_NAUTILUS_ARMOR),
            descriptionProvider = { "You can play music that gives nearby players stats." },
            provider = { Bard() }
        )
    }
}