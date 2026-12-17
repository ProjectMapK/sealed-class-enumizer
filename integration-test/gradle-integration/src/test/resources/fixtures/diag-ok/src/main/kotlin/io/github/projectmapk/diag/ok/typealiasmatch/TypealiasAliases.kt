package io.github.projectmapk.diag.ok.typealiasmatch

import io.github.projectmapk.sealedClassEnumizer.Enumized

// docs/test/ケース04-診断.md DIA-52: ファイル名順で基底より前・後の両方に別名を置く

// 型引数別名
typealias NmTaAlias = NmTaSi.Enumish

// 手動 supertype の頭（Enumized 自体）への別名
typealias NmThAlias = Enumized<NmThSi.Enumish>

// NmTlSame.kt の基底より後に解決される別名
typealias NmLaterAlias = Enumized<NmEarlierSi.Enumish>

// 末端側の冗長宣言に使う別名
typealias NmTlAlias = NmTlSi.Enumish
