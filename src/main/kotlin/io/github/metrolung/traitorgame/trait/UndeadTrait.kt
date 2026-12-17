package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.ClassKey
import io.github.metrolung.traitorgame.Colors
import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.TraitorGamePlugin
import io.github.metrolung.traitorgame.role.roles.Necromancer
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import io.github.metrolung.traitorgame.trait.event.plugin
import org.bukkit.GameMode
import org.bukkit.Material
import xyz.xenondevs.invui.item.ItemBuilder

class UndeadTrait(val necromancer: SessionPlayer? = null) : Trait {
    var disguiseId: Int? = null

    override fun getAuxiliaryTraits(): List<(SessionPlayer?) -> Trait>
        = super.getAuxiliaryTraits() + { NecromancerArmy(necromancer) }

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        disguiseId = event.player.setAppearance(event.plugin.skinChanger.newSkin(
            "ewogICJ0aW1lc3RhbXAiIDogMTc4NjQ0OTc4Mjc5NiwKICAicHJvZmlsZUlkIiA6ICI2NWI5NTU1YWQyMGU0NWM5YjFkNmU3MjQwNjU0NTBkNCIsCiAgInByb2ZpbGVOYW1lIiA6ICJNSEZfTWVybCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8yYjE3Y2VkM2RjZjI1NmY4M2JmYTA0ZjJjOTg3MWYwZjZjNzY1ZjI2OTIxZjEzZDBjN2RiYTU0MDY0MWM4N2Y4IgogICAgfQogIH0KfQ==",
            "DyaKEOmLccgF874Hhm2idE9V6Blrtn3aVfYv4MbTQD1KXoikw7eMz8Pux6OIrqZX6mI1ag0Rzl3FdGerkNiP85BSwxvgHpz9jyzIDdsOwkRH3CsAne7H/QQdP8eWj4Kp25G9oEkp/bet2ngCm4ix4noD/5ewg4y5v5uR5C1zYyxI7vnalA4rx2x/BUY+c5Ag+LdqnIHBjrQnw4w20I/AO/V1V9UUdMvTZ5aHkb+FdfNJmtIWlGWpWl2bkZExHAUUZEKv0QvPVbg/SmXsO2wFJCxgjlzsdt8AsAo4dQLYxtATr/yoN2QffIVZunHDn8Q0dxEcvJ4jGgbLsASysPN1hkMz9rMQ7Et+5+cCHNN3NqtFXuUIH8Yb+VMDekbknrZhKwaDUgR2SHNb6gHMem7sJCdHJiUHfT4mKOFshVBC1hYBBTZdtsFySwv7HRYBKH+xHlwBwlsa2xRdtg5/84MzihoVcPn4ny4nlpF2Dr/tOiWIAIH6Q01qIYhVRBvwKyLqyHcYejJoy/8qdeYJbnPH6S9wB+LV72hDzsPJcmMFhqKoT3H1oTkZnBYNwb8K0pSrkT7+azVTo7lSAeOGXqTsm35mROVy+i/0PFK/UXGXogPktvmB98vl+xzVAHPT6Dta6nnxZy32RvZWaN4AMw4jBjjwIlcQX5oaXAyifQao0vk="
        ))
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        disguiseId?.let { event.player.removeAppearance(it) }
    }

    override fun onMeetingStarted(event: TraitEvent.MeetingStartedEvent) {
        event.player.setMuted(true)
        event.player.whenOnline { player ->
            player.entity.gameMode = GameMode.SPECTATOR
        }
    }

    override fun onMeetingEnded(event: TraitEvent.MeetingEndedEvent) {
        event.player.setMuted(false)
        event.player.whenOnline { player ->
            player.entity.gameMode = GameMode.SURVIVAL
            player.returnLocation?.let { player.entity.teleport(it) }
        }
    }

    override fun canVote(sessionPlayer: SessionPlayer): Boolean {
        return false
    }

    override fun canBeVoted(sessionPlayer: SessionPlayer): Boolean {
        return false
    }

    override val settings: Trait.Settings
        get() = SETTINGS

    companion object {
        val SETTINGS = Trait.Settings(
            key = TraitorGamePlugin.key("undead"),
            name = "Undead",
            traitColor = Colors.NECROMANCER_GREEN,
            itemProvider = ItemBuilder(Material.ROTTEN_FLESH),
            descriptionProvider = { "You may not attend meetings." },
            provider = { UndeadTrait() }
        )
    }
}