package io.github.metrolung.traitorgame.dialog.dsl

import net.kyori.adventure.text.Component

// needs input support
class DialogDsl(
    var title: Component,
    var canClose: Boolean = true,
    internal var bodyDsl: BodyDsl = BodyDsl(),
    internal var buttonsDsl: ButtonsDsl = ButtonsDsl()
) {
    fun body(configurer: BodyDsl.() -> Unit) {
        bodyDsl = BodyDsl().apply(configurer)
    }

    fun buttons(columns: Int, configurer: ButtonsDsl.() -> Unit) {
        buttonsDsl = ButtonsDsl().apply(configurer)
    }

    fun buttons(configurer: ButtonsDsl.() -> Unit) {
        buttonsDsl = ButtonsDsl().apply(configurer)
    }
}