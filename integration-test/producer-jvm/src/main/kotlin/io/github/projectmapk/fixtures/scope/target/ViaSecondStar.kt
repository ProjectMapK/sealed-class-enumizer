package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.fixtures.scope.target.Crate.*
import io.github.projectmapk.fixtures.scope.target.Nest.*

// 競合形 (6): 先に書かれた star import（Crate.*）の同名ネストクラスは private で見えないため飛ばされ、
// 後の star import（Nest.*）の Veiled へ解決される → 所属
// （docs/test/ケース01-生成と実行時API.md API-60）
class ViaSecondStar : Veiled
