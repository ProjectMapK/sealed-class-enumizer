package io.github.projectmapk.diag.fail

import io.github.projectmapk.sealedClassEnumizer.Enumize

// docs/test/ケース04-診断.md DIA-54: 既存ネスト宣言 Enumish → ENUMIZE_RESERVED_NAME_CLASH。
// typealias を含む分類子を対象とし、末端兼務でも予約名が優先されることを固定する

@Enumize
sealed interface Rn1 {
    class Enumish
}

@Enumize
sealed interface Rn2 {
    object Enumish
}

@Enumize
sealed interface Rn3 {
    interface Enumish
}

@Enumize
sealed interface Rn4 {
    object Enumish : Rn4
}

@Enumize
sealed interface Rn5 {
    typealias Enumish = String

    // 別名の展開先を末端 object や既存・生成 companion の supertype に注入しない
    object Single : Rn5
    class Existing : Rn5 { companion object }
    class Generated : Rn5
}
