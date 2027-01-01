package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.api.Floodgate
import io.github.metrolung.traitorgame.dialog.DialogHelper
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import net.kyori.adventure.key.Key
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.title.Title
import net.kyori.adventure.title.TitlePart
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.Server
import org.bukkit.entity.Display
import org.bukkit.entity.Interaction
import org.bukkit.entity.ItemDisplay
import org.bukkit.entity.Player
import org.bukkit.entity.TextDisplay
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.util.Vector
import org.geysermc.cumulus.form.ModalForm
import org.geysermc.floodgate.api.player.FloodgatePlayer
import org.joml.Matrix4f
import java.time.Duration
import java.util.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin


class Meeting(
    val session: Session,
    meetingCenter: Location
//    val bellLabel: TextDisplay
) {
    private var timing = 0xBEEF
    var state: State? = null
        private set
    val server: Server = session.server
    val votes: MutableMap<UUID, Vote> = mutableMapOf()
    val meetingCenter = meetingCenter.toCenterLocation().setRotation(0f, 0f).add(0.0, -0.5, 0.0)

    var meetingResult = {}
        private set
    private var turnout: MutableMap<Vote, Int>? = null

//    var oldWorldBorderSize: Double? = null
//    var oldWorldBorderCenter: Location? = null

    var displayBellText: TextDisplay? = null
    var displayBellItem: ItemDisplay? = null
    var interaction: Interaction? = null

    private var bounce = 0.0
    private var sunken = 0.0

    fun openVotingMenu(player: Player) {
        val bedrockConnection = Floodgate.getPlayer(player.uniqueId)

        val voteSkipText = if (bedrockConnection == null) {
            "⏭ Vote to Skip".colored(Colors.ORANGE)
        } else {
            "Vote to Skip".component
        }

        val voteEndText = if (bedrockConnection == null) {
            "☽ Vote to End Game".colored(Colors.VERY_RED)
        } else {
            "Vote to End Game".component
        }

        val dialog = DialogHelper.new("Vote Menu".component) {
            body(closeAfter = true) {
                text("Who would you like to vote?".component)
            }
            buttons(2) {
                commandButton(voteSkipText, "${NAMESPACE}:vote skip")
                commandButton(voteEndText, "${NAMESPACE}:vote end")

                for (votePlayer in session.players.values) {
                    if (!votePlayer.isAlive) {
                        continue
                    }

                    if (!votePlayer.canBeVoted) {
                        continue
                    }

                    commandButton("Vote ${votePlayer.name}".component, "${NAMESPACE}:vote player ${votePlayer.name}")
                }
            }
        }

        dialog.show(player, "vote")

//        options.add(
//            ActionButton
//                .builder(voteSkipText)
//                .action(DialogAction.customClick(
//                    { _, _ -> castVote(player, Vote.Skip) },
//                    ClickCallback.Options.builder().build()
//                ))
//                .width(150)
//                .build()
//        )
//
//        options.add(
//            ActionButton
//                .builder(voteEndText)
//                .action(DialogAction.customClick(
//                    { _, _ -> castVote(player, Vote.EndGame) },
//                    ClickCallback.Options.builder().build()
//                ))
//                .width(150)
//                .build()
//        )
//
//        for (votePlayer in session.players.values) {
//            if (!votePlayer.isAlive) {
//                continue
//            }
//
//            options.add(
//                ActionButton
//                    .builder("Vote ${votePlayer.name}".component)
//                    .action(DialogAction.customClick(
//                        { _, _ -> castVote(player, Vote.PlayerVote(votePlayer)) },
//                        ClickCallback.Options.builder().build()
//                    ))
//                    .width(150)
//                    .build()
//            )
//        }
//
//        val dialog = Dialog.create { builder ->
//            builder.empty()
//                .base(DialogBase
//                    .builder("Voting Menu".component)
//                    .body(
//                        listOf(
//                            DialogBody.plainMessage("Who would you like to vote for?".component),
//                        )
//                    )
//                    .canCloseWithEscape(true)
//                    .build()
//                )
//                .type(
//                    DialogType
//                        .multiAction(options)
//                        .columns(2)
//                        .build()
//                )
//        }
//
//        player.showDialog(dialog)
    }

//    private fun bedrockVotingMenu(player: Player, connection: FloodgatePlayer) {
//        val form = SimpleForm
//            .builder()
//            .title("Voting Menu")
//            .content("Actions")
//            .button("Vote to Skip")
//            .button("Vote to End Game")
//            .content("Players")
//
//        val commands = mutableListOf(
//            "${TraitorGamePlugin.NAMESPACE}:vote skip",
//            "${TraitorGamePlugin.NAMESPACE}:vote end",
//        )
//
//        for ((_, alivePlayer) in session.players) {
//            val voteText = "Vote ${alivePlayer.name}"
//
//            if (Floodgate.isFloodgatePlayer(alivePlayer.uniqueId)) {
//                val linked: LinkedPlayer? = Floodgate.getPlayer(alivePlayer.uniqueId)!!.linkedPlayer
//
//                if (linked == null) {
//                    form.button(voteText, FormImage.Type.URL,
//                        "https://minecraft.wiki/images/thumb/Bedrock_JE2_BE2.png/150px-Bedrock_JE2_BE2.png?5ea94"
//                    )
//                } else {
//                    form.button(voteText, FormImage.Type.URL, "https://cravatar.eu/head/${linked.javaUniqueId}")
//                }
//            } else {
//                form.button(voteText, FormImage.Type.URL, "https://cravatar.eu/head/${alivePlayer.uniqueId}")
//            }
//            commands.add("${TraitorGamePlugin.NAMESPACE}:vote player ${alivePlayer.name}")
//        }
//
//        form.validResultHandler { response ->
//            val command = commands.getOrNull(response.clickedButtonId())
//            if (command != null)
//                player.performCommand(command)
//        }
//
//        form.closedOrInvalidResultHandler { ->
//            player.sendMessage(Component.text("Click the bell to vote!").color(Colors.VERY_YELLOW.textColor))
//        }
//
//        connection.sendForm(form)
//    }

    fun javaBackMenu(player: Player) {
        player.sendMessage(
            Component.text {
                it.append("Return back to your previous location? ".colored(Colors.PURPLE))
                it.append("[click]".colored(Colors.DARK_GRAY))
            }.clickEvent(ClickEvent.runCommand("${NAMESPACE}:back"))
        )
    }

    fun bedrockBackMenu(player: Player, connection: FloodgatePlayer) {
        player.sendMessage(
            Component.text {
                it.append("Return back to your previous location with ".colored(Colors.PURPLE))
                it.append("/back".colored(Colors.LAVENDER))
            }.clickEvent(ClickEvent.runCommand("${NAMESPACE}:back"))
        )

        val form = ModalForm
            .builder()
            .title("Back Menu")
            .content("Return back to your previous location?")
            .button1("Yes")
            .button2("No")

        form.validResultHandler { response ->
            if (response.clickedFirst()) {
                player.performCommand("${NAMESPACE}:back")
            }
        }

        connection.sendForm(form)
    }

    fun openBackMenu(player: OnlineSessionPlayer) {
        val bedrockConnection = Floodgate.getPlayer(player.uniqueId)

        val returnLocation = player.returnLocation

        if (returnLocation != null && session.locationNearBell(returnLocation)) {
            return
        }

        if (bedrockConnection != null) {
            bedrockBackMenu(player.entity, bedrockConnection)
        } else {
            javaBackMenu(player.entity)
        }
    }

    fun onBellClicked(player: OnlineSessionPlayer) {
        if (!player.isAlive) {
            return
        }

        if (state == State.Voting && player.canVote) {
            openVotingMenu(player.entity)
            return
        }

        if (bounce < 0.2) {
            bounce = 0.2
        }
        player.entity.playSound(Sound.sound {
            it.type(Key.key("minecraft:block.bell.use"))
            it.pitch(1.1f)
            it.source(Sound.Source.BLOCK)
        })
    }

    fun startMeeting(endGameMeeting: Boolean = false) {
        server.sendTitlePart(
            TitlePart.TIMES,
            Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ofMillis(500))
        )
        server.sendTitlePart(TitlePart.TITLE, Component.text("MEETING!").color(Colors.VERY_RED.textColor))

//        val worldBorder = session.settings.bellLocation.world.worldBorder

//        oldWorldBorderSize = worldBorder.size
//        oldWorldBorderCenter = worldBorder.center

//        worldBorder.size = 21.0
//        worldBorder.center = session.settings.bellLocation.toCenterLocation()

        session.gatherAroundBell()
        server.playSound(Sound.sound {
            it.source(Sound.Source.BLOCK)
            it.type(Key.key("minecraft:block.bell.use"))
        })

        displayBellText = meetingCenter.world.createEntity(meetingCenter, TextDisplay::class.java)
        displayBellText?.spawnAt(meetingCenter)
        displayBellText?.text("What".component)
        displayBellText?.billboard = Display.Billboard.CENTER
        displayBellText?.isPersistent = false

        displayBellItem = meetingCenter.world.createEntity(meetingCenter, ItemDisplay::class.java)
        displayBellItem?.spawnAt(meetingCenter)
        displayBellItem?.setItemStack(ItemStacks.bell)
        displayBellItem?.isPersistent = false

        interaction = meetingCenter.world.createEntity(meetingCenter, Interaction::class.java)
        interaction?.spawnAt(meetingCenter)
        interaction?.interactionHeight = 3.0f
        interaction?.interactionWidth = 1.0f
        interaction?.isResponsive = true
        interaction?.isPersistent = false

        sunken = 1.0

        startDiscussion()
    }

    fun startDiscussion() {
        this.state = State.Discussion
        this.timing = session.settings.discussionTimeTicks

        session.actionBarManager.sendMessage(session.server.onlinePlayers, "Discussion started".component)
    }

    fun startVoting() {
        bounce = 1.0
        this.state = State.Voting
        this.timing = session.settings.votingTimeTicks

        session.actionBarManager.sendMessage(session.server.onlinePlayers, "Voting started".component)

        session.forAllPlayers { player ->
            player.ifOnline { player ->
                if (!player.isAlive) {
                    return@ifOnline
                }

                if (!player.canVote) {
                    return@ifOnline
                }

                openVotingMenu(player.entity)
            }
        }
    }

    fun startSuspense() {
        bounce = 1.0

        this.state = State.Suspense
        this.timing = 50

        server.sendMessage("The results are in...".colored(Colors.VERY_YELLOW))

        val turnout: MutableMap<Vote, Int> = mutableMapOf()

        for (vote in votes.values) {
            turnout[vote] = turnout.getOrDefault(vote, 0) + 1
        }

        this.turnout = turnout

        var highestVote: Vote? = null
        var highestVoteCount = 0
        var tied = true

        for ((vote, count) in turnout) {
            if (highestVote == null) {
                highestVote = vote
                highestVoteCount = count
                tied = false
            } else if (count > highestVoteCount) {
                tied = false
                highestVote = vote
                highestVoteCount = count
            } else if (count == highestVoteCount) {
                tied = true
            }
        }

        if (tied) {
            meetingResult = { server.sendMessage(Component.text("Vote tied (skip)")) }
            return
        }

        when (highestVote) {
            is Vote.PlayerVote -> {
                meetingResult = a@{
                    val sessionPlayer = highestVote.player

                    val player = sessionPlayer.entity
                    if (player == null) {
                        server.sendMessage(Component.text("${sessionPlayer.name} has been voted. "))
                        session.initDeadPlayer(sessionPlayer, null, null, emptyMap(), false)
                    } else {
                        server.sendMessage(
                            Component.text("${sessionPlayer.name} has been voted. ")
                                .append(
                                    Component
                                        .text("FINISH THEM!!!")
                                        .color(Colors.VERY_RED.textColor)
                                        .decorate(TextDecoration.BOLD)
                                )
                        )

                        server.playSound(Sound.sound {
                            it.source(Sound.Source.AMBIENT)
                            it.pitch(1f)
                            it.type(NamespacedKey.minecraft("ambient.crimson_forest.mood"))
                        })

                        player.clearActivePotionEffects()
                        player.addPotionEffect(
                            PotionEffect(
                                PotionEffectType.SLOWNESS,
                                session.settings.timeBetweenMeetingsTicks,
                                2,
                                false,
                                false,
                                true
                            )
                        )
                        player.addPotionEffect(
                            PotionEffect(
                                PotionEffectType.WEAKNESS,
                                session.settings.timeBetweenMeetingsTicks,
                                2,
                                false,
                                false,
                                true
                            )
                        )
                        player.addPotionEffect(
                            PotionEffect(
                                PotionEffectType.GLOWING,
                                session.settings.timeBetweenMeetingsTicks,
                                2,
                                false,
                                false,
                                true
                            )
                        )
                        player.playHurtAnimation(0f)
                        player.absorptionAmount = 0.0
                        player.health = 5.0
                        player.foodLevel = min(player.foodLevel, 10)
                        sessionPlayer.returnLocation = null
                    }
                }
            }

            is Vote.EndGame -> {
                meetingResult = {
                    server.sendMessage(Component.text("Session voted to end"))
                    session.manager.endSession()
                }
            }

            is Vote.Skip -> {
                meetingResult = {
                    server.sendMessage(Component.text("Meeting skipped"))
                }
            }

            else -> error("unreachable")
        }
    }

    fun deinit() {
//        val worldBorder = session.settings.bellLocation.world.worldBorder

//        if (oldWorldBorderSize == null || oldWorldBorderCenter == null) {
//            session.plugin.logger.warning("Old world border data missing, startMeeting likely not started")
//        }

        println("Deinit meeting")

        displayBellItem?.remove()
        displayBellText?.remove()
        interaction?.remove()

//        oldWorldBorderSize?.let { worldBorder.size = it }
//        oldWorldBorderCenter?.let { worldBorder.center = it }
    }

    fun checkIfAllVotesMade() {
        if (state != State.Voting) {
            return
        }

        if (votes.size == session.players.values.count { it.canVote && it.isOnline }) {
            this.startSuspense()
        }
    }

    fun castVote(voter: Player, vote: Vote): Component {
        val sessionPlayer = session.players[voter.uniqueId] ?: return Component.text("Voter doesn't exist")

        if (!sessionPlayer.isAlive) {
            return "Voter is not alive".component
        }

        if (!sessionPlayer.canVote) {
            return "You may not vote".component
        }

        if (vote is Vote.PlayerVote) {
            if (!vote.player.isAlive) {
                return "Cannot vote this player".component
            }

            if (!vote.player.canBeVoted) {
                return "Cannot vote this player".component
            }
        }

        if (state != State.Voting) {
            return "You may not vote yet".component
        }

        if (votes.containsKey(voter.uniqueId)) {
            return "You've already voted".component
        }

        votes[voter.uniqueId] = vote

        server.sendMessage(
            Component
                .text("${voter.name} has voted ")
                .append(
                    Component
                        .text("[${votes.size}/${session.players.values.count { it.canVote && it.isOnline }}]")
                        .color(Colors.LIGHT_GRAY.textColor)
                )
        )

        checkIfAllVotesMade()

        return when (vote) {
            is Vote.PlayerVote -> {
                Component.text("You have voted ${vote.player.name}")
            }
            Vote.Skip ->
                Component.text("You have voted to skip")
            Vote.EndGame ->
                Component.text("You have voted to end the game")
        }
    }

    fun onServerTicked() {
        timing--

        for (player in session.players.values) {
            val entity = player.entity ?: continue

            if (entity.world != meetingCenter.world) {
                entity.teleport(meetingCenter)
            }

            val horizontalDisplacement = Vector(
                entity.location.x - meetingCenter.x,
                0.0,
                entity.location.z - meetingCenter.z
            )

            if (horizontalDisplacement.lengthSquared() < 10*10) {
                continue
            }

            if (horizontalDisplacement.lengthSquared() > 15*15) {
                entity.teleport(meetingCenter)
            } else {
                entity.velocity = horizontalDisplacement.normalize().multiply(-0.4).setY(entity.velocity.y)
            }
        }

        val bounceOffset = 0.3 * (bounce * bounce - 1.3 * bounce) / -0.4225
        val sunkenOffset = 1.5 * (sunken * sunken)
        val offsetTotal = -sin(server.currentTick / 30.0f) / 6f + (bounceOffset - sunkenOffset)

        displayBellText?.teleport(meetingCenter.clone().add(0.0, 1.8 + offsetTotal, 0.0))
        displayBellText?.interpolationDelay = 0
        displayBellText?.interpolationDuration = 1
        displayBellText?.teleportDuration = 1

        displayBellItem?.setTransformationMatrix(
            Matrix4f()
                .rotateAffineXYZ(0f, server.currentTick / 75f, 0f)
                .translate(0f, 1.5f + offsetTotal.toFloat(), 0f)
        )
        displayBellItem?.interpolationDelay = 0
        displayBellItem?.interpolationDuration = 1

        if (bounce > 0) {
            bounce = max(bounce - 0.05, 0.0)
        }

        if (sunken > 0) {
            sunken = max(sunken - 0.05, 0.0)
        }

        when (state) {
            State.Discussion -> {
                displayBellText?.text("${ticksAsText(timing)} until voting starts".component)

                if (timing <= 0) {
                    this.startVoting()
                }
            }

            State.Voting -> {
                displayBellText?.text(Component.text {
                    it.append("${ticksAsText(timing)} until voting ends".colored(Colors.LIGHT_GRAY))
                    it.append(Component.newline())
                    it.append("Click me to vote!".component.decorate(TextDecoration.BOLD))
                })

                if (timing <= 0) {
                    this.startSuspense()
                }
            }

            State.Suspense -> {
                displayBellText?.text("The results are in...".colored(Colors.VERY_YELLOW))

                if (timing <= 0) {
                    session.endMeeting()
                }
            }

            else -> {}
        }
    }

    enum class State {
        Discussion,
        Voting,
        Suspense
    }
}