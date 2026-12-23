package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.sealedClassEnumizer.Enumize

// 候補の採否フィクスチャの基底と囮（docs/test/ケース01-生成と実行時API.md API-60）。
// Nest はクラスからの star import（`import …Nest.*`）で参照されるネスト基底の置き場。Veiled は不可視・
// ネスト部なしの同名宣言に遮られうる基底、Cloneable は名前を指定する既定の import（kotlin.Cloneable）
// と同名の基底。末端側のファイルは import 集合がそのまま解決文脈となるため分割を保つ
class Nest {
    @Enumize sealed interface Veiled

    @Enumize sealed interface Cloneable
}

// 競合形 (6) の囮: star import の先頭側に来る、不可視（private）の同名ネストクラス
class Crate {
    private class Veiled
}

// 競合形 (9): 外側クラスのネスト分類子 Nest は続くネスト部 Veiled を持たないため飛ばされ、
// 同一 pkg のトップレベル Nest の Veiled へ解決される → 所属
class Depot {
    class Nest

    class ViaLowerScope : Nest.Veiled
}
