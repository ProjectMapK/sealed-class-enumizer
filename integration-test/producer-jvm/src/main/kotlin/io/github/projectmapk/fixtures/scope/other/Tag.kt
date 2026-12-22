package io.github.projectmapk.fixtures.scope.other

// 型と同名のトップレベル関数（docs/test/ケース01-生成と実行時API.md API-51 競合形 (4) の import 元）。
// このパッケージに Tag という分類子は無く、明示 import が取り込むのは関数だけになる
fun Tag(name: String): String = "tag:$name"
