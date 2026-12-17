package io.github.projectmapk.diag.ok

import io.github.projectmapk.sealedClassEnumizer.Enumize

// docs/test/ケース04-診断.md DIA-55: 非 @Enumize 基底のネスト Enumish・別名のネスト宣言・
// Enumish 名のプロパティ / 関数は RESERVED_NAME_CLASH 非発火

// 非 @Enumize クラスのネスト Enumish
class NmRnc {
    class Enumish
}

// Enumish 名のプロパティ / 関数は分類子でない
@Enumize
sealed interface OkR {
    val Enumish: Int get() = 0

    fun Enumish(): Int = 1

    data object L : OkR
}

// 基底直下でも名前が異なる分類子と、さらに内側の同名の分類子は生成と干渉しない
@Enumize
sealed interface OkRn {
    typealias Other = String
    class EnumishLike {
        typealias Enumish = String
    }

    data object L : OkRn
}
