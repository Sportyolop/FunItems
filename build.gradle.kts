plugins {
    java // Оставляем только Java, чтобы избежать ошибок с Kotlin
}

group = "me.comaru"
version = "1.0"

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    // Spigot API 1.17.1
    compileOnly("org.spigotmc:spigot-api:1.17.1-R0.1-SNAPSHOT")

    // WorldGuard & WorldEdit для приватов
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.6")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.2.5")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.2.5")
    compileOnly("org.jetbrains:annotations:23.0.0")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    sourceCompatibility = "16"
    targetCompatibility = "16"
}

// Упрощенный блок обработки ресурсов
tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}