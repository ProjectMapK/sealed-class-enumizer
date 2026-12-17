// TestKit フィクスチャ: MPP（jvm + js / wasmJs の klib）での末端追加ラウンド
// docs/test/ケース06-ビルド動態.md BLD-42（V8 の klib IC）
apply(from = "testkit.settings.gradle.kts")

rootProject.name = "ic-mpp"

buildCache {
    local {
        directory = "%%BUILD_CACHE_DIR%%"
    }
}
