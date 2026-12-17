// diag-cross-absorb フィクスチャ（docs/test/フィクスチャ構成.md §4「TestKit 運用方針」）
apply(from = "testkit.settings.gradle.kts")

rootProject.name = "diag-cross-absorb"

include(":lib", ":app")
