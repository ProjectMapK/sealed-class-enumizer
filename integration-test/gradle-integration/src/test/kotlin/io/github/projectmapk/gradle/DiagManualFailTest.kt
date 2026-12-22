package io.github.projectmapk.gradle

import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticAt
import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticInFile
import io.github.projectmapk.gradle.DiagAsserts.assertFragmentAbsentAt
import io.github.projectmapk.gradle.DiagAsserts.assertNoDiagnosticAt
import kotlin.test.Test

// 単一モジュールの発火系のうち、手動宣言との干渉（メンバー衝突・手動 supertype・予約名・手動実装）と
// エラー時挙動・不存在（docs/test/ケース04-診断.md §6〜§10）。
// DiagSingleFailTest と同じ diag-fail フィクスチャの 1 buildAndFail を共有し、file:line 照合の行は
// その配置に対する実測値である。DIA-71 のみ diag-test-source フィクスチャの追加ビルド
// （compileTestKotlin）を使う
class DiagManualFailTest : DiagTestBase() {
    private fun fail(): String = failOutput("diag-fail", "compileKotlin")

    // docs/test/ケース04-診断.md DIA-40: 末端 object の label / enumizedClass / asEnumish 手動宣言で
    // 各 MC + メンバー名（末端 object は kind 自身のため ES 警告は不発）
    @Test
    fun manualMembersOnLeafObjectConflict() {
        val output = fail()
        assertDiagnosticAt(output, "Mc1Si.kt", 13, DiagFragments.MEMBER_CONFLICT, "label")
        assertDiagnosticAt(output, "Mc1Si.kt", 15, DiagFragments.MEMBER_CONFLICT, "enumizedClass")
        assertDiagnosticAt(output, "Mc1Si.kt", 17, DiagFragments.MEMBER_CONFLICT, "asEnumish")
        assertFragmentAbsentAt(output, "Mc1Si.kt", DiagFragments.EXTENSION_SHADOWED)
    }

    // docs/test/ケース04-診断.md DIA-40: 判定は callable 名単位（関数形 label・ctor プロパティ
    // val asEnumish・引数付き過負荷の宣言種別交差でも MC）
    @Test
    fun memberKindCrossDeclarationsAlsoConflict() {
        val output = fail()
        assertDiagnosticAt(output, "MemberConflict.kt", 16, DiagFragments.MEMBER_CONFLICT, "label")
        assertDiagnosticAt(
            output,
            "MemberConflict.kt",
            19,
            DiagFragments.MEMBER_CONFLICT,
            "asEnumish",
        )
        assertDiagnosticAt(
            output,
            "MemberConflict.kt",
            24,
            DiagFragments.MEMBER_CONFLICT,
            "asEnumish",
        )
    }

    // docs/test/ケース04-診断.md DIA-41: 手動 kind companion（既定名・enum companion）の手動宣言で MC
    @Test
    fun manualMembersOnKindCompanionConflict() {
        val output = fail()
        assertDiagnosticAt(output, "MemberConflict.kt", 34, DiagFragments.MEMBER_CONFLICT, "label")
        assertDiagnosticAt(
            output,
            "MemberConflict.kt",
            36,
            DiagFragments.MEMBER_CONFLICT,
            "enumizedClass",
        )
        assertDiagnosticAt(output, "MemberConflict.kt", 50, DiagFragments.MEMBER_CONFLICT, "label")
    }

    // docs/test/ケース04-診断.md DIA-42: 末端 class / interface の asEnumish 手動宣言で MC
    @Test
    fun manualAsEnumishOnLeafClassConflicts() {
        val output = fail()
        listOf(63, 69).forEach { line ->
            assertDiagnosticAt(
                output,
                "MemberConflict.kt",
                line,
                DiagFragments.MEMBER_CONFLICT,
                "asEnumish",
            )
        }
    }

    // docs/test/ケース04-診断.md DIA-43: 階層外 interface からの同名具象 default 継承で MC
    // （label・asEnumish・enumizedClass 継承具象の変種）
    @Test
    fun inheritedDefaultMemberConflicts() {
        val output = fail()
        assertDiagnosticAt(output, "MemberConflict.kt", 84, DiagFragments.MEMBER_CONFLICT, "label")
        assertDiagnosticAt(
            output,
            "MemberConflict.kt",
            96,
            DiagFragments.MEMBER_CONFLICT,
            "asEnumish",
        )
        assertDiagnosticAt(
            output,
            "MemberConflict.kt",
            107,
            DiagFragments.MEMBER_CONFLICT,
            "enumizedClass",
        )
    }

