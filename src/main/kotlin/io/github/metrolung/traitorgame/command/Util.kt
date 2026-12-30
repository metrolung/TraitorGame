package io.github.metrolung.traitorgame.command

import dev.jorel.commandapi.arguments.Argument
import dev.jorel.commandapi.kotlindsl.namespacedKeyArgument
import io.github.metrolung.traitorgame.Registries

fun Argument<*>.roleKeyArgument(
    nodeName: String,
    optional: Boolean = false,
    block: Argument<*>.() -> Unit = {}
) = namespacedKeyArgument(nodeName, optional) {
    includeSuggestions { _, builder ->
        for (key in Registries.roleRegistry.registered.values) {
            if (builder.remainingLowerCase in key.toString()) {
                builder.suggest(key.value.key.toString())
            }
        }
        builder.buildFuture()
    }
    block()
}


fun Argument<*>.traitKeyArgument(
    nodeName: String,
    optional: Boolean = false,
    block: Argument<*>.() -> Unit = {}
) = namespacedKeyArgument(nodeName, optional) {
    includeSuggestions { _, builder ->
        for (key in Registries.traitRegistry.registered.values) {
            if (builder.remainingLowerCase in key.toString()) {
                builder.suggest(key.value.key.toString())
            }
        }
        builder.buildFuture()
    }
    block()
}
