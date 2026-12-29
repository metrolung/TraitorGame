package io.github.metrolung.traitorgame.dialog.dsl

import io.papermc.paper.registry.data.dialog.DialogBase
import net.kyori.adventure.text.Component

// needs input support
class DialogDsl(
    var title: Component,
    var canClose: Boolean = true
) {
    var bodyDsl: BodyDsl = BodyDsl()
        private set
    var buttonsDsl: ButtonsDsl = ButtonsDsl()
        private set

    fun body(closeAfter: Boolean, configurer: BodyDsl.() -> Unit) {
        bodyDsl = BodyDsl(closeAfter).apply(configurer)
    }

    fun body(configurer: BodyDsl.() -> Unit) {
        bodyDsl = BodyDsl().apply(configurer)
    }

    fun buttons(columns: Int, configurer: ButtonsDsl.() -> Unit) {
        buttonsDsl = ButtonsDsl(columns).apply(configurer)
    }

    fun buttons(configurer: ButtonsDsl.() -> Unit) {
        buttonsDsl = ButtonsDsl().apply(configurer)
    }
}