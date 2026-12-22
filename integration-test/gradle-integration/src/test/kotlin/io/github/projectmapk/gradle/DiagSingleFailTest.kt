package io.github.projectmapk.gradle

import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticAt
import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticInFile
import io.github.projectmapk.gradle.DiagAsserts.assertFragmentAbsentAt
import kotlin.test.Test

// 単一モジュールの発火系・言語委譲を diag-fail フィクスチャの 1 buildAndFail で全件検証する
// （docs/test/ケース04-診断.md の DIA 発火ケース群・docs/test/フィクスチャ構成.md §3）。
// 本クラスは階層の形に対する診断（付与対象・階層構造・可視性・companion・label = 同 §1〜§5）を担い、
// 手動宣言との干渉とエラー時挙動（同 §6〜§10）は DiagManualFailTest が同じビルド結果で担う。
// フィクスチャは 1 ファイル = 1 診断ケースであり、file:line 照合の行はその配置に対する実測値である。
// 同一ファイルへ複数宣言が同居するケースでは、言語診断も宣言単位の分解能を保つため行照合を用いる
class DiagSingleFailTest : DiagTestBase() {
    private fun fail(): String = failOutput("diag-fail", "compileKotlin")

    // docs/test/ケース04-診断.md DIA-01: K1 負値の全種別で NOT_SEALED が各宣言位置に発火する
    @Test
    fun notSealedFiresForEveryClassifierKind() {
        val output = fail()
        // 非 object 宣言はアノテーション行・object 宣言は object キーワード行に報告される
        listOf(8, 11, 15, 18, 20, 23, 27, 30, 34, 38, 41, 48).forEach { line ->
            assertDiagnosticAt(output, "NotSealed.kt", line, DiagFragments.NOT_SEALED)
        }
    }

    // docs/test/ケース04-診断.md DIA-02: 非 sealed 末端への付与は NS と NESTED が併発する
    @Test
    fun annotatedNonSealedLeafReportsBoth() {
        val output = fail()
        assertDiagnosticAt(output, "NsNested.kt", 8, DiagFragments.NOT_SEALED)
        assertDiagnosticAt(output, "NsNested.kt", 8, DiagFragments.NESTED_IN_HIERARCHY)
    }

    // docs/test/ケース04-診断.md DIA-03: sealed fun interface は言語 unsupported へ合流・NS 不在
    @Test
    fun sealedFunInterfaceMergesIntoLanguageError() {
        val output = fail()
        assertDiagnosticAt(output, "SealedFun.kt", 7, DiagFragments.LANG_SEALED_FUN_INTERFACE)
        assertFragmentAbsentAt(output, "SealedFun.kt", DiagFragments.NOT_SEALED)
    }

    // docs/test/ケース04-診断.md DIA-04: 非クラス対象への付与は言語 WRONG_ANNOTATION_TARGET のみ
    @Test
    fun wrongTargetsFailWithLanguageErrorOnly() {
        val output = fail()
        listOf(6, 9, 12).forEach { line ->
            assertDiagnosticAt(
                output,
                "NsTargets.kt",
                line,
                DiagFragments.LANG_WRONG_ANNOTATION_TARGET,
            )
        }
        assertFragmentAbsentAt(output, "NsTargets.kt", DiagFragments.NOT_SEALED)
    }

    // docs/test/ケース04-診断.md DIA-13: 兄弟 2 基底の交差で MH + 基底 FQN 2 件
    @Test
    fun siblingHierarchyCrossingIsReported() {
        assertDiagnosticAt(
            fail(),
            "MultipleHierarchies.kt",
            19,
            DiagFragments.MULTIPLE_HIERARCHIES,
            "MultA",
            "MultB",
        )
    }

    // docs/test/ケース04-診断.md DIA-14: 中間 sealed の交差は中間と末端の双方の宣言へ報告される
    @Test
    fun intermediateHierarchyCrossingReportsBothParticipants() {
        val output = fail()
        assertDiagnosticAt(output, "MultipleHierarchies.kt", 22, DiagFragments.MULTIPLE_HIERARCHIES)
        assertDiagnosticAt(output, "MultipleHierarchies.kt", 25, DiagFragments.MULTIPLE_HIERARCHIES)
    }

    // docs/test/ケース04-診断.md DIA-15: 階層メンバー（末端・中間）自身への @Enumize は NESTED。
    // 自己の @Enumize が生成する supertype と外側基底の生成 supertype の食い違いで MSM が併発する
    @Test
    fun enumizeOnHierarchyMemberIsNested() {
        val output = fail()
        assertDiagnosticAt(
            output,
            "NestedInHierarchy.kt",
            11,
            DiagFragments.NESTED_IN_HIERARCHY,
            "MultNested",
        )
        assertDiagnosticAt(output, "NestedInHierarchy.kt", 18, DiagFragments.NESTED_IN_HIERARCHY)
        assertDiagnosticAt(
            output,
            "NestedInHierarchy.kt",
            11,
            DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
        )
    }

