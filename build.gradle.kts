plugins {
    kotlin("jvm") version "2.4.0"
    id("com.gradleup.shadow") version "9.4.2"
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.opencollab.dev/main/")
    maven("https://repo.xenondevs.xyz/releases")
    maven("https://jitpack.io")
    maven("https://repo.codemc.io/repository/maven-releases/")
    maven("https://repo.codemc.io/repository/maven-snapshots/")
    maven("https://repo.nekroplex.com/releases")
    maven("https://maven.maxhenkel.de/repository/public")
}

dependencies {
    implementation(kotlin("stdlib-jdk8"))
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly("org.geysermc.geyser:api:2.11.2-SNAPSHOT")
    compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT")
    compileOnly("com.github.retrooper:packetevents-spigot:2.15.0")
    compileOnly("com.github.koca2000:NoteBlockAPI:1.7.0")
    compileOnly("dev.jorel:commandapi-paper-core:12.1.0")
    compileOnly("de.maxhenkel.voicechat:voicechat-api:2.6.25")

    implementation("xyz.xenondevs.invui:invui:2.5.2")
    implementation("xyz.xenondevs.invui:invui-kotlin:2.5.2")

    implementation("com.uchuhimo:kotlinx-bimap:1.2")
    implementation("dev.jorel:commandapi-kotlin-paper:12.1.0")

    paperweight.paperDevBundle("26.3.build.+")
}

kotlin {
    jvmToolchain(25)
}

tasks {
    runServer {
        downloadPlugins {
            modrinth("PacketEvents", "2.15.0+spigot")
            modrinth("commandapi", "12.1.0")
//            modrinth("simple-voice-chat", "bukkit-2.6.25")
        }
        // Configure the Minecraft version for our task.
        // This is the only required configuration besides applying the plugin.
        // Your plugin's jar (or shadowJar if present) will be used automatically.
        minecraftVersion("26.3")
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}

kotlin {
    jvmToolchain(25)
}