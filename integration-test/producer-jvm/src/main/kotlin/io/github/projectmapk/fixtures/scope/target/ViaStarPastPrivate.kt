package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.fixtures.scope.target.Nest.*

// 競合形 (5): 同一 pkg の private な同名クラス（VeiledDecoy.kt）はこのファイルから見えないため飛ばされ、
// star import した Nest.Veiled へ解決される → 所属（docs/test/ケース01-生成と実行時API.md API-60）
class ViaStarPastPrivate : Veiled
