package io.github.metrolung.traitorgame.trait.traits

import com.xxmicloxx.NoteBlockAPI.model.SoundCategory
import com.xxmicloxx.NoteBlockAPI.songplayer.EntitySongPlayer
import com.xxmicloxx.NoteBlockAPI.songplayer.SongPlayer
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.ItemStacks.special
import io.github.metrolung.traitorgame.ItemStacks.traitItem
import io.github.metrolung.traitorgame.OnlineSessionPlayer
import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.Session
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.isBedrock
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.plugin
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.util.HSVLike
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

class Bard(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    var currentSongName by data.field(key("last_song_name"), PersistentDataType.STRING)
    var songPlayer: SongPlayer? = null
    var nowPlayingSection by data.field(key("section"), Section.RefDataType(player.session.actionBarManager))

    override fun onDeinit(event: TraitEvent.DeinitEvent) {
        stopPlaying(event.player)
    }

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        event.player.whenOnline { player ->
            if (player.isBedrock) {
                event.player.entity?.give(TRUMPET_NO_CONSUMABLE)
            } else {
                event.player.entity?.give(TRUMPET)
            }
        }

        nowPlayingSection = event.session.actionBarManager.newSection(BardSection(this))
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
        this.currentSongName = null

        songPlayer.isPlaying = false
        songPlayer.destroy()

        player.whenOnline { player ->
            val attribute = player.entity.getAttribute(Attribute.MOVEMENT_SPEED)
            attribute?.removeModifier(settings.key)
        }
    }

    override fun onQuitServer(event: TraitEvent.QuitServerEvent) {
        stopPlaying(event.player)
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
        this.currentSongName = song.title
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

        if (event.tick % 10 == 0) {
            val playingLocation = player.entity.location
            val nearbyPlayers = playingLocation.world.getNearbyPlayers(playingLocation, RADIUS) {
                it.location.distanceSquared(playingLocation) <= RADIUS_SQUARED
            }
            for (player in nearbyPlayers) {
                if (!player.hasPotionEffect(PotionEffectType.REGENERATION))
                    player.addPotionEffect(PotionEffect(PotionEffectType.REGENERATION, 50, 0))
                Particle.NOTE.builder()
                    .location(playingLocation.clone().add(0.0, 1.6, 0.0))
                    .receivers(player)
                    .spawn()
            }
        }
    }

    class BardSection(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(
            trait: Bard
        ): this(MutableDataContainer().apply {
            this[playerKey(trait.player.session)] = trait.player
            this[traitKey(trait.player)] = trait
        })

        override val settings: PersistentProvider.Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider { manager ->
            val player = data[playerKey(manager.session)] ?: return@MessageProvider null
            val bardTrait = data[traitKey(player)] as? Bard ?: return@MessageProvider null

            val lastSongName = bardTrait.currentSongName ?: return@MessageProvider null

            "Now playing $lastSongName".colored(TextColor.color(HSVLike.hsvLike(manager.session.server.currentTick / 360f % 1f, 1f, 1f)))
        }

        companion object {
            fun playerKey(session: Session) = PersistentDataKey.of(key("player"), SessionPlayer.RefDataType(session))
            fun traitKey(player: SessionPlayer) = PersistentDataKey.of(key("trait"), Trait.RefDataType(player))

            val SETTINGS = PersistentProvider.Settings(
                key = key("bard_section"),
                provider = ::BardSection
            )
        }
    }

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
            key = key("bard"),
            name = "Bard",
            traitColor = Colors.SURVIVOR_TEAL,
            itemProvider = ItemBuilder(Material.GOLDEN_NAUTILUS_ARMOR),
            descriptionProvider = { "You can play music that gives nearby players healing." },
            provider = ::Bard
        )
    }
}