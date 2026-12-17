// TestKit フィクスチャ: 基底より広い末端の companion 可視性トグル
// （規則 1 ⇔ 規則 3 の発火・解除 = docs/test/ケース06-ビルド動態.md BLD-18）
pluginManagement {
    plugins {
        kotlin("jvm") version "%%KOTLIN_VERSION%%"
        id("io.github.projectmapk.sealed-class-enumizer") version "%%ENUMIZER_VERSION%%"
    }
}

apply(from = "testkit.settings.gradle.kts")

rootProject.name = "ic-denotable"

buildCache {
    local {
        directory = "%%BUILD_CACHE_DIR%%"
    }
}
