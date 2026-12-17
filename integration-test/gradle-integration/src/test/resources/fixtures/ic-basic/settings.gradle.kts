// TestKit フィクスチャ: プラグイン一式をローカル Maven から解決する
// （docs/test/フィクスチャ構成.md §4）
apply(from = "testkit.settings.gradle.kts")

rootProject.name = "ic-basic"

buildCache {
    local {
        directory = "%%BUILD_CACHE_DIR%%"
    }
}
