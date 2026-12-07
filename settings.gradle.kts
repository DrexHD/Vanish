pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.kikugie.dev/snapshots")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
    id("dev.kikugie.loom-back-compat") version "0.4.2"
}

stonecutter {
    create(rootProject) {
        versions("1.21.1", "1.21.4", "1.21.5", "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1", "26.2", "26.3", "26.4")
        vcsVersion = "26.4"
    }
}
