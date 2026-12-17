package io.github.metrolung.traitorgame

import com.github.retrooper.packetevents.resources.ResourceLocation
import io.github.metrolung.traitorgame.api.Floodgate
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.command.*
import io.github.metrolung.traitorgame.communication.NametagManager
import io.github.metrolung.traitorgame.communication.PlayerListManager
import io.github.metrolung.traitorgame.communication.actionbar.ActionBarManager
import io.github.metrolung.traitorgame.communication.waypoints.WaypointsManager
import io.github.metrolung.traitorgame.dialog.DialogManager
import io.github.metrolung.traitorgame.role.roles.*
import io.github.metrolung.traitorgame.trait.*
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.inventory.ShapedRecipe
import org.bukkit.plugin.java.JavaPlugin
import org.geysermc.floodgate.api.event.skin.SkinApplyEvent
import org.geysermc.geyser.api.event.EventRegistrar
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineResourcePacksEvent
import java.io.File
import java.nio.file.Files


class TraitorGamePlugin : JavaPlugin(), EventRegistrar {
    lateinit var sessionManager: SessionManager
    lateinit var waypointsManager: WaypointsManager
    lateinit var actionBarManager: ActionBarManager
    lateinit var playerListManager: PlayerListManager
    lateinit var nametagManager: NametagManager
    lateinit var skinChanger: SkinChanger
    lateinit var chunkLoader: ChunkLoader
    lateinit var songManager: SongManager

//    val mogul = roleManager.registerRole(Mogul.SETTINGS)
//    val detective = roleManager.registerRole(Detective.SETTINGS)
//    val astral = roleManager.registerRole(Astral.SETTINGS)
//    val jester = roleManager.registerRole(Jester.SETTINGS)

    override fun reloadConfig() {
        super.reloadConfig()
        TraitRegistry.updateConfigs()
        RoleRegistry.updateConfigs()
    }

    override fun onEnable() {
        val pack = this.server.datapackManager.getPack(this.pluginMeta.name + "/provided");
        if (pack != null && pack.isEnabled) {
            this.slF4JLogger.info("Datapack loaded successfully!")
        } else {
            this.slF4JLogger.error("Datapack failed to load.")
        }

        Environment.initClocks(this.server)

        this.sessionManager = SessionManager()
        this.waypointsManager = WaypointsManager(this.server)
        this.actionBarManager = ActionBarManager(this.server)
        this.playerListManager = PlayerListManager(this, this.server)
        this.nametagManager = NametagManager()
        this.skinChanger = SkinChanger(this, this.server)
        this.chunkLoader = ChunkLoader(this, this.server)
        this.songManager = SongManager(this)

        server.pluginManager.registerEvents(this.waypointsManager, this)
        server.pluginManager.registerEvents(this.actionBarManager, this)
        server.pluginManager.registerEvents(this.playerListManager, this)
        server.pluginManager.registerEvents(this.skinChanger, this)
        server.pluginManager.registerEvents(this.chunkLoader, this)
        server.pluginManager.registerEvents(this.songManager, this)

        server.pluginManager.registerEvents(DialogManager, this)

        Floodgate.api?.eventBus?.subscribe(SkinApplyEvent::class.java, this.skinChanger::onSkinLoad)
        Geyser.api?.eventBus()?.subscribe(this, GeyserDefineResourcePacksEvent::class.java, this.songManager::onDefineResourcePack)

        if (!File(dataFolder, "songs").isDirectory) {
            saveResource("songs/golden_brown.nbs", false)
        }
        saveResource("config.yml", false)
        saveResource("roles.yml", false)
        saveResource("traits.yml", false)

        TraitRegistry.setConfigFile(this, File(dataFolder, "traits.yml"))
        RoleRegistry.setConfigFile(this, File(dataFolder, "roles.yml"))

        Survivor.SETTINGS.register(RoleRegistry)
        Traitor.SETTINGS.register(RoleRegistry)
        Mogul.SETTINGS.register(RoleRegistry)
        Necromancer.SETTINGS.register(RoleRegistry)
        Jester.SETTINGS.register(RoleRegistry)
        Parasite.SETTINGS.register(RoleRegistry)
        Shapeshifter.SETTINGS.register(RoleRegistry)
        Undead.SETTINGS.register(RoleRegistry)

        Bard.SETTINGS.register(TraitRegistry)
        Coroner.SETTINGS.register(TraitRegistry)
        Detective.SETTINGS.register(TraitRegistry)
        Forensic.SETTINGS.register(TraitRegistry)
        Ghost.SETTINGS.register(TraitRegistry)
        Intel.SETTINGS.register(TraitRegistry)
        LastChance.SETTINGS.register(TraitRegistry)
        NecromancerTrait.SETTINGS.register(TraitRegistry)
        Pacifist.SETTINGS.register(TraitRegistry)
        ShapeshifterTrait.SETTINGS.register(TraitRegistry)
        Sheriff.SETTINGS.register(TraitRegistry)
        Swabber.SETTINGS.register(TraitRegistry)
        UndeadTrait.SETTINGS.register(TraitRegistry)
        Victim.SETTINGS.register(TraitRegistry)

        RoleRegistry.updateConfigs()
        TraitRegistry.updateConfigs()

        this.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            event.registrar().register(TraitorGameCommand(this).create().build())
            event.registrar().register(RoleCommand(this).create().build())
            event.registrar().register(VoteCommand(this).create().build())
            event.registrar().register(BackCommand(this).create().build())
            event.registrar().register(InfoCommand.create().build())
            event.registrar().register(ShoutCommand.create().build())
        }

        initRecipes()

        //

        saveResource("InstrumentsBE.mcpack", false)

        //

        this.songManager.loadSongs()
    }

    fun initRecipes() {
        val swabRecipe = ShapedRecipe(key("swab"), Swabber.SWAB.apply { amount = 4 })
        swabRecipe.shape(
            " s ",
            " | ",
            " s "
        )
        swabRecipe.setIngredient('s', Material.STRING)
        swabRecipe.setIngredient('|', Material.STICK)

        this.server.addRecipe(swabRecipe)
    }

    override fun onDisable() {
        sessionManager.endSession()
    }

    companion object {
        const val NAMESPACE = "traitorgame"

        fun key(s: String) = NamespacedKey(NAMESPACE, s)
        fun resource(s: String) = ResourceLocation(NAMESPACE, s)
    }

    fun getCodewords(): List<String> {
        val codewords = getResource("codewords.txt") ?: return listOf("sus")
        val reader = codewords.bufferedReader(Charsets.UTF_8)
        return reader.readLines()
    }
}
