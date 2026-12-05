package io.github.projectmapk.probe.alias

// FQN 表記と import 別名表記の生成 API 到達を実行時 entries で観測する（typealias = AaTypealias.kt は
// ALIASED_ANNOTATION エラーのため、テスト側が除去してから実行する）。
// runMain の mainClass はファイル名由来（MainKt）であり、本ファイルは分離を保つ
fun main() {
    println("OUT:FQ=" + AaFq.Enumish.entries.joinToString(",") { it.label })
    println("OUT:IM=" + AaIm.Enumish.entries.joinToString(",") { it.label })
}
