package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.PersistentProvider
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.MessageProvider
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.ticksAsText
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
import io.github.metrolung.traitorgame.trait.event.server
import io.papermc.paper.persistence.PersistentDataKey
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class Intel(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer
) : Trait {
    override val settings: Trait.Settings
        get() = SETTINGS

    /**
     * This trait allows holders to see how much time is until the next meeting.
     */
    var intelSection by data.field(key("section"), Section.RefDataType(player.session.actionBarManager))

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        println("intel trait given")

        val session = event.session

        intelSection = event.session.actionBarManager.newSection(IntelSection())
        intelSection?.watch(event.player.uniqueId)

        val codeword = session.data.getOrPut(CODEWORD_KEY) { session.plugin.codewords.random() }
        event.server.scheduler.runTaskLater(event.plugin, { ->
            event.player.whenOnline { player ->
                player.entity.sendMessage(Component.text { it ->
                    it.append("The traitor codeword is ".colored(Colors.TRAITOR_RED))
                    it.append(codeword.replaceFirstChar { ch -> ch.uppercase() }.colored(Colors.WHITE))
                })
            }
        }, 80L)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        intelSection?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }
    
    class IntelSection(override val data: MutableDataContainer) : PersistentProvider<MessageProvider> {
        constructor(): this(MutableDataContainer())

        override val settings: PersistentProvider.Settings<MessageProvider>
            get() = SETTINGS

        override fun get() = MessageProvider { manager ->
            if (manager.session.activeMeeting != null) {
                return@MessageProvider null
            }
            if (manager.session.timeUntilNextMeeting == null) {
                return@MessageProvider null
            }
            return@MessageProvider "Meeting in ${ticksAsText(manager.session.timeUntilNextMeeting!!)}".colored(Intel.SETTINGS.traitColor)
        }

        companion object {
            val SETTINGS = PersistentProvider.Settings(
                key = key("intel_section"),
                provider = ::IntelSection
            )
        }
    }

    companion object {
        val CODEWORD_KEY = PersistentDataKey.of(key("codeword"), PersistentDataType.STRING)

        val SETTINGS = Trait.Settings(
            key = key("intel"),
            name = "Intel",
            traitColor = Colors.TRAITOR_RED,
            itemProvider = ItemBuilder(Material.RED_DYE),
            descriptionProvider = { "You can see exactly when the next meeting is called." },
            provider = ::Intel
        )
    }
}