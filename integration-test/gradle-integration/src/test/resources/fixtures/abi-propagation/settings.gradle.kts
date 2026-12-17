// TestKit フィクスチャ: 跨モジュール ABI 伝播（docs/コンパイラプラグイン設計00.md §5.3 #11・docs/test/ケース06-ビルド動態.md §4）
apply(from = "testkit.settings.gradle.kts")

rootProject.name = "abi-propagation"

include(
    ":producer",
    ":consumer",
)

buildCache {
    local {
        directory = "%%BUILD_CACHE_DIR%%"
    }
}
