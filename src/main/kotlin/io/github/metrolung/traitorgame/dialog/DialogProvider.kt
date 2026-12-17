package io.github.metrolung.traitorgame.dialog

import io.papermc.paper.dialog.Dialog
import net.kyori.adventure.audience.Audience

fun interface DialogProvider {
    fun get(): Dialog

    fun show(audience: Audience, key: Any = this) {
        DialogManager.showDialog(audience, this, key)
    }
}