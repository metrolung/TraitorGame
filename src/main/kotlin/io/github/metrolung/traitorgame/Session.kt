package io.github.metrolung.traitorgame

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent
import com.destroystokyo.paper.event.server.ServerTickEndEvent
import com.github.retrooper.packetevents.event.PacketListener
import com.github.retrooper.packetevents.event.PacketListenerCommon
import com.github.retrooper.packetevents.event.PacketReceiveEvent
import com.github.retrooper.packetevents.event.PacketSendEvent
import com.github.retrooper.packetevents.protocol.packettype.PacketType
import com.github.retrooper.packetevents.protocol.player.DiggingAction
import com.github.retrooper.packetevents.protocol.player.Equipment
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerDigging
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment
import io.github.metrolung.traitorgame.Entities.interactionPassthrough
import io.github.metrolung.traitorgame.Entities.noHopperPickup
import io.github.metrolung.traitorgame.Entities.noMerge
import io.github.metrolung.traitorgame.Entities.noPickupBy
import io.github.metrolung.traitorgame.ItemStacks.isConcealed
import io.github.metrolung.traitorgame.ItemStacks.isBound
import io.github.metrolung.traitorgame.ItemStacks.isEphemeral
import io.github.metrolung.traitorgame.achievements.Achievement
import io.github.metrolung.traitorgame.achievements.TheFinalStage
import io.github.metrolung.traitorgame.communication.InfoPresenter
import io.github.metrolung.traitorgame.communication.actionbar.ActionBarManager
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.communication.waypoints.Tracker
import io.github.metrolung.traitorgame.communication.waypoints.WaypointManager
import io.github.metrolung.traitorgame.data.KeyDataType
import io.github.metrolung.traitorgame.data.ListDataType
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.data.OptionalDataType
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Survivor
import io.github.metrolung.traitorgame.trait.traits.Forensic
import io.github.metrolung.traitorgame.trait.traits.Ghost
import io.github.metrolung.traitorgame.trait.traits.LastChance
import io.github.metrolung.traitorgame.trait.traits.Muted
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.retrooper.packetevents.util.SpigotConversionUtil
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent
import io.papermc.paper.event.inventory.PlayerBundleItemSelectEvent
import io.papermc.paper.event.player.AsyncChatEvent
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import net.minecraft.util.Ease
import org.bukkit.Color
import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.Server
import org.bukkit.attribute.Attribute
import org.bukkit.block.Shelf
import org.bukkit.entity.EnderDragon
import org.bukkit.entity.EntityType
import org.bukkit.entity.Interaction
import org.bukkit.entity.Item
import org.bukkit.entity.Mannequin
import org.bukkit.entity.Player
import org.bukkit.entity.Pose
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.SignChangeEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.entity.EntityPickupItemEvent
import org.bukkit.event.entity.ItemMergeEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryPickupItemEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.inventory.PrepareItemCraftEvent
import org.bukkit.event.player.PlayerAdvancementDoneEvent
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.PlayerInventory
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import org.bukkit.util.BlockIterator
import org.geysermc.event.subscribe.Subscribe
import org.geysermc.floodgate.api.event.skin.SkinApplyEvent
import java.util.*
import kotlin.collections.component1
import kotlin.collections.mutableSetOf
import kotlin.collections.set
import kotlin.collections.toList
import kotlin.jvm.optionals.getOrNull
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.properties.Delegates
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

