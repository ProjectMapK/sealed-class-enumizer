package io.github.projectmapk.gradle

import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticAnywhere
import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticAt
import io.github.projectmapk.gradle.DiagAsserts.assertDiagnosticInFile
import kotlin.test.Test

// typealias 表記の境界（docs/test/ケース04-診断.md DIA-59・DIA-77）
class TypealiasGateTest : DiagTestBase() {
    private fun fail() = failOutput("sweep-typealias-impl", "compileKotlin")

    // docs/test/ケース04-診断.md DIA-59: typealias 経由の階層内手動実装も inheritors に登載される
    // （手動実装枝を欠く kind-when が明示形・別名形とも非網羅エラーになることで観測する）
    @Test
    fun typealiasedManualImplementationIsListedAsInheritor() {
        val output = fail()
        assertDiagnosticAnywhere(
            output,
            "SwTiAl.kt",
            DiagFragments.LANG_WHEN_NOT_EXHAUSTIVE,
            "is SwTiAlLeaf",
        )
        assertDiagnosticAnywhere(
            output,
            "SwTiEx.kt",
            DiagFragments.LANG_WHEN_NOT_EXHAUSTIVE,
            "is SwTiExLeaf",
        )
    }

    @Test
    fun invalidSupertypeAliasesReportMismatchAndRecursion() {
        val output = fail()
        assertDiagnosticAt(
            output,
            "SwInvalidAliases.kt",
            10,
            DiagFragments.MANUAL_SUPERTYPE_MISMATCH,
            "SwTiEx.Enumish",
            "SwWrong.Enumish",
        )
        assertDiagnosticInFile(
            output,
            "SwInvalidAliases.kt",
            DiagFragments.LANG_RECURSIVE_TYPEALIAS,
        )
    }
}