    // docs/test/ケース04-診断.md DIA-70: クラス supertype の final 具象継承で MC — 階層外の直接継承・
    // 中間クラス介在・引数なし関数 asEnumish・階層内 sealed class 基底の ctor プロパティ・
    // 手動 kind companion（報告位置 = companion 宣言）
    @Test
    fun inheritedFinalClassMembersConflict() {
        val output = fail()
        listOf(21, 24, 44, 28).forEach { line ->
            assertDiagnosticAt(
                output,
                "FinalMemberInherited.kt",
                line,
                DiagFragments.MEMBER_CONFLICT,
                "label",
            )
        }
        assertDiagnosticAt(
            output,
            "FinalMemberInherited.kt",
            36,
            DiagFragments.MEMBER_CONFLICT,
            "asEnumish",
        )
    }

    // docs/test/ケース04-診断.md DIA-62: toString 抽象再宣言は言語 abstract 未実装のみ・MC 不在
    @Test
    fun abstractToStringRedeclarationFailsInLanguage() {
        val output = fail()
        assertDiagnosticInFile(
            output,
            "AbstractToString.kt",
            DiagFragments.LANG_ABSTRACT_MEMBER_NOT_IMPLEMENTED,
        )
        assertFragmentAbsentAt(output, "AbstractToString.kt", DiagFragments.MEMBER_CONFLICT)
    }

    // docs/test/ケース04-診断.md DIA-46: 基底の Enumized<別型> 直接継承で MSM（報告位置 = supertype ref）
    @Test
    fun directEnumizedMismatchIsReported() {
        assertDiagnosticAt(
            fail(),
            "ManualSupertypeMismatch.kt",
            17,
            DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
            "MsWrong",
        )
    }

    // docs/test/ケース04-診断.md DIA-47: 間接継承の不一致を実引数で報告する
    @Test
    fun indirectEnumizedMismatchIsReported() {
        val output = fail()
        listOf(25, 104).forEach { line ->
            assertDiagnosticAt(
                output,
                "ManualSupertypeMismatch.kt",
                line,
                DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
                "MsWrong",
            )
        }
    }

    // docs/test/ケース04-診断.md DIA-48: 階層メンバー（末端）の Enumized<別型> でも MSM
    @Test
    fun leafSideEnumizedMismatchIsReported() {
        assertDiagnosticAt(
            fail(),
            "ManualSupertypeMismatch.kt",
            35,
            DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
        )
    }

    // docs/test/ケース04-診断.md DIA-49: E-1 適格 K も非適格 K 6 亜種も v1 は一律 MSM
    // （非 Enumish サブタイプ形のみ言語の境界違反が併発するため発火の事実だけを固定する）
    @Test
    fun customKindMismatchesInV1() {
        val output = fail()
        listOf(45, 53, 61, 70, 78, 88).forEach { line ->
            assertDiagnosticAt(
                output,
                "ManualSupertypeMismatch.kt",
                line,
                DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
            )
        }
        assertDiagnosticAt(output, "ManualSupertypeMismatch.kt", 97, "e: ")
    }

    // docs/test/ケース04-診断.md DIA-50: 他階層 Enumish の Enumized 直接実装は MSM であって MH でない
    @Test
    fun crossHierarchyEnumizedIsMismatchNotMultipleHierarchies() {
        val output = fail()
        assertDiagnosticAt(output, "TfCross.kt", 20, DiagFragments.MANUAL_SUPERTYPE_MISMATCH)
        assertFragmentAbsentAt(output, "TfCross.kt", DiagFragments.MULTIPLE_HIERARCHIES)
    }

    // docs/test/ケース04-診断.md DIA-53: projection / nullable 型引数は言語が先回りし MSM 不到達
    @Test
    fun projectionAndNullableArgumentsFailInLanguage() {
        val output = fail()
        assertDiagnosticInFile(
            output,
            "TypeArgumentBounds.kt",
            DiagFragments.LANG_PROJECTION_IN_ARGUMENT,
        )
        assertDiagnosticInFile(
            output,
            "TypeArgumentBounds.kt",
            DiagFragments.LANG_UPPER_BOUND_VIOLATED,
        )
        assertFragmentAbsentAt(
            output,
            "TypeArgumentBounds.kt",
            DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
        )
    }

