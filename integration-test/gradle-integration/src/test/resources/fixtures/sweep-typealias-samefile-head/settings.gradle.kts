// 手動 Enumized への typealias を階層と同一ファイルに置いて生成 API を検証する
pluginManagement {
    plugins {
        kotlin("jvm") version "%%KOTLIN_VERSION%%"
        kotlin("multiplatform") version "%%KOTLIN_VERSION%%"
        id("io.github.projectmapk.sealed-class-enumizer") version "%%ENUMIZER_VERSION%%"
    }
}

apply(from = "testkit.settings.gradle.kts")

rootProject.name = "sweep-typealias-samefile-head"