    // docs/test/ケース04-診断.md DIA-15: @Enumize 付き中間の配下末端には MH（上向き探索は 2 基底へ到達）
    @Test
    fun leafBelowAnnotatedIntermediateReportsMultipleHierarchies() {
        assertDiagnosticAt(fail(), "NestedInHierarchy.kt", 20, DiagFragments.MULTIPLE_HIERARCHIES)
    }

    // docs/test/ケース04-診断.md DIA-17: 末端サブタイプ + 基底直接実装形・2 末端 interface 実装形の AK
    @Test
    fun doubleLeafMembershipIsAmbiguous() {
        val output = fail()
        assertDiagnosticAt(output, "AmbiguousKind.kt", 14, DiagFragments.AMBIGUOUS_KIND, "AmbA")
        assertDiagnosticAt(
            output,
            "AmbiguousKind.kt",
            24,
            DiagFragments.AMBIGUOUS_KIND,
            "LeafA",
            "LeafB",
        )
    }

    // docs/test/ケース04-診断.md DIA-23: inner 末端は IL 単独（手動メンバー併置でも後続検査スキップ）
    @Test
    fun innerLeafIsReportedAlone() {
        val output = fail()
        assertDiagnosticAt(output, "InnerLeaf.kt", 12, DiagFragments.INNER_LEAF)
        assertFragmentAbsentAt(output, "InnerLeaf.kt", DiagFragments.MEMBER_CONFLICT)
        assertFragmentAbsentAt(output, "InnerLeaf.kt", DiagFragments.KIND_TYPE_NOT_DENOTABLE)
    }

    // docs/test/ケース04-診断.md DIA-25: 規則 3（広い末端 + internal / private companion）で KTD
    @Test
    fun widerLeafWithNarrowCompanionIsNotDenotable() {
        val output = fail()
        assertDiagnosticAt(
            output,
            "KindTypeNotDenotable.kt",
            11,
            DiagFragments.KIND_TYPE_NOT_DENOTABLE,
            "KtdLeaf",
        )
        assertDiagnosticAt(
            output,
            "KindTypeNotDenotable.kt",
            19,
            DiagFragments.KIND_TYPE_NOT_DENOTABLE,
        )
    }

    // docs/test/ケース04-診断.md DIA-27: sealed class 階層の広い末端は言語 EXPOSED_SUPER_CLASS・KTD 不在
    @Test
    fun sealedClassWiderLeafFailsWithExposureErrorOnly() {
        val output = fail()
        assertDiagnosticAt(
            output,
            "ExposedSuperClass.kt",
            10,
            DiagFragments.LANG_EXPOSED_SUPER_CLASS,
        )
        assertFragmentAbsentAt(
            output,
            "ExposedSuperClass.kt",
            DiagFragments.KIND_TYPE_NOT_DENOTABLE,
        )
    }

    // docs/test/ケース04-診断.md DIA-28: 可視性スコープ違反と else 必須の位置依存 2 変種は言語エラーのみ
    @Test
    fun visibilityScopeViolationsFailWithoutPluginDiagnostics() {
        val output = fail()
        assertDiagnosticInFile(output, "ScopePrivUse.kt", "e: ")
        // private / protected ネスト基底への外側スコープからの参照（同居 2 宣言を行で分解する）
        assertDiagnosticAt(output, "VisibilityScope.kt", 20, "e: ")
        assertDiagnosticAt(output, "VisibilityScope.kt", 31, "e: ")
        assertDiagnosticAt(output, "ElseRequired.kt", 17, DiagFragments.LANG_WHEN_NOT_EXHAUSTIVE)
        assertDiagnosticAt(output, "ElseRequired.kt", 29, DiagFragments.LANG_WHEN_NOT_EXHAUSTIVE)
    }

    // docs/test/ケース04-診断.md DIA-63: 生成物 internal 化不成立と規則 2 フォールバックの言語根拠
    @Test
    fun languageFactsBehindVisibilityRules() {
        val output = fail()
        assertDiagnosticInFile(
            output,
            "LanguageRuleBasis.kt",
            DiagFragments.LANG_CANNOT_WEAKEN_ACCESS,
        )
        assertDiagnosticInFile(
            output,
            "LanguageRuleBasis.kt",
            DiagFragments.LANG_EXPOSED_RETURN_TYPE,
        )
    }

    // docs/test/ケース04-診断.md DIA-29: companion 末端兼務は階層不問で CLC（報告位置 = companion）
    @Test
    fun companionAsLeafConflictsRegardlessOfHierarchy() {
        val output = fail()
        listOf(13, 21, 34).forEach { line ->
            assertDiagnosticAt(
                output,
                "CompanionLeafConflict.kt",
                line,
                DiagFragments.COMPANION_LEAF_CONFLICT,
            )
        }
    }