    // docs/test/ケース04-診断.md DIA-54: typealias を含む既存のネスト分類子 Enumish で RNC
    @Test
    fun existingNestedEnumishClashes() {
        val output = fail()
        val file = "ReservedNameClash.kt"
        listOf(10, 15, 20, 25, 30).forEach { line ->
            assertDiagnosticAt(output, file, line, DiagFragments.RESERVED_NAME_CLASH)
        }
        // 分類子の重複生成と、基底・末端への誤注入による二次診断がないことも確かめる
        assertFragmentAbsentAt(output, file, DiagFragments.LANG_CONFLICTING_DECLARATIONS)
        assertFragmentAbsentAt(output, file, DiagFragments.MANUAL_SUPERTYPE_MISMATCH)
        for (line in 33..35) assertNoDiagnosticAt(output, file, line)
    }

    // docs/test/ケース04-診断.md DIA-56: 階層外の生成 Enumish 直接実装（object・class + Enumized 併記・
    // 中間 companion 形・同一 module 別 pkg 形 = 言語 sealed 制約併発）で MIOH
    @Test
    fun outsideManualImplementationIsReported() {
        val output = fail()
        assertDiagnosticAt(
            output,
            "ManualImplOutsideHierarchy.kt",
            17,
            DiagFragments.MANUAL_IMPL_OUTSIDE_HIERARCHY,
            "MiSi",
        )
        assertDiagnosticAt(
            output,
            "ManualImplOutsideHierarchy.kt",
            24,
            DiagFragments.MANUAL_IMPL_OUTSIDE_HIERARCHY,
        )
        assertDiagnosticAt(
            output,
            "ManualImplOutsideHierarchy.kt",
            34,
            DiagFragments.MANUAL_IMPL_OUTSIDE_HIERARCHY,
        )
        assertDiagnosticAt(output, "AlienPkg.kt", 7, DiagFragments.MANUAL_IMPL_OUTSIDE_HIERARCHY)
        assertDiagnosticInFile(output, "AlienPkg.kt", "e: ", "package")
    }

    // docs/test/ケース04-診断.md DIA-60: MC / MSM 発火時も形状生成は継続し隣接参照は未解決にならない
    @Test
    fun conflictingDeclarationsKeepShapeGeneration() {
        assertFragmentAbsentAt(fail(), "ShapeProbe.kt", "e: ")
    }

    // docs/test/ケース04-診断.md DIA-61: reified ヘルパは v1 に存在せず未解決参照になる
    @Test
    fun reifiedHelpersDoNotExist() {
        val output = fail()
        assertDiagnosticInFile(output, "Reified.kt", "enumishEntries")
        assertDiagnosticInFile(output, "Reified.kt", "enumishValueOf")
        assertDiagnosticInFile(output, "Reified.kt", "enumishValueOfOrNull")
    }

    // docs/test/ケース04-診断.md DIA-64: sealed class 基底の非 class 末端種別は言語エラーへ委譲
    @Test
    fun sealedClassBaseRejectsNonClassLeafShapes() {
        val output = fail()
        // value / enum / interface / annotation の 4 宣言が同居するため行で分解する
        listOf(26, 17, 22, 14).forEach { line ->
            assertDiagnosticAt(output, "SealedClassLeafKinds.kt", line, "e: ")
        }
    }

    // docs/test/ケース04-診断.md DIA-65: 別パッケージ末端は sealed の同一パッケージ制約（言語）へ委譲
    @Test
    fun differentPackageLeafFailsWithSealedRule() {
        val output = fail()
        assertDiagnosticInFile(output, "FarLeaf.kt", "e: ", "package")
        assertFragmentAbsentAt(output, "FarLeaf.kt", DiagFragments.MANUAL_IMPL_OUTSIDE_HIERARCHY)
    }

    // docs/test/ケース04-診断.md DIA-71: main 基底 × test 末端は sealed の同一モジュール
    // （コンパイル単位）制約の言語エラーへ委譲・プラグイン診断は不在
    @Test
    fun testCompilationLeafFailsWithSealedRule() {
        val output = failOutput("diag-test-source", "compileTestKotlin")
        assertDiagnosticInFile(output, "TsLeaf.kt", "e: ")
        assertFragmentAbsentAt(output, "TsLeaf.kt", DiagFragments.NESTED_IN_HIERARCHY)
        assertFragmentAbsentAt(output, "TsLeaf.kt", DiagFragments.MANUAL_IMPL_OUTSIDE_HIERARCHY)
    }
}
