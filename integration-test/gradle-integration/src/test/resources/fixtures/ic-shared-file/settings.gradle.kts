// TestKit フィクスチャ: 同一ファイルに 2 階層を同居させる境界（docs/test/ケース06-ビルド動態.md BLD-32）
pluginManagement {
    plugins {
        kotlin("jvm") version "%%KOTLIN_VERSION%%"
        id("io.github.projectmapk.sealed-class-enumizer") version "%%ENUMIZER_VERSION%%"
    }
}

apply(from = "testkit.settings.gradle.kts")

rootProject.name = "ic-shared-file"

buildCache {
    local {
        directory = "%%BUILD_CACHE_DIR%%"
    }
}