class Session(
    val server: Server,
    val plugin: TraitorGamePlugin,
    val manager: SessionManager,
    val settings: SessionSettings,
    val data: MutableDataContainer,
    isActive: Boolean = false,
    availableTraits: Iterable<Trait.Settings?> = mutableListOf()
) : Listener, PacketListener {
    private val achievements: MutableSet<Achievement> = mutableSetOf()

    val actionBarManager = ActionBarManager(this)
    val waypointManager = WaypointManager(this)

    var isActive: Boolean = isActive
        private set

    private val itemConcealedMessage = actionBarManager.newSection(PersistentProvider.StaticMessage("Item concealed".component))

    var timeUntilNextMeeting: Int? = 0
        private set

    var activeMeeting: Meeting? = null
        private set
    var hasFirstMeetingOccurred: Boolean = false
        private set

    var listenerCommon: PacketListenerCommon? = null

    val availableTraits: List<Trait.Settings?>
        field: MutableList<Trait.Settings?> = availableTraits.toMutableList()

    val players: Map<UUID, SessionPlayer>
        field: MutableMap<UUID, SessionPlayer> = mutableMapOf() // players.associateByTo(mutableMapOf(), SessionPlayer::uniqueId)

    val corpses: Map<UUID, SessionCorpse>
        field: MutableMap<UUID, SessionCorpse> = mutableMapOf()



//    init {
////        this.bellLabel = settings.bellLocation.getWorld()
////            .createEntity(settings.bellLocation, TextDisplay::class.java)
////        this.bellBlock = settings.bellLocation.getWorld()
////            .createEntity(settings.bellLocation, BlockDisplay::class.java)
//    }

    fun deinit() {
        activeMeeting?.deinit()
        waypointManager.deinit()

//        for (player in server.onlinePlayers) {
//            listAll(player)
//        }

//        forAllPlayers { sessionPlayer ->
//            waypointsManager.unwatchAllTrackers(sessionPlayer.uniqueId, true)
//            actionBarManager.unwatchAllSections(sessionPlayer.uniqueId, true)
//        }

        forAllPlayers { player ->
            doTraitEvent(TraitEvent.DeinitEvent(this, player), Trait::onDeinit, true)
        }
    }

    fun sendBack(player: UUID): String {
        val sessionPlayer = players[player] ?: return "You are not a player"
        val locationPreMeeting = sessionPlayer.returnLocation ?: return "Nowhere to return to"

        if (!sessionPlayer.canReturn) {
            return "You may not use /back at this time"
        }

        if (!sessionPlayer.isAlive) {
            return "You are not alive"
        }

        sessionPlayer.entity?.teleport(locationPreMeeting)
        sessionPlayer.entity?.playSound(Sound.sound {
            it.source(Sound.Source.PLAYER)
            it.type(NamespacedKey.minecraft("entity.player.teleport"))
        })

        sessionPlayer.returnLocation = null
        return "Teleported"
    }

    fun locationNearBell(location: Location): Boolean {
        val center = settings.bellLocation.toCenterLocation()

        return location.world.key == center.world.key && location.distanceSquared(center) < 6*6
    }

    fun circleBell(player: Player, radians: Double, distance: Double) {
        val pos = settings.bellLocation.toCenterLocation()
        pos.yaw = (radians*180/Math.PI).toFloat()
        pos.pitch = player.pitch
        pos.add(
            sin(radians)*distance,
            0.0,
            -cos(radians)*distance
        )

        val posY = pos.world.getHighestBlockYAt(pos) + 1
        pos.y = posY.toDouble()

        player.teleport(pos)
    }

    fun gatherAroundBell() {
        val center = settings.bellLocation.toCenterLocation()
        val spectatorLocation = center.add(0.0, 2.0, 0.0)
        for (player in players.values) {
            player.whenOnline { player ->
                if (player.entity.gameMode == GameMode.SPECTATOR) {
                    player.entity.teleport(spectatorLocation)
                    return@whenOnline
                }

                circleBell(player.entity, Random.nextDouble(-Math.PI, Math.PI), 4.0)
            }
        }
    }

    fun initPlayer(sessionPlayer: OnlineSessionPlayer, location: Location? = null) {
        val entity = sessionPlayer.entity

        forAllPlayers { otherPlayer ->
            if (sessionPlayer.uniqueId == otherPlayer.uniqueId) {
                return@forAllPlayers
            }
            otherPlayer.tracker.watch(sessionPlayer.uniqueId)
            sessionPlayer.tracker.watch(otherPlayer.uniqueId)
        }

        sessionPlayer.entity.waypointStyle

        sessionPlayer.tracker.color = Color.WHITE

        entity.resetStats()
        sessionPlayer.updateAppearance()

        if (location == null) {
            circleBell(entity, Random.nextDouble(-Math.PI, Math.PI), 4.0)
        } else {
            sessionPlayer.entity.teleport(location)
        }

        if (entity.gameMode == GameMode.SPECTATOR) {
            entity.gameMode = GameMode.SURVIVAL
        }
    }

    private fun presentRole(sessionPlayer: SessionPlayer) {
        sessionPlayer.giveTrait(LastChance.SETTINGS.provider, TraitCause.AssignedToAll, false)
        sessionPlayer.giveRoleTraits()

        val randomTrait = availableTraits.removeLastOrNull()
        if (randomTrait != null) {
            sessionPlayer.giveTrait(randomTrait.provider, TraitCause.Primary, false)
        }

        sessionPlayer.whenOnline { sessionPlayer ->
            println("sessionPlayer onlien")
            sessionPlayer.entity.inventory.heldItemSlot = 8
            InfoPresenter.playRolePresentation(sessionPlayer)
        }
    }

    fun startSession() {
        if (isActive) {
            return
        }

        val roles = generateRolePool(
            server.onlinePlayers.size,
            settings.traitorCount,
            settings.evilNeutralCount,
            settings.passiveNeutralCount,
        )
        availableTraits.addAll(generatePrimaryTraitPool(server.onlinePlayers.size))

        for ((idx, player) in server.onlinePlayers.withIndex()) {
            val role = roles[idx]

            addNewPlayer(
                player = player,
                role = role
            )
//            val sessionPlayer = SessionPlayer(
//                uniqueId = player.uniqueId,
//                name = player.name,
//                roleProvider = role,
//                session = this,
//                tracker = plugin.waypointsManager.newTracker(LocationProvider.Entity(player.uniqueId)).apply {
//                    interval = settings.waypointUpdateIntervalTicks
//                }
//            )
//            players[player.uniqueId] = sessionPlayer
        }

        this.isActive = true

        timeUntilNextMeeting = settings.timeBetweenMeetingsTicks

        for (world in server.worlds) {
            for (entity in world.entities) {
                if (entity is Item) {
                    entity.remove()
                }
            }
        }

//        forAllPlayers { sessionPlayer ->
//            sessionPlayer.whenOnline { sessionPlayer ->
//                initPlayer(sessionPlayer)
//                InfoPresenter.playSuspense(sessionPlayer.entity)
//            }
//        }

    }

    /**
     * If none of the winners of [reason] are eligible to win, this will do nothing and return false.
     * This should be used by neutral traits trying to end the game prematurely.
     */
    fun tryToEndSession(reason: EndGameReason, quick: Boolean = false): Boolean {
        val defaultWinners = reason.determineDefaultWinners(this)
        if (defaultWinners.count { it.canWin } == 0) {
            return false
        }
        endSession(reason, quick)
        return true
    }

    fun endSession(reason: EndGameReason? = null, quick: Boolean = false) {
        manager.endSession(reason, quick)
    }

    fun endMeeting() {
        val meeting = activeMeeting ?: return

        for (sessionPlayer in players.values) {
            if (sessionPlayer.returnLocation != null) {
                sessionPlayer.canReturn = true

                sessionPlayer.ifOnline { player ->
                    meeting.openBackMenu(player)
                }
            }
        }

        activeMeeting = null
        meeting.deinit()

        meeting.meetingResult()

        forAllPlayers { player ->
            doTraitEvent(TraitEvent.MeetingEndedEvent(this, player), Trait::onMeetingEnded)
        }
    }

    fun onSessionEnd(reason: EndGameReason, quick: Boolean = false) {
        if (!this.isActive) {
            return
        }

        this.isActive = false
        endMeeting()

        val gameResult = determineGameResult(reason)

        val delayTicks = 60L
        val fadeTicks = 120L
        val fixEnvironmentAfterTicks = 100L
        var currentFade = 0
        
        for (corpse in corpses.values) {
            corpse.mannequin.remove()
            corpse.interaction.remove()
        }

        forAllPlayers { player ->
            doTraitEvent(TraitEvent.TakenEvent(this, player), Trait::onTraitTaken)
        }

        val endPart = {
            InfoPresenter.showEndGameMessage(server, gameResult)

            server.sendTitle(
                gameResult.reason.stylized.decorate(TextDecoration.BOLD),
                Component.text("GG").decorate(TextDecoration.BOLD).color(Colors.VERY_YELLOW.textColor),
                fadeIn = 1.0,
                stay = 2.0,
                fadeOut = 1.0,
            )

            server.playSound(gameResult.reason.winSound)

            forAllPlayers { player ->
                val entity = player.entity ?: return@forAllPlayers

                if (entity.gameMode == GameMode.SPECTATOR)
                    entity.gameMode = GameMode.SURVIVAL
            }

            if (!quick) {
                server.scheduler.runTaskLater(plugin, { ->
                    forAllPlayers { player ->
                        player.entity?.resetSpecificStats(resetEnvironment = true)
                    }
                }, fixEnvironmentAfterTicks)
            }
        }

        if (quick) {
            endPart()
            return
        }

        server.scheduler.runTaskLater(plugin, { ->
            val initialFogColors = mutableMapOf<UUID, Color>()
            val initialSkyColors = mutableMapOf<UUID, Color>()
            val initialAmbientLightColors = mutableMapOf<UUID, Color>()
            val initialCloudFogEnds = mutableMapOf<UUID, Float>()
            val initialFogStarts = mutableMapOf<UUID, Float>()
            val initialFogEnds = mutableMapOf<UUID, Float>()

            forAllPlayers { player ->
                player.ifOnline { player ->
                    initialFogColors[player.uniqueId] = Environment.getColorAt(player.entity.location, Environment.ColorAttribute.FogColor)
                    initialSkyColors[player.uniqueId] = Environment.getColorAt(player.entity.location, Environment.ColorAttribute.SkyColor)
                    initialAmbientLightColors[player.uniqueId] = Environment.getColorAt(player.entity.location, Environment.ColorAttribute.AmbientLightColor)
                    initialCloudFogEnds[player.uniqueId] = Environment.getValueAt(player.entity.location, Environment.ValueAttribute.CloudFogEndDistance)
                    initialFogStarts[player.uniqueId] = Environment.getValueAt(player.entity.location, Environment.ValueAttribute.FogStartDistance)
                    initialFogEnds[player.uniqueId] = Environment.getValueAt(player.entity.location, Environment.ValueAttribute.FogEndDistance)
                }
            }

            val finalColor = gameResult.reason.winColor.color().lerp(Color.BLACK, 0.5f)

            val fadeTask = server.scheduler.runTaskTimer(plugin, { ->
                forAllPlayers { player ->
                    val initialFogColor = initialFogColors[player.uniqueId] ?: return@forAllPlayers
                    val initialSkyColor = initialSkyColors[player.uniqueId] ?: return@forAllPlayers
                    val initialAmbientLightColor = initialAmbientLightColors[player.uniqueId] ?: return@forAllPlayers
                    val initialCloudFogEnd = initialCloudFogEnds[player.uniqueId] ?: return@forAllPlayers
                    val initialFogStart = initialFogStarts[player.uniqueId] ?: return@forAllPlayers
                    val initialFogEnd = initialFogEnds[player.uniqueId] ?: return@forAllPlayers

                    val time = (currentFade.toFloat() / fadeTicks) * 3

                    player.ifOnline { player ->
                        val lerpedFog: Color
                        val lerpedSky: Color
                        val lerpedAmbientLight: Color
                        val lerpedCloudFogEnd: Float
                        val lerpedFogStart: Float
                        val lerpedFogEnd: Float

                        if (time < 1) {
                            lerpedFog = initialFogColor.lerp(Color.BLACK, time)
                            lerpedSky = initialSkyColor.lerp(Color.BLACK, time)
                            lerpedAmbientLight = initialAmbientLightColor.lerp(Color.BLACK, time)
                            lerpedCloudFogEnd = initialCloudFogEnd.lerp(10f, Ease.outExpo(time))
                            lerpedFogStart = initialFogStart.lerp(1f, Ease.outExpo(time))
                            lerpedFogEnd = initialFogEnd.lerp(10f, Ease.outExpo(time))
                        } else {
                            lerpedFog = Color.BLACK.lerp(finalColor, max(0f, time-2))
                            lerpedSky = Color.BLACK.lerp(finalColor, max(0f, time-2))
                            lerpedAmbientLight = Color.BLACK.lerp(finalColor, max(0f, time-2))
                            lerpedCloudFogEnd = 10f
                            lerpedFogStart = 1f
                            lerpedFogEnd = 10f
                        }

                        Environment.setColor(
                            player.entity,
                            Environment.ColorAttribute.FogColor,
                            lerpedFog
                        )
                        Environment.setColor(
                            player.entity,
                            Environment.ColorAttribute.SkyColor,
                            lerpedSky
                        )
                        Environment.setColor(
                            player.entity,
                            Environment.ColorAttribute.AmbientLightColor,
                            lerpedAmbientLight
                        )
                        Environment.setValue(
                            player.entity,
                            Environment.ValueAttribute.CloudFogEndDistance,
                            lerpedCloudFogEnd
                        )
                        Environment.setValue(
                            player.entity,
                            Environment.ValueAttribute.FogStartDistance,
                            lerpedFogStart
                        )
                        Environment.setValue(
                            player.entity,
                            Environment.ValueAttribute.FogEndDistance,
                            lerpedFogEnd
                        )
                    }
                }

                currentFade += 1
            }, 0L, 1L)

            server.scheduler.runTaskLater(plugin, { ->
                fadeTask.cancel()

                endPart()
            }, fadeTicks)
        }, delayTicks)

    }

    fun startMeeting() {
        if (!isActive) {
            return
        }

        endMeeting()

        for (sessionPlayer in players.values) {
            sessionPlayer.whenOnline { player ->
                sessionPlayer.returnLocation = player.entity.location
                sessionPlayer.canReturn = false
            }
        }
        this.timeUntilNextMeeting = settings.timeBetweenMeetingsTicks
        this.activeMeeting = Meeting(this, settings.bellLocation)
        this.activeMeeting!!.startMeeting()
        this.hasFirstMeetingOccurred = true

        forAllPlayers { player ->
            doTraitEvent(TraitEvent.MeetingStartedEvent(this, player), Trait::onMeetingStarted)
        }
    }

    private fun checkPlayerNearCorpse() {
        for (corpse in corpses.values) {
            corpse.interaction.teleport(corpse.mannequin.location)

            val nearby = corpse.mannequin.location.getNearbyPlayers(1.5)
            for (nearbyPlayer in nearby) {
                val player = players[nearbyPlayer.uniqueId]?.onlineSessionPlayer ?: continue
                if (!player.isAlive) {
                    continue
                }

                if (player.entity.isSneaking && nearbyPlayer.location.distanceSquared(corpse.mannequin.location) >= 0.5*0.5) {
                    val movement = player.entity.location.subtract(corpse.mannequin.location).toVector().setY(0).normalize().multiply(0.03)

                    val yaw = Math.toDegrees(atan2(movement.x, movement.y)).toFloat()
//
//                    corpse.mannequin.setHeadYaw(corpse.mannequin.bodyYaw-yaw)
                    corpse.mannequin.setRotation(yaw - 90, 0f)

                    corpse.mannequin.velocity = corpse.mannequin.velocity.add(movement)

                }

                if (!player.data.hasFlag(Forensic.FORENSIC_FLAG_KEY)) {
                    val appearance = player.getAppearance()
                    val defaultAppearance = player.getDefaultAppearance()
                    val contaminator = corpse.contaminatorAppearances[appearance.uuid]

                    // some balogna
                    // if no contaminator, then apply
                    // if yes contaminator, but contaminator is not player's default appearance when player is
                    if (contaminator == null || (appearance == defaultAppearance && contaminator != defaultAppearance)) {
                        corpse.contaminatorAppearances[appearance.uuid] = appearance
                        player.entity.sendMessage(
                            "You have contaminated the corpse.".colored(Colors.VERY_RED.textColor)
                        )
                    }
                }
            }
        }
    }


//    fun isPlayerAlive(player: SessionPlayer): Boolean {
//        return isPlayerAlive(player.uniqueId)
//    }
//
//    fun isPlayerAlive(player: Player): Boolean {
//        return isPlayerAlive(player.uniqueId)
//    }
//
//    fun isPlayerAlive(player: UUID): Boolean {
//        return alivePlayers.containsKey(player)
//    }
//
//    // this is not necessarily the same as !isPlayerAlive(...)
//    //   since it specifically targets players who have died, instead
//    //   of just players who might not have joined in time
//    fun isPlayerDead(player: SessionPlayer): Boolean {
//        return isPlayerDead(player.uniqueId)
//    }
//
//    fun isPlayerDead(player: Player): Boolean {
//        return isPlayerDead(player.uniqueId)
//    }
//
//    fun isPlayerDead(player: UUID): Boolean {
//        return deadPlayers.containsKey(player)
//    }

    fun removeCorpse(uuid: UUID) {
        val corpse = corpses[uuid] ?: return
        corpses.remove(uuid)
        corpse.tracker.delete()
        corpse.mannequin.remove()
        corpse.interaction.remove()
    }

    fun addCorpse(corpse: SessionCorpse) {
        corpses[corpse.uniqueId] = corpse
    }

    private fun spawnCorpse(
        location: Location,
        player: SessionPlayer,
        causeOfDeath: String,
        killerPlayer: SessionPlayer?,
        killerEntity: UUID?,
        contaminatorAppearances: Map<UUID, Appearance>
    ): UUID {
        val appearance = player.getAppearance()

        val mannequin = location.world.spawnEntity(location, EntityType.MANNEQUIN) as Mannequin
        mannequin.isInvulnerable = true
        mannequin.profile = appearance.skin.toResolvableProfile()
        mannequin.setPose(Pose.SLEEPING, true)
        mannequin.getAttribute(Attribute.STEP_HEIGHT)?.baseValue = 1.2523

        val interaction = location.world.spawnEntity(location, EntityType.INTERACTION) as Interaction
        interaction.interactionPassthrough = mannequin.uniqueId
        interaction.interactionWidth = 1.8f
        interaction.interactionHeight = 0.5f
        interaction.isResponsive

        for (contaminatorAppearance in contaminatorAppearances.values) {
            val contaminator = players[contaminatorAppearance.uuid] ?: continue
            if (contaminator.role.settings.alignment.isEvil) {
                contaminator.entity?.sendMessage(Component.text("Hide the body by crouching.").color(Colors.VERY_RED.textColor))
            } else {
                contaminator.entity?.sendMessage(Component.text("You have contaminated the corpse.").color(Colors.VERY_RED.textColor))
            }
        }

        val contaminators = contaminatorAppearances.toMutableMap()
        contaminators[appearance.uuid] = appearance

        plugin.chunkLoader.addEntity(mannequin)

        val tracker = waypointManager.newTracker(PersistentProvider.EntityLocation(mannequin.uniqueId)).apply {
            interval = settings.waypointUpdateIntervalTicks
        }

        corpses[mannequin.uniqueId] = SessionCorpse(
            player,
            appearance,
            mannequin,
            interaction,
            causeOfDeath,
            Clock.System.now(),
            killerEntity,
            killerPlayer,
            contaminators,
            tracker
        )

        forAllPlayers { player ->
            tracker.watch(player.uniqueId)
        }

        return mannequin.uniqueId
    }

//    fun handlePlayerDeath(
//        player: SessionPlayer,
//        killerPlayer: SessionPlayer?,
//        killerEntity: UUID?,
//        causeOfDeath: String,
//        contaminators: Map<UUID, Appearance>
//    ) {
//        player.isAlive = false
//        player.giveTrait(Ghost, Trait.TraitCause.Death)
//
////        val deadPlayer = alivePlayers.remove(playerUuid)
////        if (alivePlayers.isEmpty()) {
////            manager.endSession()
////            return
////        }
////
////        if (!onFinalStage() && alivePlayers.values.all { !it.role.settings.alignment.isEvil } && settings.endIfNoEvil) {
////            manager.endSession()
////            return
////        }
////
////        if (deadPlayer == null) {
////            return
////        }
////
////        drops.removeAll { it.persistentDataContainer.has(ItemStacks.ROLE_EQUIPMENT_KEY) }
////
//        player.ifOnline { player ->
//            spawnCorpse(
//                killerEntity = killerEntity,
//                contaminators = contaminators,
//                location = player.entity.location,
//                player = player,
//                causeOfDeath = causeOfDeath,
//                killerPlayer = killerPlayer
//            )
//        }
//
////        for ((_, player) in alivePlayers) {
////            player.role.onPlayerDied(this, player, deadPlayer)
////        }
//    }



    data class DeathPackage(
        val wasAlive: Boolean,
        val oldTrackerColor: Color,
        val spawnedCorpseUuid: UUID?,
    )

    fun initDeadPlayer(player: SessionPlayer, killer: SessionPlayer?, contaminators: Map<UUID, Appearance>, spawnCorpse: Boolean): DeathPackage {
        val corpse = if (spawnCorpse) {
            val deathReason = deathCauseFriendlyString(player.entity?.lastDamageCause?.cause)
            spawnCorpse(player.entity?.location ?: settings.bellLocation, player, deathReason, player, killer?.uniqueId, contaminators)
        } else {
            null
        }

        val deathPackage = DeathPackage(
            wasAlive = player.isAlive,
            oldTrackerColor = player.tracker.color,
            spawnedCorpseUuid = corpse
        )
        player.isAlive = false
        println("init dead")
        player.whenOnline { player ->
            println("init gamemode")
            player.entity.gameMode = GameMode.SPECTATOR
        }
        player.tracker.color = Color.GRAY
        player.giveTrait(Ghost.SETTINGS.provider, TraitCause.Death)

        return deathPackage
    }

    fun reverseInitDeadPlayer(player: SessionPlayer, deathPackage: DeathPackage) {
        deathPackage.spawnedCorpseUuid?.let { removeCorpse(it) }
        player.isAlive = deathPackage.wasAlive
        player.whenOnline {
            player.entity?.gameMode = GameMode.SURVIVAL
        }
        player.tracker.color = deathPackage.oldTrackerColor
        player.removeTraitCause(Ghost.SETTINGS.key, TraitCause.Death)
    }

//    private fun qualifiesForLastChance(event: PlayerDeathEvent): Boolean {
//        val damage = event.player.lastDamageCause ?: return false
//
//        if (damage.damageSource.directEntity is Player) {
//            return false
//        }
//
//        return !event.player.combatTracker.isInCombat
//    }



    fun revive(player: SessionPlayer, reviveLocation: Location? = null): Boolean {
        if (player.isAlive) {
            return false
        }

        player.isAlive = true
        player.removeTrait(Ghost.SETTINGS.key)
        player.whenOnline { player -> initPlayer(player, reviveLocation) }

        return true
    }

    fun addDeserializedPlayer(sessionPlayer: SessionPlayer): Boolean {
        if (players[sessionPlayer.uniqueId] != null) {
            return false
        }

        players[sessionPlayer.uniqueId] = sessionPlayer
        return true
    }

    fun addNewPlayer(player: Player, role: Role.Settings = Survivor.SETTINGS): Boolean {
        if (players[player.uniqueId] != null) {
            return false
        }

        val sessionPlayer = SessionPlayer(
            uniqueId = player.uniqueId,
            name = player.name,
            roleProvider = role.provider,
            session = this,
            tracker = waypointManager.newTracker(PersistentProvider.EntityLocation(player.uniqueId)).apply {
                interval = settings.waypointUpdateIntervalTicks
            }
        )

//        traitsForTheTaking.lastOrNull()?.let { trait -> sessionPlayer.giveTrait(trait, TraitCause.Primary) }

        players[sessionPlayer.uniqueId] = sessionPlayer
        initPlayer(sessionPlayer.onlineSessionPlayer!!)
        InfoPresenter.playSuspense(sessionPlayer.entity!!)

        server.scheduler.runTaskLater(plugin, { ->
            presentRole(sessionPlayer)
        }, 60L)

        return true
    }

    /*
    fun revive(entity: Player): String {
        val player = players[entity.uniqueId]

        if (player == null) {
            val sessionPlayer = SessionPlayer(
                uniqueId = entity.uniqueId,
                name = entity.name,
                role = Survivor.SETTINGS.provider(),
                server = server,
                session = this,
                tracker = plugin.waypointsManager.newTracker(LocationProvider.Entity(entity.uniqueId)).apply {
                    interval = settings.waypointUpdateIntervalTicks
                }
            )

            traitsForTheTaking.lastOrNull()?.let { trait -> sessionPlayer.giveTrait(trait) }

            players[sessionPlayer.uniqueId] = sessionPlayer
            initPlayer(sessionPlayer.onlineSessionPlayer!!)

            return "Player brought back"
        } else {
            if (player.isAlive) {
                return "Player already alive"
            }

            player.isAlive = true
            player.removeTrait(Ghost.SETTINGS.key)
            player.whenOnline { player ->
                initPlayer(player)
            }

            return "Player brought back"
        }
    }
     */


//    fun onVote(voter: Player, vote: Vote): Component {
//
//        activeMeeting?.onVote(voter, vote)
//    }
//
//    fun getRole(player: Player): Role? {
//        val sessionPlayer = players[player.uniqueId] ?: return null
//        return sessionPlayer.role
//    }

//    var endGameText: List<TextComponent>? = null
//        private set
//
//    var endGameTitle: TextComponent? = null
//        private set

//    fun calculateEndGameText(reason: EndGameReason) {
//        val text = mutableListOf<TextComponent>()
//
//        text.add(reason.winMessage)
//        endGameTitle = reason.winMessage
//
//        val crown = Component
//            .text("\uD83D\uDC51")
//            .color(Colors.ORANGE.textColor)
//
//        val skull = Component
//            .text("☠")
//            .color(Colors.DARK_GRAY.textColor)
//
//
//
////        val winners = mutableListOf<TextComponent>()
////        val aliveButLost = mutableListOf<TextComponent>()
////        val dead = mutableListOf<TextComponent>()
////
////        for (player in allPlayers.values) {
////
////        }
////
//////        for (player in alivePlayers.values) {
////////            if (player.role.isWinner(this, player, reason)) {
////////                winners.add(
////////                    Component.empty()
////////                        .append(crown)
////////                        .append(Component.text(" ${player.name}"))
////////                        .append(Component
////////                            .text(" ... ")
////////                            .color(Colors.LIGHT_GRAY.textColor)
////////                        )
////////                        .append(player.role.settings.stylized)
////////                )
////////            } else {
////////                aliveButLost.add(
////////                    Component.empty()
////////                        .append(Component
////////                            .text(" ${player.name}")
////////                            .color(Colors.LIGHT_GRAY.textColor)
////////                        )
////////                        .append(Component
////////                            .text(" ... ")
////////                            .color(Colors.LIGHT_GRAY.textColor)
////////                        )
////////                        .append(player.role.settings.stylized)
////////                )
////////            }
//////        }
////
////        for (player in allPlayers.values) {
////            if (!isPlayerAlive(player)) {
////                dead.add(
////                    Component.empty()
////                        .append(skull)
////                        .append(
////                            Component
////                                .text(" ${player.name}")
////                                .color(Colors.DARK_GRAY.textColor)
////                                .decorate(TextDecoration.ITALIC)
////                        )
////                        .append(Component
////                            .text(" ... ")
////                            .color(Colors.LIGHT_GRAY.textColor)
////                        )
////                        .append(
////                            player.role.settings.stylized
////                                .decorate(TextDecoration.ITALIC)
////                        )
////                )
////            }
////        }
////
////        if (winners.isNotEmpty()) {
////            text.add(Component.empty())
////
////            text.add(Component
////                .text("Winners:")
////                .color(Colors.ORANGE.textColor)
////                .decorate(TextDecoration.BOLD)
////            )
////
////            for (component in winners) {
////                text.add(component)
////            }
////        }
////
////        if (aliveButLost.isNotEmpty()) {
////            text.add(Component.empty())
////
////            text.add(Component
////                .text("Close but no cigar:")
////                .color(Colors.LIGHT_GRAY.textColor)
////            )
////
////            for (component in aliveButLost) {
////                text.add(component)
////            }
////        }
////
////        if (dead.isNotEmpty()) {
////            text.add(Component.empty())
////
////            text.add(Component
////                .text("Dead:")
////                .color(Colors.DARK_GRAY.textColor)
////            )
////
////            for (component in dead) {
////                text.add(component)
////            }
////        }
////
////        endGameText = text
//    }

//    fun updateBell() {
////        val bellBlockData = server.createBlockData(Material.BELL)
////        val barrierBlockData = server.createBlockData(Material.BARRIER)
////        for (player in server.onlinePlayers) {
////            if (Floodgate.isFloodgatePlayer(player.uniqueId)) {
////                player.sendBlockChange(settings.bellLocation, bellBlockData)
////            } else {
////                player.sendBlockChange(settings.bellLocation, barrierBlockData)
////            }
////        }
////
////        val activeMeeting = activeMeeting
////        if (activeMeeting != null) {
////            return
////        }
////
////        if (onFinalStage()) {
////            bellLabel.text("Meetings are no longer possible".colored(Colors.VERY_RED))
////            bellLabel.backgroundColor = Colors.ALMOST_BLACK.color(100)
////            bellLabel.transformation = Transformation()
////
////            return
////        }
////
////        if (meetingCooldown > 0) {
////            meetingCooldown--
////
////            val seconds = ((meetingCooldown - 1) / 20) + 1
////
////            bellLabel.text("Meeting on cooldown for ${seconds.seconds} more seconds".colored(Colors.WHITE))
////            bellLabel.backgroundColor = Colors.ALMOST_BLACK.color(100)
////            bellLabel.transformation = Transformation()
////
////            return
////        }
////
////        bellLabel.text(
////            Component
////                .text("Call meeting")
////                .color(Colors.MEETING_GREEN.textColor)
////        )
////        bellLabel.backgroundColor = Colors.MIDNIGHT_GREEN.color(100)
////        bellLabel.transformation = Transformation(scale = Vector3f(2f, 2f, 2f))
//    }

    fun hasAchieved(achievement: Achievement) = achievements.contains(achievement)

    fun achieve(achievement: Achievement) {
        if (achievements.contains(achievement))
            return

        achievements.add(achievement)

        server.scheduler.runTaskLater(plugin, { ->
            server.sendMessage(Component.text {
                it.append("\n".component)
                it.append("Global achievement reached! ".component)
                it.append(Component.text { innerIt ->
                    innerIt.append("[".component)
                    innerIt.append(achievement.name)
                    innerIt.append("]".component)
                    achievement.description?.let { description ->
                        innerIt.hoverEvent(HoverEvent.showText(description))
                    }
                    innerIt.color(Colors.VERY_GREEN.textColor)
                })
                it.append("\n".component)
                if (achievement.secondsBeforeExposure.last == achievement.secondsBeforeExposure.first) {
                    it.append("Achievement reached ${achievement.secondsBeforeExposure.first.seconds} ago".colored(Colors.MID_GRAY))
                } else if (achievement.secondsBeforeExposure.first <= 0) {
                    it.append("Achievement reached less than ${achievement.secondsBeforeExposure.last.seconds} ago".colored(Colors.MID_GRAY))
                } else {
                    it.append("Achievement reached at least ${achievement.secondsBeforeExposure.first.seconds} ago".colored(Colors.MID_GRAY))
                }
                it.append("\n".component)
            })
        }, Random.nextInt(achievement.secondsBeforeExposure).toLong())
    }

    //
    // EVENT
    //

    @EventHandler
    fun onServerTicked(event: ServerTickEndEvent) {
        val tickNumber = event.tickNumber

        checkPlayerNearCorpse()
        waypointManager.tick(event)
        actionBarManager.tick(event)

        forAllPlayers { player ->
            doTraitEvent(TraitEvent.TickEvent(
                this,
                player,
                tickNumber
            ), Trait::onTick)
        }

        // handle meetings
        val timeUntilNextMeeting = this.timeUntilNextMeeting
        if (timeUntilNextMeeting != null) {
            if (activeMeeting == null) {
                this.timeUntilNextMeeting = timeUntilNextMeeting - 1
            }

            if (timeUntilNextMeeting <= 0) {
                this.timeUntilNextMeeting = settings.timeBetweenMeetingsTicks
                startMeeting()
            }
        }

        activeMeeting?.onServerTicked()
    }

    @EventHandler
    fun onPlayerChat(event: AsyncChatEvent) {
        event.isCancelled = true

        val bubble = settings.chatRange - settings.chatFalloff
        val falloff = settings.chatFalloff

        val message = PlainTextComponentSerializer.plainText().serialize(event.message())
        val entity = event.player
        val player = players[entity.uniqueId]?.onlineSessionPlayer ?: return

        if (player.data.hasFlag(Muted.MUTED_KEY)) {
            player.entity.sendMessage("You may not talk because you are muted.")
            return
        }

        val name = player.getVisibleName()

        if (entity.gameMode == GameMode.SPECTATOR) {
            server.consoleSender.sendMessage(Component.text("☠ <${name}> $message").color(Colors.LIGHT_GRAY.textColor))
            for (listener in players.values) {
                val listenerEntity = listener.entity ?: continue

                if (listenerEntity.gameMode == GameMode.SPECTATOR) {
                    listenerEntity.sendMessage(Component.text("☠ <${name}> $message").color(Colors.LIGHT_GRAY.textColor))
                }
            }
        } else {
            server.consoleSender.sendMessage(Component.text("<${name}> $message"))
            for (listener in players.values) {
                val listenerEntity = listener.entity ?: continue

                if (listenerEntity.world.key != entity.world.key) {
                    continue
                }

                var volume = 1.0

                if (player.uniqueId != listener.uniqueId) {
                    val distance = entity.eyeLocation.distance(listenerEntity.eyeLocation)

                    val start = entity.eyeLocation.toVector()
                    val end = listenerEntity.eyeLocation.toVector()
                    val direction = end.subtract(start)

                    val ray = BlockIterator(entity.world, start, direction, 0.0, ceil(distance).toInt())

                    var dampening = 0.0
                    for (block in ray) {
                        if (block.isSolid) {
                            dampening += settings.blockDampening
                        }
                    }

                    volume = (1-(distance-bubble+dampening)/(falloff+dampening/2)).coerceIn(0.0..1.0)
                }

                if (listenerEntity.gameMode == GameMode.SPECTATOR) {
                    volume = max(0.2, volume)
                }

                if (volume == 0.0) {
                    continue
                }

                val message = if (volume > 0.5f || listenerEntity.gameMode == GameMode.SPECTATOR) {
                    message
                } else {
                    message.map {
                        if (volume < Random.nextDouble(0.0, 0.6)) {
                            "$%#*&@][(){}".random()
                        } else {
                            it
                        }
                    }.joinToString("")
                }

                listenerEntity.sendMessage(Component.text("<${name}> $message").color(TextColor.color(volume.toFloat(), volume.toFloat(), volume.toFloat())))
            }
        }
    }

    fun determineDefaultEndGameReason(): EndGameReason {
        val traitorWin = players.values.any { player ->
            player.isAlive
                && player.role.settings.alignment.isTraitor
                && player.canWin
        }

        if (traitorWin) {
            return EndGameReason.TraitorWin()
        }

        val survivorWin = players.values.any { player ->
            player.isAlive
                && player.role.settings.alignment.isSurvivor
                && player.canWin
        }

        if (survivorWin) {
            return EndGameReason.SurvivorWin()
        }

        val neutralWin = players.values.any { player ->
            player.role.settings.alignment.isNeutral
                player.canWin
                && player.traitsByPrecedence()
                    .filter { trait -> trait.settings.canWinWhileDead }
                    .any { trait -> trait.getWinCondition(player).isPassive }
        }

        if (neutralWin) {
            return EndGameReason.NeutralWin()
        }

        return EndGameReason.Draw()
    }

    private fun determineGameResult(endGameReason: EndGameReason): GameResult {
        val defaultWinners = endGameReason.determineDefaultWinners(this)

        val passiveWinners = players.values.filterTo(mutableSetOf()) {
            it.canWin
                && it.traitsByPrecedence().any { trait -> trait.getWinCondition(it).isPassive }
        }

        val winners = defaultWinners + passiveWinners
        val losers = players.values.filterTo(mutableSetOf()) { !winners.contains(it) }

        return GameResult(
            session = this,
            winners = winners,
            losers = losers,
            reason = endGameReason
        )
    }


    inline fun <reified T: Trait, E: TraitEvent> doTraitEvent(event: E, noinline callback: T.(E) -> Unit, evenIfDead: Boolean = false): E {
        return doTraitEvent(T::class.java, event, callback, evenIfDead)
    }

    fun <T: Trait, E: TraitEvent> doTraitEvent(traitClass: Class<T>, event: E, callback: T.(E) -> Unit, evenIfDead: Boolean = false): E {
        for (trait in event.player.traitsByPrecedence().toList()) {
            if (!event.player.isAlive && !trait.settings.activeWhileDead && !evenIfDead) {
                continue
            }

            if (traitClass.isInstance(trait)) {
                val castedTrait = traitClass.cast(trait)

                callback.invoke(castedTrait, event)

                if (event is TraitEvent.Handleable && event.isHandled) {
                    return event
                }
            }
        }
        return event
    }

    fun forAllPlayers(callback: (sessionPlayer: SessionPlayer) -> Unit) {
        for ((_, player) in players) {
            callback(player)
        }
    }

    fun deathCauseFriendlyString(cause: EntityDamageEvent.DamageCause?): String {
        return when (cause) {
            EntityDamageEvent.DamageCause.KILL -> "Otherwordly Forces"
            EntityDamageEvent.DamageCause.WORLD_BORDER -> "Left the Border"
            EntityDamageEvent.DamageCause.CONTACT -> "Painful Contact"
            EntityDamageEvent.DamageCause.ENTITY_ATTACK -> "Attacked"
            EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK -> "Attacked"
            EntityDamageEvent.DamageCause.PROJECTILE -> "Shot"
            EntityDamageEvent.DamageCause.SUFFOCATION -> "Asphyxiated"
            EntityDamageEvent.DamageCause.FALL -> "Splatted"
            EntityDamageEvent.DamageCause.FIRE -> "Burned"
            EntityDamageEvent.DamageCause.FIRE_TICK -> "Burned"
            EntityDamageEvent.DamageCause.MELTING -> "Burned"
            EntityDamageEvent.DamageCause.LAVA -> "Burned"
            EntityDamageEvent.DamageCause.DROWNING -> "Asphyxiated"
            EntityDamageEvent.DamageCause.BLOCK_EXPLOSION -> "Exploded"
            EntityDamageEvent.DamageCause.ENTITY_EXPLOSION -> "Exploded"
            EntityDamageEvent.DamageCause.VOID -> "Exploded"
            EntityDamageEvent.DamageCause.LIGHTNING -> "Smited"
            EntityDamageEvent.DamageCause.SUICIDE -> "Suicide"
            EntityDamageEvent.DamageCause.STARVATION -> "Starved"
            EntityDamageEvent.DamageCause.POISON -> "Intoxicated"
            EntityDamageEvent.DamageCause.MAGIC -> "Intoxicated"
            EntityDamageEvent.DamageCause.WITHER -> "Withered"
            EntityDamageEvent.DamageCause.FALLING_BLOCK -> "Crushed"
            EntityDamageEvent.DamageCause.THORNS -> "Attacked"
            EntityDamageEvent.DamageCause.FLY_INTO_WALL -> "Splatted"
            EntityDamageEvent.DamageCause.CRAMMING -> "Asphyxiated"
            EntityDamageEvent.DamageCause.DRYOUT -> "Burned"
            EntityDamageEvent.DamageCause.FREEZE -> "Froze"
            EntityDamageEvent.DamageCause.SONIC_BOOM -> "Exploded"
            else -> "Unknown"
        }
    }

    @EventHandler
    fun endPortalEntered(event: PlayerChangedWorldEvent) {
        if (event.player.world.key == NamespacedKey.minecraft("the_end")) {
            achieve(TheFinalStage)
            timeUntilNextMeeting = null
        }
    }

    @EventHandler
    fun onCraftEvent(event: PrepareItemCraftEvent) {
        val player = players[event.viewers.firstOrNull()?.uniqueId]?.onlineSessionPlayer ?: return

        val result = doTraitEvent(TraitEvent.CraftItem(this, player, event.recipe, event.inventory, event.inventory.result), Trait::onCraftItem)
        event.inventory.result = result.resultItem
    }

    @EventHandler
    fun onPlayerAdvancement(event: PlayerAdvancementDoneEvent) {
        event.message(null)
    }

    override fun onPacketSend(event: PacketSendEvent) {
        if (event.packetType == PacketType.Play.Server.ENTITY_EQUIPMENT) {
            var changeTracked = false
            val wrapper = WrapperPlayServerEntityEquipment(event)

            for ((i, equipment) in wrapper.equipment.withIndex()) {
                if (equipment == null) continue
                val item = SpigotConversionUtil.toBukkitItemStack(equipment.item)
                if (item.isConcealed) {
                    changeTracked = true
                    wrapper.equipment[i] = Equipment(equipment.slot, com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY)
                }
            }

            if (changeTracked) {
                event.markForReEncode(true)
            }
        }
    }

    override fun onPacketReceive(event: PacketReceiveEvent) {
        if (event.packetType == PacketType.Play.Client.PLAYER_DIGGING) {
            val wrapper = WrapperPlayClientPlayerDigging(event)
            if (wrapper.action == DiggingAction.RELEASE_USE_ITEM) {
                val player = event.getPlayer<Player>()
                val sessionPlayer = players[player.uniqueId]?.onlineSessionPlayer ?: return

                doTraitEvent(TraitEvent.StopUsing(this, sessionPlayer), Trait::onStopUsing)
            }
        }
    }

    @EventHandler
    fun onEntityDamage(event: EntityDamageEvent) {
        val attackingEntity = event.damageSource.causingEntity
        val attackingPlayer = players[attackingEntity?.uniqueId]?.onlineSessionPlayer

        val victimEntity = event.entity
        val victimPlayer = players[victimEntity.uniqueId]?.onlineSessionPlayer

        // disable meeting pvp and pvp before the FIRST meeting
        if (victimPlayer != null && attackingPlayer != null && (!hasFirstMeetingOccurred || activeMeeting != null)) {
            event.isCancelled = true
            return
        }

        event.damage


        // events
        if (victimPlayer != null) {
            val result = doTraitEvent(TraitEvent.DamageEvent.Direct(
                session = this,
                player = victimPlayer,
                attackingPlayer = attackingPlayer,
                victimPlayer = victimPlayer,
                attackingEntity = attackingEntity,
                victimEntity = victimEntity,
                isKilling = false,
                cause = event.cause,
                damageAmount = event.damage
            ), Trait::onTakeDamage)

            event.damage = result.damageAmount

            if (result.isCancelled) { event.isCancelled = true }
            if (result.isHandled) return
        }

        if (attackingPlayer != null) {
            val result = doTraitEvent(TraitEvent.DamageEvent.Direct(
                session = this,
                player = attackingPlayer,
                attackingPlayer = attackingPlayer,
                victimPlayer = victimPlayer,
                attackingEntity = attackingEntity,
                victimEntity = victimEntity,
                isKilling = false,
                cause = event.cause,
                damageAmount = event.damage
            ), Trait::onDealDamage)

            event.damage = result.damageAmount

            if (result.isCancelled) { event.isCancelled = true }
            if (result.isHandled) return
        }

        forAllPlayers { player ->
            doTraitEvent(TraitEvent.DamageEvent.Indirect(
                session = this,
                player = player,
                attackingPlayer = attackingPlayer,
                victimPlayer = victimPlayer,
                attackingEntity = attackingEntity,
                victimEntity = victimEntity,
                isKilling = false,
                cause = event.cause,
                damageAmount = event.damage
            ), Trait::onAnyDamageDealt)
        }
    }

    @EventHandler
    fun onEntityDeath(event: EntityDeathEvent) {
        val attackingEntity = event.damageSource.causingEntity
        val attackingPlayer = players[attackingEntity?.uniqueId]?.onlineSessionPlayer

        val victimEntity = event.entity
        val victimPlayer = players[victimEntity.uniqueId]?.onlineSessionPlayer

        if (victimEntity is EnderDragon) {
            endSession(EndGameReason.DragonDefeated())
            return
        }

        event.drops.removeAll { it.isEphemeral }

        var deathPackage by Delegates.notNull<DeathPackage>()

        if (victimPlayer != null) {
            val contaminators = if (attackingPlayer != null) {
                val appearance = attackingPlayer.getAppearance()
                mapOf(appearance.uuid to appearance)
            } else {
                emptyMap()
            }

            deathPackage = initDeadPlayer(victimPlayer, attackingPlayer, contaminators, true)
        }

        run {
            if (victimPlayer != null) {
                val result = doTraitEvent(TraitEvent.DamageEvent.Direct(
                    session = this,
                    player = victimPlayer,
                    attackingPlayer = attackingPlayer,
                    victimPlayer = victimPlayer,
                    attackingEntity = attackingEntity,
                    victimEntity = victimEntity,
                    isKilling = true,
                    cause = victimEntity.lastDamageCause?.cause ?: EntityDamageEvent.DamageCause.KILL,
                    damageAmount = victimEntity.lastDamage
                ), Trait::onTakeDamage, evenIfDead = deathPackage.wasAlive)

                if (result.isCancelled) { event.isCancelled = true }
                if (result.isHandled) return@run
            }

            if (attackingPlayer != null) {
                val result = doTraitEvent(TraitEvent.DamageEvent.Direct(
                    session = this,
                    player = attackingPlayer,
                    attackingPlayer = attackingPlayer,
                    victimPlayer = victimPlayer,
                    attackingEntity = attackingEntity,
                    victimEntity = victimEntity,
                    isKilling = true,
                    cause = victimEntity.lastDamageCause?.cause ?: EntityDamageEvent.DamageCause.KILL,
                    damageAmount = victimEntity.lastDamage
                ), Trait::onDealDamage)

                if (result.isCancelled) { event.isCancelled = true }
                if (result.isHandled) return@run
            }

            forAllPlayers { player ->
                doTraitEvent(TraitEvent.DamageEvent.Indirect(
                    session = this,
                    player = player,
                    attackingPlayer = attackingPlayer,
                    victimPlayer = victimPlayer,
                    attackingEntity = attackingEntity,
                    victimEntity = victimEntity,
                    isKilling = true,
                    cause = victimEntity.lastDamageCause?.cause ?: EntityDamageEvent.DamageCause.KILL,
                    damageAmount = victimEntity.lastDamage
                ), Trait::onAnyDamageDealt)
            }
        }

        if (event.isCancelled && victimPlayer != null) {
            reverseInitDeadPlayer(victimPlayer, deathPackage)
        }
    }

    @EventHandler
    fun onPlayerDeath(event: PlayerDeathEvent) {
        event.showDeathMessages = false
    }

    @EventHandler
    fun equipmentChanged(event: EntityEquipmentChangedEvent) {
        val sessionPlayer = players[event.entity.uniqueId] ?: return

        event.entity.equipment?.let { equipment ->
            var anyHidden = false
            for (slot in EquipmentSlot.entries) {
                if (equipment.getItem(slot).isConcealed) {
                    anyHidden = true
                    break
                }
            }

            if (anyHidden) {
                itemConcealedMessage.watch(sessionPlayer.uniqueId)
            } else {
                itemConcealedMessage.unwatch(sessionPlayer.uniqueId)
            }
        }
    }

//    @EventHandler
//    fun onEntityDamageByEntity(event: EntityDamageByEntityEvent) {
//        if (event.damage > 0.001) {
//            alivePlayers[event.entity.uniqueId]?.onlineSessionPlayer?.let { sessionPlayer ->
//                val attackerSessionPlayer = alivePlayers[event.damager.uniqueId]?.onlineSessionPlayer
//                if (attackerSessionPlayer != null) {
//                    if (attackerSessionPlayer.role.onAttacking(this, attackerSessionPlayer, sessionPlayer)) {
//                        event.isCancelled = true
//                        return
//                    }
//                    if (sessionPlayer.role.onAttacked(this, sessionPlayer, attackerSessionPlayer)) {
//                        event.isCancelled = true
//                        return
//                    }
//                }
//
//                if (sessionPlayer.returnLocation != null && sessionPlayer.canReturn) {
//                    sessionPlayer.canReturn = false
//                    sessionPlayer.player.sendMessage(Component
//                        .text("You may no longer use /back")
//                        .color(Colors.VERY_RED.textColor)
//                    )
//                }
//            }
//        }
//
//        if (event.damager !is Player && event.entity is Player) {
//            event.damage *= settings.entityDamageFactor
//        }
//    }

    @Subscribe
    fun onSkinLoad(event: SkinApplyEvent) {
        if (event.player().javaUniqueId in players) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onEntityTakeDamage(event: EntityDamageEvent) {
        if (event.entity is Player && activeMeeting != null) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val player = players[event.player.uniqueId]?.onlineSessionPlayer ?: return

        player.notifyOnline()
        player.updateAppearance()

        doTraitEvent(TraitEvent.JoinServerEvent(this, player), Trait::onJoinServer)
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        val player = players[event.player.uniqueId]?.onlineSessionPlayer ?: return

        waypointManager.onPlayerQuitEvent(event)
        activeMeeting?.checkIfAllVotesMade()

        doTraitEvent(TraitEvent.QuitServerEvent(this, player), Trait::onQuitServer)
    }

    @EventHandler
    fun onPlayerRespawn(event: PlayerPostRespawnEvent) {
        val sessionPlayer = players[event.player.uniqueId]?.onlineSessionPlayer ?: return

//        if (!sessionPlayer.isAlive) {
//            initDeadPlayer(sessionPlayer)
//        }
    }

    @EventHandler
    fun onEntityPickup(event: EntityPickupItemEvent) {
        if (event.item.noPickupBy == event.entity.uniqueId) {
            event.isCancelled = true
            return
        }

        val sessionPlayer = players[event.entity.uniqueId]?.onlineSessionPlayer ?: return

        val result = doTraitEvent(TraitEvent.ItemPickup(
            session = this,
            player = sessionPlayer,
            item = event.item
        ), Trait::onItemPickup)

        if (result.isCancelled) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onSignWritten(event: SignChangeEvent) {
        val player = players[event.player.uniqueId]?.onlineSessionPlayer ?: return

        if (player.data.hasFlag(Muted.MUTED_KEY)) {
            player.entity.sendMessage("You may not type in signs because you are muted.")
            event.isCancelled = true
            return
        }
    }

    @EventHandler
    fun onHopperPickup(event: InventoryPickupItemEvent) {
        if (event.item.noHopperPickup) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onPlayerDrop(event: PlayerDropItemEvent) {
        if (event.itemDrop.itemStack.isBound) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onPlayerInteractEntity(event: PlayerInteractEntityEvent) {
        val player = event.player

        val passthrough = event.rightClicked.interactionPassthrough
        if (passthrough != null) {
            val entity = player.server.getEntity(passthrough)

            if (entity != null) {
                val passthroughEvent = PlayerInteractEntityEvent(
                    player,
                    entity,
                    event.hand
                )
                player.server.pluginManager.callEvent(passthroughEvent)
                event.isCancelled = passthroughEvent.isCancelled

                return
            }
        }

        val sessionPlayer = players[player.uniqueId]?.onlineSessionPlayer ?: return
        val clickedSessionPlayer = players[event.rightClicked.uniqueId]?.onlineSessionPlayer

        if (event.rightClicked.uniqueId == activeMeeting?.interaction?.uniqueId) {
            activeMeeting?.onBellClicked(sessionPlayer)
            event.isCancelled = true
            return
        }

        // trait events

        val result = doTraitEvent(TraitEvent.InteractionEvent(
            session = this,
            player = sessionPlayer,
            itemStack = player.inventory.getItem(event.hand),
            block = null,
            clickedEntity = event.rightClicked,
            clickedPlayer = clickedSessionPlayer,
        ), Trait::onInteract)

        if (result.isCancelled) event.isCancelled = true
        if (result.isAnimated) event.player.swingHandClientside(event.hand)
    }

    @EventHandler
    fun onItemMerge(event: ItemMergeEvent) {
        if (event.entity.noMerge) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onItemFrameChange(event: PlayerItemFrameChangeEvent) {
        if (event.itemStack.isBound) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onClickEvent(event: InventoryClickEvent) {
        // handle bound item
        var bound = false

        var bundleInvolved = false
        if (event.currentItem?.hasData(DataComponentTypes.BUNDLE_CONTENTS) ?: false) {
            bundleInvolved = true
        }

        if (event.cursor.hasData(DataComponentTypes.BUNDLE_CONTENTS)) {
            bundleInvolved = true
        }

        if (!bundleInvolved) {
            if (event.isShiftClick && event.clickedInventory?.type != InventoryType.PLAYER) {
                return
            }

            if (!event.isShiftClick && event.clickedInventory?.type == InventoryType.PLAYER) {
                return
            }

            if (event.isShiftClick && event.clickedInventory?.type == InventoryType.PLAYER && event.view.topInventory.type == InventoryType.CRAFTING) {
                return
            }
        }

        if (event.cursor.isBound) {
            bound = true
        }

        if (event.currentItem?.isBound == true) {
            bound = true
        }

        val bottomInventory = event.view.bottomInventory as? PlayerInventory

        if (event.action == InventoryAction.HOTBAR_SWAP) {
            if (event.hotbarButton == -1) {
                if (bottomInventory?.itemInOffHand?.isBound == true) {
                    bound = true
                }
            } else {
                if (bottomInventory?.getItem(event.hotbarButton)?.isBound == true) {
                    bound = true
                }
            }
        }

        if (!bound) {
            return
        }

        event.isCancelled = true
    }

    @EventHandler
    fun onPlayerInteract(event: PlayerInteractEvent) {
        if (!event.action.isRightClick) {
            return
        }

        event.clickedBlock?.state?.let { state ->
            if (state is Shelf && event.item?.isBound == true) {
                event.isCancelled = true
            }
        }

        val sessionPlayer = players[event.player.uniqueId]?.onlineSessionPlayer ?: return

        val result = doTraitEvent(TraitEvent.InteractionEvent(
            session = this,
            player = sessionPlayer,
            itemStack = event.item,
            block = event.clickedBlock,
            clickedEntity = null,
            clickedPlayer = null
        ), Trait::onInteract)

        if (result.isCancelled) { event.isCancelled = true }
        if (result.isAnimated) event.player.swingHandClientside(event.hand ?: EquipmentSlot.HAND)
    }

    class DataType(val sessionManager: SessionManager) : PersistentDataType<PersistentDataContainer, Session> {
        companion object {
            val isActiveKey = PersistentDataKey.of(key("is_active"), PersistentDataType.BOOLEAN)
            val settingsKey = PersistentDataKey.of(key("settings"), SessionSettings.DataType)
            val dataKey = PersistentDataKey.of(key("data"), MutableDataContainer.DataType)
            val availableTraitsKey = PersistentDataKey.of(
                key("available_traits"),
                ListDataType(OptionalDataType(KeyDataType))
            )
            fun corpsesKey(session: Session) = PersistentDataKey.of(
                key("corpses"),
                ListDataType(SessionCorpse.DataType(session))
            )
            fun trackersKey(session: Session) = PersistentDataKey.of(
                key("trackers"),
                ListDataType(Tracker.DataType(session.waypointManager))
            )
            fun sectionsKey(session: Session) = PersistentDataKey.of(
                key("sections"),
                ListDataType(Section.DataType(session.actionBarManager))
            )
            fun playersKey(session: Session) = PersistentDataKey.of(
                key("players"),
                ListDataType(SessionPlayer.DataType(session))
            )
        }

        override fun getPrimitiveType() = PersistentDataContainer::class.java
        override fun getComplexType() = Session::class.java

        override fun toPrimitive(
            complex: Session,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            val pdc = context.newPersistentDataContainer()

            pdc[isActiveKey] = complex.isActive
            pdc[settingsKey] = complex.settings
            pdc[dataKey] = complex.data
            pdc[availableTraitsKey] = complex.availableTraits.mapTo(mutableListOf()) { Optional.ofNullable(it?.key) }
            pdc[corpsesKey(complex)] = complex.corpses.values.toMutableList()
            pdc[trackersKey(complex)] = complex.waypointManager.trackers.values.toMutableList()
            pdc[sectionsKey(complex)] = complex.actionBarManager.sections.values.toMutableList()
            pdc[playersKey(complex)] = complex.players.values.toMutableList()

            return pdc
        }

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): Session {
            val availableTraits = primitive[availableTraitsKey]!!

            val session = Session(
                server = sessionManager.plugin.server,
                plugin = sessionManager.plugin,
                manager = sessionManager,
                settings = primitive[settingsKey]!!,
                data = primitive[dataKey]!!,
                isActive = primitive[isActiveKey]!!,
                availableTraits = availableTraits.map {
                    it.getOrNull()?.let { key -> Registries.traitRegistry[key] ?.value }
                }
            )

            // players has to come first because sessionCorpses references
            val players = primitive[playersKey(session)]!!
            val sections = primitive[sectionsKey(session)]!!
            val trackers = primitive[trackersKey(session)]!!
            val sessionCorpses = primitive[corpsesKey(session)]!!

            for (player in players) {
                session.addDeserializedPlayer(player)
            }

            for (section in sections) {
                session.actionBarManager.addSection(section)
            }

            for (tracker in trackers) {
                session.waypointManager.addTracker(tracker)
            }

            for (corpse in sessionCorpses) {
                session.addCorpse(corpse)
            }

            return session
        }

    }
}