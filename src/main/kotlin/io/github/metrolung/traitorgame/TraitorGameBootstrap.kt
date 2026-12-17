package io.github.metrolung.traitorgame

import io.papermc.paper.plugin.bootstrap.BootstrapContext
import io.papermc.paper.plugin.bootstrap.PluginBootstrap
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents

class TraitorGameBootstrap : PluginBootstrap {
    override fun bootstrap(context: BootstrapContext) {

        context.lifecycleManager.registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY) { event ->
            val packUri = this.javaClass.getResource("/datapack")!!.toURI()

            event.registrar().discoverPack(packUri, "provided")
        }
    }

}