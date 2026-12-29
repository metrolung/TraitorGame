package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.communication.InfoPresenter
import net.kyori.adventure.text.Component

data class GameResult(
    val session: Session,
    val winners: Set<SessionPlayer>,
    val losers: Set<SessionPlayer>,
    val reason: EndGameReason,
) {
}