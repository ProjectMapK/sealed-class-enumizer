// ic-member-conflict フィクスチャ（docs/test/ケース06-ビルド動態.md BLD-47 final 継承トグル）
pluginManagement {
    plugins {
        kotlin("jvm") version "%%KOTLIN_VERSION%%"
        id("io.github.projectmapk.sealed-class-enumizer") version "%%ENUMIZER_VERSION%%"
    }
}

apply(from = "testkit.settings.gradle.kts")

rootProject.name = "ic-member-conflict"
