package io.github.metrolung.traitorgame.communication.actionbar

import java.util.UUID

class Section(
    val actionBarManager: ActionBarManager,
    val uniqueId: UUID,
//    val identifier: Key?,
    var messageProvider: MessageProvider,
    var timeout: Int?,
    internal val audience: MutableSet<UUID>,
) {
    var active: Boolean = true
        internal set

    fun unwatch(player: UUID, removeIfNoWatchers: Boolean = false) {
        actionBarManager.unwatchSection(player, this, removeIfNoWatchers)
    }

    fun watch(player: UUID) {
        actionBarManager.watchSection(player, this)
    }

    fun delete() {
        actionBarManager.removeSection(this)
    }
}