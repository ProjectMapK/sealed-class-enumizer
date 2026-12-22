package io.github.projectmapk.gradle

import io.github.projectmapk.gradle.DiagAsserts.assertFragmentAbsent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.TaskOutcome

// 跨 module の IC・決定性の掃討（docs/test/ケース04-診断.md DIA-20・
// docs/test/ケース06-ビルド動態.md BLD-36〜39）。
// diag-cross-absorb / abi-propagation フィクスチャを展開先コピー上の編集で再利用する。
// 改名系の編集の波及（BLD-46）は CrossModuleRenameTest が担う
class CrossModuleIcTest {
    private companion object {
        const val ABSORB_APP_SQUARE = "app/src/main/kotlin/io/github/projectmapk/diag/xabapp/Sq.kt"
        const val ABI_SI = "producer/src/main/kotlin/io/github/projectmapk/abifix/Si.kt"
        const val ABI_FOO = "producer/src/main/kotlin/io/github/projectmapk/abifix/Foo.kt"
        const val ABI_AOO = "producer/src/main/kotlin/io/github/projectmapk/abifix/Aoo.kt"
        const val ABI_OUTER = "producer/src/main/kotlin/io/github/projectmapk/abifix/Outer.kt"
        const val ABI_AOUTER = "producer/src/main/kotlin/io/github/projectmapk/abifix/AOuter.kt"
        const val ABI_MID = "producer/src/main/kotlin/io/github/projectmapk/abifix/AMid.kt"
        const val ABI_TYPED = "consumer/src/main/kotlin/io/github/projectmapk/abiuse/Typed.kt"
        const val ABI_USE = "consumer/src/main/kotlin/io/github/projectmapk/abiuse/Use.kt"
        const val ABI_MAIN = "consumer/src/main/kotlin/io/github/projectmapk/abiuse/Main.kt"
        const val ABI_QUALIFIED =
            "consumer/src/main/kotlin/io/github/projectmapk/abiuse/Qualified.kt"
        const val ABI_SHORT_WHEN =
            "consumer/src/main/kotlin/io/github/projectmapk/abiuse/ShortWhen.kt"
    }

    // docs/test/ケース04-診断.md DIA-20: 別 module の単一サブタイプも吸収され AK / IL 非発火
    @Test
    fun crossModuleSingleSubtypeIsAbsorbed() {
        val dir = IcTestSupport.prepare("diag-cross-absorb", "xmabs-")
        val result = TestKitHarness.build(dir, ":app:compileKotlin")
        assertFragmentAbsent(result.output, DiagFragments.AMBIGUOUS_KIND)
        assertFragmentAbsent(result.output, DiagFragments.INNER_LEAF)
    }

    // docs/test/ケース06-ビルド動態.md BLD-36: #7-c 跨 module = companion internal 化で consumer の
    // 具体型依存がコンパイルエラーになり、逆編集で復帰する（返り値型切替の ABI 伝播）
    @Test
    fun companionVisibilityTogglePropagatesReturnTypeAcrossModules() {
        val dir = IcTestSupport.prepare("abi-propagation", "xm36-")
        TestKitHarness.writeFile(
            dir,
            ABI_TYPED,
            "package io.github.projectmapk.abiuse\n\nimport io.github.projectmapk.abifix.Foo\n\n" +
                "// asEnumish の返り値型（規則 1: 具体型 Foo.Companion）へ静的に依存する観測点\n" +
                "fun typedProbe(): String {\n" +
                "    val kind: Foo.Companion = Foo(3).asEnumish()\n" +
                "    return kind.label\n" +
                "}\n",
        )
        TestKitHarness.build(dir, ":consumer:compileKotlin")

        TestKitHarness.replaceInFile(
            dir,
            ABI_FOO,
            "class Foo(val v: Int) : SI",
            "class Foo(val v: Int) : SI {\n    internal companion object\n}",
        )
        val failure = TestKitHarness.buildAndFail(dir, ":consumer:compileKotlin")
        assertTrue(
            failure.output.lineSequence().any { it.contains("Typed.kt:") && it.contains("e: ") },
            "規則 2 への切替が consumer の具体型依存を壊すこと:\n${failure.output}",
        )

        TestKitHarness.replaceInFile(
            dir,
            ABI_FOO,
            "class Foo(val v: Int) : SI {\n    internal companion object\n}",
            "class Foo(val v: Int) : SI",
        )
        val restored = TestKitHarness.build(dir, ":consumer:compileKotlin")
        assertTrue(restored.output.contains("BUILD SUCCESSFUL"), "逆編集で規則 1 へ復帰すること")
    }

