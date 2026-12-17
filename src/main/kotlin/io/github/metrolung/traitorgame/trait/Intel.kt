package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.ClassKey
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.colored
import io.github.metrolung.traitorgame.communication.actionbar.Section
import io.github.metrolung.traitorgame.ticksAsText
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder
import kotlin.math.ceil
import kotlin.time.Duration.Companion.seconds

class Intel : Trait {
    /**
     * This trait allows holders to see how much time is until the next meeting.
     */
    var meetingTimeSection: Section? = null

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        val session = event.session
        meetingTimeSection = event.plugin.actionBarManager.newSection {
            if (event.session.activeMeeting != null) {
                return@newSection null
            }
            if (event.session.timeUntilNextMeeting == null) {
                return@newSection null
            }
            return@newSection "Meeting in ${ticksAsText(session.timeUntilNextMeeting!!)}".colored(Colors.TRAITOR_RED)
        }
        meetingTimeSection?.watch(event.player.uniqueId)
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        meetingTimeSection?.unwatch(event.player.uniqueId, removeIfNoWatchers = true)
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("intel"),
            name = "Intel",
            traitColor = Colors.TRAITOR_RED,
            itemProvider = ItemBuilder(Material.RED_DYE),
            descriptionProvider = { "You can see exactly when the next meeting is called." },
            provider = { Intel() }
        )
    }
}