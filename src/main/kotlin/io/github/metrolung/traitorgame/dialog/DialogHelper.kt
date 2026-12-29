package io.github.metrolung.traitorgame.dialog

import io.github.metrolung.traitorgame.component
import io.github.metrolung.traitorgame.dialog.dsl.DialogDsl
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import org.bukkit.entity.Entity
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.util.UUID

object DialogHelper : Listener {
    private val openDialogs = mutableMapOf<UUID, LinkedHashMap<Any, DialogProvider>>()

    private fun goBack(audience: Audience) {
        audience.forEachAudience { audience ->
            if (audience !is Entity) return@forEachAudience

            audience.closeDialog()
            run {
                val dialogs = openDialogs[audience.uniqueId] ?: return@run
                val lastIndex = dialogs.keys.lastOrNull() ?: return@forEachAudience
                dialogs.remove(lastIndex)
                val reopenDialog = dialogs.values.lastOrNull() ?: return@run

                audience.showDialog(reopenDialog.get())
                return@forEachAudience
            }
        }
    }

    fun new(title: Component? = null, configurer: DialogDsl.() -> Unit): DialogProvider {
        return {
            val dsl = DialogDsl(title ?: "Untitled".component).apply(configurer)

            val buttons = dsl.buttonsDsl.buttons
            val columns = dsl.buttonsDsl.columns

            val backButton = ActionButton.create(
                "Back".component,
                null,
                256,
                DialogAction.customClick(
                    { _, audience ->
                        goBack(audience)
                    },
                    ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()
                )
            )

            val dialogType = if (buttons.isEmpty()) {
                DialogType.notice(backButton)
            } else {
                DialogType.multiAction(
                    buttons,
                    backButton,
                    columns
                )
            }

            Dialog.create { builder ->
                builder.empty()
                    .base(
                        DialogBase
                            .builder(dsl.title)
                            .body(dsl.bodyDsl.elements)
                            .canCloseWithEscape(dsl.canClose)
                            .pause(false)
                            .afterAction(if (dsl.bodyDsl.closeAfter) DialogBase.DialogAfterAction.CLOSE else DialogBase.DialogAfterAction.NONE)
                            .build()
                    )
                    .type(dialogType)
            }
        }
    }


    fun showDialog(audience: Audience, dialog: DialogProvider, key: Any = dialog) {
        audience.forEachAudience { audience ->
            if (audience is Entity) {
                val dialogs = openDialogs.getOrPut(audience.uniqueId) { linkedMapOf() }

                dialogs.remove(key)

                dialogs[key] = dialog
            }
        }

        audience.showDialog(dialog.get())
    }


    @EventHandler
    fun onMove(event: PlayerMoveEvent) {
        if (event.hasChangedOrientation() && event.player.uniqueId in openDialogs) {
            openDialogs.remove(event.player.uniqueId)
        }
    }

    @EventHandler
    fun onLeave(event: PlayerQuitEvent) {
        openDialogs.remove(event.player.uniqueId)
    }

}