package io.github.projectmapk.gradle

import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.createDirectories
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.moveTo
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import org.gradle.testkit.runner.BuildResult

// TestKit テスト群の共通観測ヘルパ（docs/test/フィクスチャ構成.md §4 の検証手段のうち、
// 実行時 OUT: 行・生成物のバイト比較・出力タイムスタンプによる再コンパイル追跡。
// 診断の照合は DiagAsserts が持つ）。
// フィクスチャの展開と GradleRunner の起動は TestKitHarness が持ち、観測系は本オブジェクトへ集約する
object IcTestSupport {
    private const val CLASSES_DIR = "build/classes/kotlin/main"

    // relocated ビルドへ複製しないもの（ビルド出力とローカルキャッシュ）
    private val relocationExcluded = setOf("build", ".gradle", "build-cache", ".kotlin")

    // フィクスチャの展開先。@TempDir は Windows のデーモンロックで後始末に失敗しうるため、
    // モジュールの build 配下（clean で回収され、テスト開始時に作り直される場所）へ展開する。
    // 並行実行するフォークの作業ディレクトリに依存しないよう、絶対パスをテストタスクから注入する
    private val fixtureWorkRoot: Path =
        Path.of(TestKitHarness.requiredSystemProperty("enumizer.fixtureWorkRoot"))

    fun emptyDir(prefix: String): Path {
        val root = fixtureWorkRoot.createDirectories()
        return Files.createTempDirectory(root, prefix)
    }

    fun prepare(fixture: String, prefix: String): Path {
        val projectDir = emptyDir(prefix)
        TestKitHarness.prepareFixture(fixture, projectDir)
        return projectDir
    }

    // フィクスチャ内 Main が出力する OUT: 行を抽出する（実行時挙動の clean 比較用）
    fun outLines(result: BuildResult): List<String> =
        result.output
            .lineSequence()
            .filter { it.startsWith("OUT:") }
            .map { it.removePrefix("OUT:").trim() }
            .toList()

    // 生成 .class のバイト一致検証用ダイジェスト（キー = クラスディレクトリからの相対パス）
    fun classDigests(projectDir: Path, subProject: String = ""): Map<String, String> =
        walkClasses(projectDir, subProject) { it.sha256() }

    // 再コンパイル追跡用の最終更新時刻（値が変わったファイル = 出力が書き直された = 再コンパイル対象）
    fun classTimes(projectDir: Path, subProject: String = ""): Map<String, Long> =
        walkClasses(projectDir, subProject) { Files.getLastModifiedTime(it).toMillis() }

    // 任意の出力ディレクトリ配下のバイト一致検証用ダイジェスト（MPP の klib / metadata 出力など）
    fun outputDigests(projectDir: Path, relativePath: String): Map<String, String> =
        walkUnder(projectDir.resolve(relativePath)) { it.sha256() }

    // 任意の出力ディレクトリ配下のファイル内容（バイト列をそのまま文字列として読む。内容検査用）
    fun outputContents(projectDir: Path, relativePath: String): Map<String, String> =
        walkUnder(projectDir.resolve(relativePath)) { it.readText(Charsets.ISO_8859_1) }

    // 2 スナップショット間で値が変わった（または出現・消滅した）キーの集合
    fun <T> changedKeys(before: Map<String, T>, after: Map<String, T>): Set<String> =
        (before.keys + after.keys).filterTo(mutableSetOf()) { before[it] != after[it] }

    fun readFile(projectDir: Path, relativePath: String): String =
        projectDir.resolve(relativePath).readText()

    // ファイル改名・宣言移動（編集ケース #5）用: 内容そのままの移動
    fun moveFile(projectDir: Path, fromRelative: String, toRelative: String) {
        val target = projectDir.resolve(toRelative)
        target.parent.createDirectories()
        projectDir.resolve(fromRelative).moveTo(target)
    }

    // relocated ビルド用の複製。ビルド出力とローカルキャッシュは複製しない
    // gradle.properties の fixtureBuildCache は複製元のキャッシュを指したままにする
    fun copyForRelocation(source: Path, target: Path) {
        source
            .toFile()
            .walkTopDown()
            .onEnter { it.name !in relocationExcluded }
            .forEach { file ->
                val destination = target.resolve(file.toPath().relativeTo(source).toString())
                if (file.isDirectory) {
                    destination.createDirectories()
                } else {
                    Files.copy(file.toPath(), destination)
                }
            }
    }

    private fun <T> walkClasses(
        projectDir: Path,
        subProject: String,
        value: (Path) -> T,
    ): Map<String, T> = walkUnder(projectDir.resolve(subProject).resolve(CLASSES_DIR), value)

    private fun <T> walkUnder(root: Path, value: (Path) -> T): Map<String, T> {
        if (!root.isDirectory()) return emptyMap()
        return root.walk().associate {
            it.relativeTo(root).invariantSeparatorsPathString to value(it)
        }
    }

    private fun Path.sha256(): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(readBytes()))
}
