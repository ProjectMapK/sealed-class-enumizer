package io.github.projectmapk.gradle

import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticAt
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

// IC 回帰マトリクスのうち、階層の構成や周辺を変える編集（docs/test/ケース06-ビルド動態.md
// BLD-19/20/22/23/26/27・BLD-47）: label 衝突の導入と解消・中間 sealed の挿入と除去・無関係ファイルの編集・
// @Enumize の付与と除去・末端の移設・基底の可視性・階層外クラスの final 化。
// 末端と基底そのものの編集ケース（#1〜#6）は IcRegressionTest が担う
class IcHierarchyEditTest {
    // BASELINE_OUT の一部の行だけを差し替えた期待値を組む（行の並びは固定）
    private fun expectedOut(vararg overrides: Pair<String, String>): List<String> =
        IcBasicFixture.BASELINE_OUT.map { line ->
            overrides.firstOrNull { line.startsWith(it.first) }?.second ?: line
        }

    // docs/test/ケース06-ビルド動態.md BLD-19: #8 label 衝突の 2 形（編集導入 + 別ファイル追加）で
    // LABEL_CLASH が発火し、解消で clean バイト一致まで復帰する
    @Test
    fun case8LabelClashIntroductionAndResolution() {
        val dir = IcTestSupport.prepare(IcBasicFixture.NAME, "ic8-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, "runMain"))
        assertEquals(IcBasicFixture.BASELINE_OUT, baseline)
        val digests0 = IcTestSupport.classDigests(dir)

        // 形 1: 既存ファイルへの編集導入（Outer 内へ単純名 Foo の末端を追記）
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.OUTER_FILE,
            "    data object Leaf : SI",
            "    data object Leaf : SI\n\n    data object Foo : SI",
        )
        val clash = TestKitHarness.buildAndFail(dir, "compileKotlin")
        assertTrue(
            "Duplicated label" in clash.output && "'Foo'" in clash.output,
            "編集導入による ENUMIZE_LABEL_CLASH の発火:\n${clash.output}",
        )
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.OUTER_FILE,
            "    data object Leaf : SI\n\n    data object Foo : SI",
            "    data object Leaf : SI",
        )
        assertEquals(baseline, IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")))

        // 形 2: 新規ファイル追加（報告先 = 当該ラウンドの当事者）
        TestKitHarness.writeFile(
            dir,
            IcBasicFixture.DUP_FILE,
            "package io.github.projectmapk.icfix\n\n// #8 ファイル追加形の同名末端（docs/test/ケース06-ビルド動態.md BLD-19）\nclass DupHost {\n    data object Foo : SI\n}\n",
        )
        val clash2 = TestKitHarness.buildAndFail(dir, "compileKotlin")
        assertTrue(
            "Duplicated label" in clash2.output && "'Foo'" in clash2.output,
            "ファイル追加による ENUMIZE_LABEL_CLASH の発火:\n${clash2.output}",
        )
        TestKitHarness.deleteFile(dir, IcBasicFixture.DUP_FILE)
        assertEquals(baseline, IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")))
        assertEquals(digests0, IcTestSupport.classDigests(dir))
    }

    // docs/test/ケース06-ビルド動態.md BLD-20: #9 中間 sealed 挿入 + 末端付け替えで入れ子展開順へ
    // 並び再計算・除去で復帰バイト一致
    @Test
    fun case9IntermediateSealedInsertionAndRemoval() {
        val dir = IcTestSupport.prepare(IcBasicFixture.NAME, "ic9-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, "runMain"))
        assertEquals(IcBasicFixture.BASELINE_OUT, baseline)
        val siGenerated0 = IcTestSupport.classDigests(dir).filterKeys(IcBasicFixture::isSiGenerated)

        TestKitHarness.writeFile(
            dir,
            IcBasicFixture.MID_FILE,
            "package io.github.projectmapk.icfix\n\n// 編集ケース #9 で挿入される中間 sealed（docs/test/ケース06-ビルド動態.md BLD-20）\nsealed interface Mid : SI\n",
        )
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.BAR_FILE,
            "data object Bar : SI",
            "data object Bar : Mid",
        )
        assertEquals(
            expectedOut("ENTRIES=" to "ENTRIES=Foo,Bar,Leaf"),
            IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")),
        )

        TestKitHarness.deleteFile(dir, IcBasicFixture.MID_FILE)
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.BAR_FILE,
            "data object Bar : Mid",
            "data object Bar : SI",
        )
        assertEquals(baseline, IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")))
        assertEquals(
            siGenerated0,
            IcTestSupport.classDigests(dir).filterKeys(IcBasicFixture::isSiGenerated),
        )
    }

    // docs/test/ケース06-ビルド動態.md BLD-22: #10 無関係ファイルの編集は階層（SI / TI / NB）を
    // dirty にしない（P3 の dirty 税なし = V7）
    @Test
    fun case10UnrelatedEditDoesNotDirtyHierarchies() {
        val dir = IcTestSupport.prepare(IcBasicFixture.NAME, "ic10-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, "runMain"))
        assertEquals(IcBasicFixture.BASELINE_OUT, baseline)
        val times0 = IcTestSupport.classTimes(dir)

        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.UNRELATED_FILE,
            "fun unrelatedHelper(): Int = 41",
            "fun unrelatedHelper(): Int = 42",
        )
        assertEquals(baseline, IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")))
        val changed = IcTestSupport.changedKeys(times0, IcTestSupport.classTimes(dir))
        assertTrue(
            "${IcBasicFixture.CLASS_PREFIX}/UnrelatedKt.class" in changed,
            "編集ファイルの出力は書かれる: $changed",
        )
        assertTrue(changed.none(IcBasicFixture::isHierarchyOutput), "階層出力は再生成されないこと: $changed")
        assertTrue(changed.none(IcBasicFixture::isTiOutput), "TI 出力は再生成されないこと: $changed")
        assertTrue(changed.none(IcBasicFixture::isNbGenerated), "NB 生成物は再生成されないこと: $changed")
    }

    // docs/test/ケース06-ビルド動態.md BLD-23: @Enumize 除去で stale 掃除・再付与 + 参照復元で
    // clean バイト一致
    @Test
    fun enumizeToggleSweepsStaleAndRestoresBytes() {
        val dir = IcTestSupport.prepare(IcBasicFixture.NAME, "ic23t-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, "runMain"))
        assertEquals(IcBasicFixture.BASELINE_OUT, baseline)
        val digests0 = IcTestSupport.classDigests(dir)
        val originalUse = IcTestSupport.readFile(dir, IcBasicFixture.USE_FILE)
        val originalMain = IcTestSupport.readFile(dir, IcBasicFixture.MAIN_FILE)

        // 生成 API を参照しないスタブへ差し替え（除去ラウンドを成功ビルドとして観測するため）
        TestKitHarness.writeFile(
            dir,
            IcBasicFixture.USE_FILE,
            "package io.github.projectmapk.icfix\n\n// 一時スタブ（@Enumize 除去ラウンド用: 生成 API を参照しない）\nfun describe(value: SI): String = value.toString()\n",
        )
        TestKitHarness.writeFile(
            dir,
            IcBasicFixture.MAIN_FILE,
            "package io.github.projectmapk.icfix\n\n// 一時スタブ（@Enumize 除去ラウンド用）\nfun main() {\n    println(\"OUT:TI_ENTRIES=\" + TI.Enumish.entries.joinToString(\",\") { it.label })\n}\n",
        )
        TestKitHarness.build(dir, "compileKotlin")
        assertTrue(
            IcTestSupport.classDigests(dir).keys.any(IcBasicFixture::isSiGenerated),
            "除去前は生成物が存在",
        )

        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.SI_FILE,
            "@Enumize\nsealed interface SI",
            "sealed interface SI",
        )
        TestKitHarness.build(dir, "compileKotlin")
        val sweptKeys = IcTestSupport.classDigests(dir).keys
        assertTrue(
            sweptKeys.none(IcBasicFixture::isSiGenerated),
            "SI\$Enumish* の stale 掃除: $sweptKeys",
        )
        assertTrue(
            "${IcBasicFixture.CLASS_PREFIX}/Foo\$Companion.class" !in sweptKeys,
            "自動生成 companion の掃除",
        )

        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.SI_FILE,
            "sealed interface SI",
            "@Enumize\nsealed interface SI",
        )
        TestKitHarness.writeFile(dir, IcBasicFixture.USE_FILE, originalUse)
        TestKitHarness.writeFile(dir, IcBasicFixture.MAIN_FILE, originalMain)
        assertEquals(baseline, IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")))
        assertEquals(digests0, IcTestSupport.classDigests(dir))
    }

    // docs/test/ケース06-ビルド動態.md BLD-26: 末端をトップレベル → 基底本体内へ移設すると
    // entries の並びだけが変わり label / valueOf は不変
    @Test
    fun leafMoveIntoBaseBodyReordersEntriesKeepsLabel() {
        val dir = IcTestSupport.prepare(IcBasicFixture.NAME, "ic26-")
        assertEquals(
            IcBasicFixture.BASELINE_OUT,
            IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")),
        )

        TestKitHarness.deleteFile(dir, IcBasicFixture.BAR_FILE)
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.SI_FILE,
            "sealed interface SI",
            "sealed interface SI {\n    data object Bar : SI\n}",
        )
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.MAIN_FILE,
            "describe(Bar)",
            "describe(SI.Bar)",
        )
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.USE_FILE,
            "    Bar -> \"bar\"",
            "    SI.Bar -> \"bar\"",
        )
        // FQN が p.Bar → p.SI.Bar へ変わり並びが再配置（Foo < Outer.Leaf < SI.Bar）
        assertEquals(
            expectedOut("ENTRIES=" to "ENTRIES=Foo,Leaf,Bar"),
            IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")),
        )
    }

    // docs/test/ケース06-ビルド動態.md BLD-27: 基底可視性の変更（公開面追随込み）で
    // OUT・順序・末端側生成物バイトとも不変
    @Test
    fun baseVisibilityEditKeepsOrderAndOutputs() {
        val dir = IcTestSupport.prepare(IcBasicFixture.NAME, "ic27-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, "runMain"))
        assertEquals(IcBasicFixture.BASELINE_OUT, baseline)
        val digests0 = IcTestSupport.classDigests(dir)

        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.SI_FILE,
            "sealed interface SI",
            "internal sealed interface SI",
        )
        // 基底 internal 化に伴う公開面の追随（public 関数のシグネチャに internal 型を出さない）
        TestKitHarness.replaceInFile(
            dir,
            IcBasicFixture.USE_FILE,
            "fun describe(value: SI)",
            "internal fun describe(value: SI)",
        )
        val second = TestKitHarness.build(dir, "runMain")

        assertEquals(baseline, IcTestSupport.outLines(second))
        val digests1 = IcTestSupport.classDigests(dir)
        val leafKeys = { key: String ->
            key.startsWith("${IcBasicFixture.CLASS_PREFIX}/Foo") ||
                key.startsWith("${IcBasicFixture.CLASS_PREFIX}/Bar") ||
                key.startsWith("${IcBasicFixture.CLASS_PREFIX}/Outer")
        }
        assertEquals(digests0.filterKeys(leafKeys), digests1.filterKeys(leafKeys))
    }

    // docs/test/ケース06-ビルド動態.md BLD-47: 階層外クラスの label open⇄final 編集トグルで
    // 末端側の ENUMIZE_MEMBER_CONFLICT が発火・解除され、発火側は clean と失敗パリティ一致する
    @Test
    fun finalMemberToggleMatchesCleanFailureParity() {
        val dir = IcTestSupport.prepare("ic-member-conflict", "icmc-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, "runMain"))
        assertEquals(listOf("LABEL=McLeaf", "ENTRIES=McLeaf"), baseline)
        val digests0 = IcTestSupport.classDigests(dir)

        // final 化 → 親クラス単独編集のラウンドでも末端の MC 発火が clean と一致する
        val outFile = "src/main/kotlin/io/github/projectmapk/icmc/McOut.kt"
        TestKitHarness.replaceInFile(dir, outFile, "open val label", "val label")
        val incremental = TestKitHarness.buildAndFail(dir, "compileKotlin")
        assertDiagnosticAt(
            incremental.output,
            "McLeaf.kt",
            4,
            DiagFragments.MEMBER_CONFLICT,
            "label",
        )
        val cleanDir = IcTestSupport.prepare("ic-member-conflict", "icmcc-")
        TestKitHarness.replaceInFile(cleanDir, outFile, "open val label", "val label")
        val clean = TestKitHarness.buildAndFail(cleanDir, "compileKotlin")
        assertDiagnosticAt(clean.output, "McLeaf.kt", 4, DiagFragments.MEMBER_CONFLICT, "label")

        // 復元 → 基準出力・全生成物バイト一致まで復帰
        TestKitHarness.replaceInFile(dir, outFile, "val label", "open val label")
        assertEquals(baseline, IcTestSupport.outLines(TestKitHarness.build(dir, "runMain")))
        assertEquals(digests0, IcTestSupport.classDigests(dir))
    }
}
