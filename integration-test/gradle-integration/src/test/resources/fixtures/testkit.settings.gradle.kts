// TestKit の各ビルドに共通の設定（docs/test/フィクスチャ構成.md §4）
val kotlinVersion = providers.gradleProperty("fixtureKotlinVersion").get()
val enumizerVersion = providers.gradleProperty("fixtureEnumizerVersion").get()

// ローカル Maven にある第三者の成果物は Gradle Module Metadata を欠くことがある。
// 本体とプラグインマーカーだけをローカルから解決する
fun RepositoryHandler.enumizerLocal() {
    mavenLocal { content { includeGroupAndSubgroups("io.github.projectmapk") } }
}

pluginManagement.repositories {
    enumizerLocal()
    gradlePluginPortal()
    mavenCentral()
}

pluginManagement.plugins {
    kotlin("jvm") version kotlinVersion
    kotlin("multiplatform") version kotlinVersion
    id("io.github.projectmapk.sealed-class-enumizer") version enumizerVersion
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositories {
        enumizerLocal()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            library(
                "runtimeApi",
                "io.github.projectmapk:sealed-class-enumizer-runtime-api:$enumizerVersion",
            )
        }
    }
}

buildCache {
    local { directory = providers.gradleProperty("fixtureBuildCache").get() }
}
