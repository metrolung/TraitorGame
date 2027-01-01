package io.github.metrolung.traitorgame.trait.traits

import io.github.metrolung.traitorgame.SessionPlayer
import io.github.metrolung.traitorgame.Skin
import io.github.metrolung.traitorgame.data.MutableDataContainer
import io.github.metrolung.traitorgame.key
import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.roles.Unaligned
import io.github.metrolung.traitorgame.role.roles.Undead
import io.github.metrolung.traitorgame.trait.RoleTrait
import io.github.metrolung.traitorgame.trait.Trait
import io.github.metrolung.traitorgame.trait.TraitCause
import io.github.metrolung.traitorgame.trait.event.TraitEvent
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.persistence.PersistentDataType
import xyz.xenondevs.invui.item.ItemBuilder
import java.util.UUID

data class UndeadTrait(
    override val uniqueId: UUID,
    override val causes: MutableSet<TraitCause>,
    override val data: MutableDataContainer,
    override val player: SessionPlayer,
    val necromancer: SessionPlayer? = null
) : RoleTrait {
    override val settings: Trait.Settings
        get() = SETTINGS
    override val roleSettings: Role.Settings
        get() = Undead.SETTINGS

    var disguiseId: Int? by data.field(key("disguise_id"), PersistentDataType.INTEGER)

    override fun getAuxiliaryTraits(): List<Trait.Provider>
        = super.getAuxiliaryTraits() + listOf(
            { uniqueId, causes, data, player -> NecromancerArmy(uniqueId, causes, data, player, necromancer) },
            Muted.SETTINGS.provider
        )

    override fun onTraitGiven(event: TraitEvent.GivenEvent) {
        disguiseId = event.player.setAppearance(Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTc4NjQ0OTc4Mjc5NiwKICAicHJvZmlsZUlkIiA6ICI2NWI5NTU1YWQyMGU0NWM5YjFkNmU3MjQwNjU0NTBkNCIsCiAgInByb2ZpbGVOYW1lIiA6ICJNSEZfTWVybCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8yYjE3Y2VkM2RjZjI1NmY4M2JmYTA0ZjJjOTg3MWYwZjZjNzY1ZjI2OTIxZjEzZDBjN2RiYTU0MDY0MWM4N2Y4IgogICAgfQogIH0KfQ==",
            "DyaKEOmLccgF874Hhm2idE9V6Blrtn3aVfYv4MbTQD1KXoikw7eMz8Pux6OIrqZX6mI1ag0Rzl3FdGerkNiP85BSwxvgHpz9jyzIDdsOwkRH3CsAne7H/QQdP8eWj4Kp25G9oEkp/bet2ngCm4ix4noD/5ewg4y5v5uR5C1zYyxI7vnalA4rx2x/BUY+c5Ag+LdqnIHBjrQnw4w20I/AO/V1V9UUdMvTZ5aHkb+FdfNJmtIWlGWpWl2bkZExHAUUZEKv0QvPVbg/SmXsO2wFJCxgjlzsdt8AsAo4dQLYxtATr/yoN2QffIVZunHDn8Q0dxEcvJ4jGgbLsASysPN1hkMz9rMQ7Et+5+cCHNN3NqtFXuUIH8Yb+VMDekbknrZhKwaDUgR2SHNb6gHMem7sJCdHJiUHfT4mKOFshVBC1hYBBTZdtsFySwv7HRYBKH+xHlwBwlsa2xRdtg5/84MzihoVcPn4ny4nlpF2Dr/tOiWIAIH6Q01qIYhVRBvwKyLqyHcYejJoy/8qdeYJbnPH6S9wB+LV72hDzsPJcmMFhqKoT3H1oTkZnBYNwb8K0pSrkT7+azVTo7lSAeOGXqTsm35mROVy+i/0PFK/UXGXogPktvmB98vl+xzVAHPT6Dta6nnxZy32RvZWaN4AMw4jBjjwIlcQX5oaXAyifQao0vk="
        ))
    }

    override fun onTraitTaken(event: TraitEvent.TakenEvent) {
        disguiseId?.let { event.player.removeAppearance(it) }
    }

    override fun onMeetingStarted(event: TraitEvent.MeetingStartedEvent) {
        event.player.whenOnline { player ->
            player.entity.gameMode = GameMode.SPECTATOR
        }
    }

    override fun onMeetingEnded(event: TraitEvent.MeetingEndedEvent) {
        event.player.whenOnline { player ->
            player.entity.gameMode = GameMode.SURVIVAL
            player.returnLocation?.let { player.entity.teleport(it) }
        }
    }

    override fun onDealDamage(event: TraitEvent.DamageEvent.Direct) {
        val victim = event.victimPlayer ?: return

        if (victim.uniqueId == necromancer?.uniqueId) {
            event.damageAmount = 0.0
            event.handle()
        }
    }

    override fun onTakeDamage(event: TraitEvent.DamageEvent.Direct) {
        if (event.isKilling) {
            event.player.changeRole(Unaligned.SETTINGS.provider)
        }
    }

    override fun canVote(sessionPlayer: SessionPlayer): Boolean {
        return false
    }

    override fun canBeVoted(sessionPlayer: SessionPlayer): Boolean {
        return false
    }

    companion object {
        val SETTINGS = Trait.Settings(
            key = key("undead"),
            name = "Undead",
            traitColor = Undead.SETTINGS.roleColor,
            itemProvider = ItemBuilder(Material.ROTTEN_FLESH),
            descriptionProvider = { "You may not attend meetings." },
            provider = ::UndeadTrait
        )
    }
}