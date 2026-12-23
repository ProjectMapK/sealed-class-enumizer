package io.github.projectmapk.gradle

import java.nio.file.Path

// abi-propagation フィクスチャ（producer = 適用側の階層・consumer = 未適用で else 無し kind-when を持つ）の
// 共有定数と観測。跨 module の波及を見るテスト群が参照する（docs/test/フィクスチャ構成.md §3）
object AbiPropagationFixture {
    const val NAME = "abi-propagation"

    private const val PRODUCER_SRC = "producer/src/main/kotlin/io/github/projectmapk/abifix"
    private const val CONSUMER_SRC = "consumer/src/main/kotlin/io/github/projectmapk/abiuse"
    const val SI_FILE = "$PRODUCER_SRC/Si.kt"
    const val FOO_FILE = "$PRODUCER_SRC/Foo.kt"
    const val BAZ_FILE = "$PRODUCER_SRC/Baz.kt"
    const val AOO_FILE = "$PRODUCER_SRC/Aoo.kt"
    const val OUTER_FILE = "$PRODUCER_SRC/Outer.kt"
    const val AOUTER_FILE = "$PRODUCER_SRC/AOuter.kt"
    const val MID_FILE = "$PRODUCER_SRC/AMid.kt"
    const val TYPED_FILE = "$CONSUMER_SRC/Typed.kt"
    const val USE_FILE = "$CONSUMER_SRC/Use.kt"
    const val MAIN_FILE = "$CONSUMER_SRC/Main.kt"
    const val QUALIFIED_FILE = "$CONSUMER_SRC/Qualified.kt"
    const val SHORT_WHEN_FILE = "$CONSUMER_SRC/ShortWhen.kt"

    // clean ビルドの実行時基準値（consumer の Main が出力する OUT 行）
    val BASELINE_OUT = listOf("ENTRIES=Bar,Foo", "KINDS=bar,foo")

    // producer / consumer 双方の生成物ダイジェスト（跨 module のバイト一致を 1 回で比較する組）
    data class ModuleDigests(
        val producer: Map<String, String>,
        val consumer: Map<String, String>,
    )

    fun digests(projectDir: Path): ModuleDigests =
        ModuleDigests(
            producer = IcTestSupport.classDigests(projectDir, "producer"),
            consumer = IcTestSupport.classDigests(projectDir, "consumer"),
        )
}
