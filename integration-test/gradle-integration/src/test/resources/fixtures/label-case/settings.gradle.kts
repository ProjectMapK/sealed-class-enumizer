// label-case フィクスチャ（docs/test/ケース06-ビルド動態.md BLD-48）:
// DSL の labelCase → コンパイラオプションの伝達と、@Enumize 具体指定の優先を実行時に観測する
apply(from = "testkit.settings.gradle.kts")

rootProject.name = "label-case"
