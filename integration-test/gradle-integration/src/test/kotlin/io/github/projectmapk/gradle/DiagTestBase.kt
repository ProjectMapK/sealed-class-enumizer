package io.github.projectmapk.gradle

import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import org.gradle.testkit.runner.BuildResult
import org.junit.jupiter.api.TestInstance

// 診断カタログ系テストの共通基盤（docs/test/フィクスチャ構成.md §4「TestKit 運用方針」）。
// 同一フィクスチャを参照する複数のテストメソッドが 1 回のビルド結果を共有して、TestKit の
// 起動回数を抑える（1 フィクスチャ = 1 ビルドで複数診断をまとめて検証する方針）。
// 共有の単位はフィクスチャ + 起動引数であり、クラスを跨いでも同じ組のビルドは 1 回だけ走る
// （同一フィクスチャの複数ビルド = fail モジュールと ok モジュールの分離・別タスクの追加ビルドは
// 組毎に 1 回ずつ）。
//
// テストメソッド単位の並行実行に対し、本基盤の派生クラスはクラス内だけが直列になる。
// JUnit は PER_CLASS のテストクラスのメソッドを、明示しない限り並行実行しない。
// 同じビルドを待つだけのメソッドが並行実行の枠を埋めないよう、この直列を保つ。
// クラス同士は他のテストと同じく並行に走る
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class DiagTestBase {
    // フィクスチャを展開して buildAndFail し、その結果を返す
    protected fun failResult(fixture: String, vararg tasks: String): BuildResult =
        shared(fixture, tasks) { TestKitHarness.buildAndFail(prepare(fixture), *tasks) }

    protected fun failOutput(fixture: String, vararg tasks: String): String =
        failResult(fixture, *tasks).output

    // フィクスチャを展開して build（成功）し、その出力を返す（非発火 near-miss 用）
    protected fun successOutput(fixture: String, vararg tasks: String): String =
        shared(fixture, tasks) { TestKitHarness.build(prepare(fixture), *tasks) }.output

    // IC 系（ビルド → 編集 → 再ビルド）のように結果を共有しない場合の展開だけを行う
    protected fun prepare(fixture: String): Path = IcTestSupport.prepare(fixture, "$fixture-")

    private companion object {
        // 値を Lazy にして、ビルドの実行をマップの更新から切り離す（待つのは同じ組を引いたテストだけ）
        val results = ConcurrentHashMap<String, Lazy<BuildResult>>()

        fun shared(
            fixture: String,
            tasks: Array<out String>,
            build: () -> BuildResult,
        ): BuildResult =
            results.computeIfAbsent(fixture + "|" + tasks.joinToString(",")) { lazy(build) }.value
    }
}