    // docs/test/ケース04-診断.md DIA-33: 手動 companion の生成対象メンバー省略は生成が充足しエラー無し
    @Test
    fun omittedManualMembersAreFilledByGeneration() {
        assertFragmentAbsentAt(fail(), "OmitSi.kt", "e: ")
    }

    // docs/test/ケース04-診断.md DIA-34: 同一単純名の末端（enum 含む）は両当事者へ LC + 相手 FQN・
    // 相互非抑止・参照不能末端は無診断のまま同居する
    @Test
    fun sameLabelLeavesClashOnBothParticipants() {
        val output = fail()
        assertDiagnosticAt(output, "LabelClash.kt", 15, DiagFragments.LABEL_CLASH, "LcOuter2")
        assertDiagnosticAt(output, "LabelClash.kt", 19, DiagFragments.LABEL_CLASH, "LcOuter1")
        assertDiagnosticAt(output, "LabelClash.kt", 40, DiagFragments.LABEL_CLASH, "Lc3Outer")
        assertDiagnosticAt(output, "LabelClash.kt", 44, DiagFragments.LABEL_CLASH)
        assertDiagnosticAt(output, "LabelClash.kt", 53, DiagFragments.LABEL_CLASH, "Lc4B")
        assertDiagnosticAt(output, "LabelClash.kt", 57, DiagFragments.LABEL_CLASH, "Lc4A")
        assertFragmentAbsentAt(output, "Lc4Priv.kt", "e: ")
    }

    // docs/test/ケース04-診断.md DIA-34: 3 末端同名では相手 FQN が列挙される引数形
    @Test
    fun tripleLabelClashListsAllPeers() {
        val output = fail()
        assertDiagnosticAt(output, "LabelClash.kt", 66, DiagFragments.LABEL_CLASH, "Lc5B", "Lc5C")
        assertDiagnosticAt(output, "LabelClash.kt", 70, DiagFragments.LABEL_CLASH, "Lc5A", "Lc5C")
        assertDiagnosticAt(output, "LabelClash.kt", 74, DiagFragments.LABEL_CLASH, "Lc5A", "Lc5B")
    }

    // docs/test/ケース04-診断.md DIA-35: companion 末端の宣言名 = label が他末端の単純名と衝突する
    @Test
    fun companionLeafDeclarationNameClashes() {
        val output = fail()
        assertDiagnosticAt(output, "LabelClash.kt", 29, DiagFragments.LABEL_CLASH, "Foo2")
        assertDiagnosticAt(output, "LabelClash.kt", 33, DiagFragments.LABEL_CLASH)
    }

    // docs/test/ケース04-診断.md DIA-72: @EnumishLabel の付与先が末端でない 4 形（基底・中間 sealed・
    // 末端 class の companion = kind・階層外クラス）で INVALID_LABEL が各付与位置に発火する
    @Test
    fun enumishLabelOnNonLeafIsInvalid() {
        val output = fail()
        listOf(12, 15, 20, 24).forEach { line ->
            assertDiagnosticAt(
                output,
                "LabelAnnotation.kt",
                line,
                DiagFragments.INVALID_LABEL_TARGET,
            )
        }
    }

    // docs/test/ケース04-診断.md DIA-73: 空白のみの明示 label は付与先が正当な末端でも INVALID_LABEL
    @Test
    fun blankEnumishLabelIsInvalid() {
        assertDiagnosticAt(fail(), "LabelAnnotation.kt", 30, DiagFragments.INVALID_LABEL_BLANK)
    }

    // docs/test/ケース04-診断.md DIA-74: ケース変換で初めて衝突する単純名は最終 label で判定され、
    // 両末端に LABEL_CLASH（変換後 label がメッセージに現れる）。labelCase を enum エントリの
    // import 別名で指定した形（LblEntryAlias.kt）でも参照先エントリの変換で判定される
    @Test
    fun conversionInducedLabelClashIsReported() {
        val output = fail()
        listOf(38, 40).forEach { line ->
            assertDiagnosticAt(
                output,
                "LabelAnnotation.kt",
                line,
                DiagFragments.LABEL_CLASH,
                "FOO_BAR",
            )
        }
        listOf(12, 14).forEach { line ->
            assertDiagnosticAt(
                output,
                "LblEntryAlias.kt",
                line,
                DiagFragments.LABEL_CLASH,
                "FOO_BAR",
            )
        }
    }

    // docs/test/ケース04-診断.md DIA-75: 明示 label と他末端の既定 label の衝突も両末端に LABEL_CLASH
    @Test
    fun aliasVersusDefaultLabelClashIsReported() {
        val output = fail()
        listOf(47, 49).forEach { line ->
            assertDiagnosticAt(
                output,
                "LabelAnnotation.kt",
                line,
                DiagFragments.LABEL_CLASH,
                "First",
            )
        }
    }
}
