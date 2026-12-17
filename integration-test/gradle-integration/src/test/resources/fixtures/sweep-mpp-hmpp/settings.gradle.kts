// sweep-mpp-hmpp フィクスチャ（docs/test/ケース04-診断.md DIA-11 = HMPP 派生ソースセットへの末端逸脱）
pluginManagement {
    plugins {
        kotlin("jvm") version "%%KOTLIN_VERSION%%"
        kotlin("multiplatform") version "%%KOTLIN_VERSION%%"
        id("io.github.projectmapk.sealed-class-enumizer") version "%%ENUMIZER_VERSION%%"
    }
}

apply(from = "testkit.settings.gradle.kts")

rootProject.name = "sweep-mpp-hmpp"

