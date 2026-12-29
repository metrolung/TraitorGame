package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.api.Floodgate
import io.github.metrolung.traitorgame.api.Geyser
import io.github.metrolung.traitorgame.command.*
import io.github.metrolung.traitorgame.communication.NametagManager
import io.github.metrolung.traitorgame.communication.PlayerListManager
import io.github.metrolung.traitorgame.dialog.DialogHelper
import io.github.metrolung.traitorgame.role.roles.*
import io.github.metrolung.traitorgame.trait.traits.Bard
import io.github.metrolung.traitorgame.trait.traits.Coroner
import io.github.metrolung.traitorgame.trait.traits.Detective
import io.github.metrolung.traitorgame.trait.traits.Baker
import io.github.metrolung.traitorgame.trait.traits.Bouncy
import io.github.metrolung.traitorgame.trait.traits.Forensic
import io.github.metrolung.traitorgame.trait.traits.Ghost
import io.github.metrolung.traitorgame.trait.traits.Intel
import io.github.metrolung.traitorgame.trait.traits.JesterTrait
import io.github.metrolung.traitorgame.trait.traits.LastChance
import io.github.metrolung.traitorgame.trait.traits.NecromancerTrait
import io.github.metrolung.traitorgame.trait.traits.IncognitoTrait
import io.github.metrolung.traitorgame.trait.traits.MogulTrait
import io.github.metrolung.traitorgame.trait.traits.Mystic
import io.github.metrolung.traitorgame.trait.traits.Sheriff
import io.github.metrolung.traitorgame.trait.traits.Swabber
import io.github.metrolung.traitorgame.trait.traits.UndeadTrait
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Material
import org.bukkit.inventory.ShapedRecipe
import org.bukkit.plugin.java.JavaPlugin
import org.geysermc.floodgate.api.event.skin.SkinApplyEvent
import org.geysermc.geyser.api.event.EventRegistrar
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineResourcePacksEvent
import java.io.File


class TraitorGamePlugin : JavaPlugin(), EventRegistrar {
    lateinit var sessionManager: SessionManager
//    lateinit var waypointsManager: WaypointsManager
//    lateinit var actionBarManager: ActionBarManager
    lateinit var playerListManager: PlayerListManager
    lateinit var nametagManager: NametagManager
    lateinit var skinChanger: SkinChanger
    lateinit var chunkLoader: ChunkLoader
    lateinit var resourcePackManager: ResourcePackManager
    lateinit var codewords: List<String>



    override fun reloadConfig() {
        super.reloadConfig()
        Registries.roleRegistry.updateConfigs()
        Registries.traitRegistry.updateConfigs()
    }

    override fun onEnable() {
        Log.logger = this.slF4JLogger

        val pack = this.server.datapackManager.getPack(this.pluginMeta.name + "/provided");
        if (pack != null && pack.isEnabled) {
            this.slF4JLogger.info("Datapack loaded successfully!")
        } else {
            this.slF4JLogger.error("Datapack failed to load.")
        }

        Environment.initClocks(this.server)

        this.sessionManager = SessionManager(this)
        this.playerListManager = PlayerListManager(this, this.server)
        this.nametagManager = NametagManager()
        this.skinChanger = SkinChanger(this, this.server)
        this.chunkLoader = ChunkLoader(this, this.server)
        this.resourcePackManager = ResourcePackManager(this)

        server.pluginManager.registerEvents(this.playerListManager, this)
        server.pluginManager.registerEvents(this.skinChanger, this)
        server.pluginManager.registerEvents(this.chunkLoader, this)
        server.pluginManager.registerEvents(this.resourcePackManager, this)

        server.pluginManager.registerEvents(DialogHelper, this)

        Floodgate.api?.eventBus?.subscribe(SkinApplyEvent::class.java, this.skinChanger::onSkinLoad)
        Geyser.api?.eventBus()?.subscribe(this, GeyserDefineResourcePacksEvent::class.java, this.resourcePackManager::onDefineResourcePack)

        if (!File(dataFolder, "songs").isDirectory) {
            saveResource("songs/golden_brown.nbs", false)
        }
        saveResource("config.yml", false)
        saveResource("roles.yml", false)
        saveResource("traits.yml", false)
        saveResource("InstrumentsBE.mcpack", false)

        PersistentProvider.EntityLocation.SETTINGS.register()
        PersistentProvider.Null.SETTINGS.register()
        PersistentProvider.StaticMessage.SETTINGS.register()

        Bard.BardSection.SETTINGS.register()
        Intel.IntelSection.SETTINGS.register()
        JesterTrait.JesterSection.SETTINGS.register()
        IncognitoTrait.IncognitoSection.SETTINGS.register()

        Registries.traitRegistry.addConfigurationFile(this.namespace(), File(dataFolder, "traits.yml"))
        Registries.roleRegistry.addConfigurationFile(this.namespace(), File(dataFolder, "roles.yml"))

        Survivor.SETTINGS.register()
        Traitor.SETTINGS.register()
        Mogul.SETTINGS.register()
        Necromancer.SETTINGS.register()
        Jester.SETTINGS.register()
        Infector.SETTINGS.register()
        Incognito.SETTINGS.register()
        Undead.SETTINGS.register()

        Bard.SETTINGS.register()
        Bouncy.SETTINGS.register()
        Coroner.SETTINGS.register()
        Detective.SETTINGS.register()
        Baker.SETTINGS.register()
        Forensic.SETTINGS.register()
        Ghost.SETTINGS.register()
        Intel.SETTINGS.register()
        JesterTrait.SETTINGS.register()
        LastChance.SETTINGS.register()
        MogulTrait.SETTINGS.register()
        Mystic.SETTINGS.register()
        NecromancerTrait.SETTINGS.register()
        IncognitoTrait.SETTINGS.register()
        Sheriff.SETTINGS.register()
        Swabber.SETTINGS.register()
        UndeadTrait.SETTINGS.register()

        Registries.roleRegistry.updateConfigs()
        Registries.traitRegistry.updateConfigs()

        roleCommand(this)
        traitCommand(this)
        this.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            event.registrar().register(TraitorGameCommand(this).create().build())
//            event.registrar().register(RoleCommand(this).create().build())
            event.registrar().register(VoteCommand(this).create().build())
            event.registrar().register(BackCommand(this).create().build())
            event.registrar().register(InfoCommand.create().build())
            event.registrar().register(ShoutCommand.create().build())
        }

        initRecipes()

        codewords = getResource("codewords.txt")?.bufferedReader(Charsets.UTF_8)?.readLines() ?: listOf("")

        this.resourcePackManager.loadSongs()
    }

    fun initRecipes() {
        val swabRecipe = ShapedRecipe(key("swab"), Swabber.swab.apply { amount = 4 })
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
        sessionManager.saveSession()
    }
}
