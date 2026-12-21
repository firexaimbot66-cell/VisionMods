pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
        maven("https://maven.fabricmc.net/")
        maven("https://maven.ornithemc.net/releases")
        maven("https://repo.polyfrost.org/releases")
    }

    plugins {
        kotlin("jvm") version "2.5.0"
        kotlin("plugin.compose") version "2.5.0"
        id("me.modmuss50.mod-publish-plugin") version "2.2.0"
        id("dev.detekt") version "2.0.0-alpha.6"
        id("net.ltgt.errorprone") version "5.2.0"
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
    id("dev.kikugie.loom-back-compat") version "0.4.2"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.ornithemc.net/releases")
        maven("https://repo.polyfrost.org/releases")
        maven("https://repo.polyfrost.org/snapshots")
        maven("https://redirector.kotlinlang.org/maven/compose-dev")
        google()
    }
}

stonecutter.create(rootProject) {
    versions(mapOf(
        "26.4-fabric" to "26.4",
        "26.3-fabric" to "26.3",
        "26.2-fabric" to "26.2",
        "26.1-fabric" to "26.1",
        "1.21.11-fabric" to "1.21.11",
        "1.21.1-fabric" to "1.21.1",
        "1.8.9-ornithe" to "1.8.9",
    ))
    vcsVersion = "26.4-fabric"
}

include(":core")
include(":compose-ui")

rootProject.name = "PolyCompose"
