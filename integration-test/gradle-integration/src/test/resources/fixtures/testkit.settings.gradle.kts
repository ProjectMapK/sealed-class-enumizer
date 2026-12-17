// TestKit の各ビルドに共通の設定（docs/test/フィクスチャ構成.md §4）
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

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositories {
        enumizerLocal()
        mavenCentral()
    }
}
