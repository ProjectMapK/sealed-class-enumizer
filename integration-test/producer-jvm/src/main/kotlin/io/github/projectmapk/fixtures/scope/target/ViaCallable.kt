package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.fixtures.scope.other.Tag
import io.github.projectmapk.sealedClassEnumizer.Enumize

// 競合形 (4): 同名の関数だけを取り込む明示 import は分類子を束縛しないため、型としての Tag は
// 同一 pkg の基底へ解決される（docs/test/ケース01-生成と実行時API.md API-51）。
// この末端は Tag の階層へ所属し entries に載る。関数としての Tag は import 先を指す
@Enumize sealed interface Tag

class ViaCallable : Tag

fun viaCallableTag(): String = Tag("x")
