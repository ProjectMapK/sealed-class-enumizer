// TestKit フィクスチャ: 参照不能 kind 用 IR-only アクセサの IC 決定性検証
// （clean / incremental / from-cache のバイト一致）
apply(from = "testkit.settings.gradle.kts")

rootProject.name = "ic-kind-accessor"

buildCache {
    local {
        directory = "%%BUILD_CACHE_DIR%%"
    }
}
