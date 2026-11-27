pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        maven("https://maven.neoforged.net/releases")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.kikugie.dev/releases")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.7.11"
}

rootProject.name = "antique_atlas_reborn"

// Узел Stonecutter = <версия MC>-<лоадер>; его свойства — versions/<узел>/gradle.properties,
// скрипт сборки выбирается по лоадеру: build.<лоадер>.gradle в корне.
// Новый узел: строка здесь + папка versions/<узел> с gradle.properties.
val targets = linkedMapOf(
    "1.20.1" to listOf("forge", "fabric"),
    "1.21.1" to listOf("neoforge", "fabric"),
    "1.21.11" to listOf("neoforge", "fabric"),
    "26.1.2" to listOf("neoforge", "fabric"),
    "26.2" to listOf("neoforge", "fabric"),
    "26.3" to listOf("neoforge", "fabric"),
)

stonecutter {
    create(rootProject) {
        for ((mc, loaders) in targets) {
            for (loader in loaders) version("$mc-$loader", mc).buildscript("build.$loader.gradle")
        }
        vcsVersion = "1.21.1-neoforge"
    }
}