    // docs/test/ケース06-ビルド動態.md BLD-37: internal 中間 sealed 挿入 + 末端付け替えで consumer の
    // entries 並びが変化し、kind 集合は不変のため kind-when は壊れない（波及の最小性）
    @Test
    fun intermediateInsertionReordersEntriesAcrossModules() {
        val dir = IcTestSupport.prepare("abi-propagation", "xm37-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, ":consumer:runMain"))
        assertEquals(listOf("ENTRIES=Bar,Foo", "KINDS=bar,foo"), baseline)

        TestKitHarness.writeFile(
            dir,
            ABI_MID,
            "package io.github.projectmapk.abifix\n\n" +
                "// 非入れ子の internal 中間 sealed（docs/test/ケース06-ビルド動態.md BLD-37。中間には何も生成されない）\n" +
                "internal sealed interface AMid : SI\n",
        )
        TestKitHarness.replaceInFile(
            dir,
            ABI_FOO,
            "class Foo(val v: Int) : SI",
            "class Foo(val v: Int) : AMid",
        )
        val second = TestKitHarness.build(dir, ":consumer:runMain")

        // SI 継承者 [AMid, Bar] → AMid を [Foo] へ展開 → entries=[Foo, Bar]（入れ子展開順）
        assertEquals(listOf("ENTRIES=Foo,Bar", "KINDS=foo,bar"), IcTestSupport.outLines(second))
    }

    // docs/test/ケース06-ビルド動態.md BLD-38: producer のコメントのみ編集で producer バイト一致・
    // consumer UP-TO-DATE（跨 module 決定性）
    @Test
    fun commentOnlyProducerEditKeepsConsumerUpToDate() {
        val dir = IcTestSupport.prepare("abi-propagation", "xm38-")
        val baseline = IcTestSupport.outLines(TestKitHarness.build(dir, ":consumer:runMain"))
        val producerDigests = IcTestSupport.classDigests(dir, "producer")

        TestKitHarness.replaceInFile(
            dir,
            ABI_SI,
            "// 跨モジュール ABI 伝播フィクスチャの基底（末端は別ファイル）",
            "// 跨モジュール ABI 伝播フィクスチャの基底（末端は別ファイル・コメントのみ編集）",
        )
        val second = TestKitHarness.build(dir, ":consumer:runMain")

        assertEquals(baseline, IcTestSupport.outLines(second))
        assertEquals(producerDigests, IcTestSupport.classDigests(dir, "producer"))
        assertEquals(TaskOutcome.UP_TO_DATE, second.task(":consumer:compileKotlin")?.outcome)
    }

    // docs/test/ケース06-ビルド動態.md BLD-39: consumer 側サブタイプ追加は producer を dirty にしない
    // （サブタイプは階層外・entries 非参加のため producer の生成物はバイト不変）
    @Test
    fun downstreamSubtypeAdditionDoesNotDirtyProducer() {
        val dir = IcTestSupport.prepare("diag-cross-absorb", "xm39-")
        TestKitHarness.build(dir, ":app:compileKotlin")
        val libDigests = IcTestSupport.classDigests(dir, "lib")

        TestKitHarness.writeFile(
            dir,
            ABSORB_APP_SQUARE,
            "package io.github.projectmapk.diag.xabapp\n\nimport io.github.projectmapk.diag.xab.XabSi\n\n" +
                "// 追加のサブタイプ（階層外。producer の entries / 生成物へ影響しない = docs/test/ケース06-ビルド動態.md BLD-39）\n" +
                "class Sq : XabSi.Poly()\n",
        )
        val second = TestKitHarness.build(dir, ":app:compileKotlin")

        assertEquals(TaskOutcome.UP_TO_DATE, second.task(":lib:compileKotlin")?.outcome)
        assertEquals(libDigests, IcTestSupport.classDigests(dir, "lib"))
    }

    // 失敗パリティ・影響面の照合用: 指定ファイルへ帰属するエラー行を絶対パス差を除いた形で抽出する
    private fun fileErrors(result: BuildResult, fileName: String): List<String> =
        result.output
            .lineSequence()
            .filter { "e: " in it && fileName in it }
            .map { it.substring(it.indexOf(fileName)).trim() }
            .distinct()
            .toList()
}
