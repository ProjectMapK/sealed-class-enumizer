package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.fixtures.scope.target.Nest.*
import io.github.projectmapk.fixtures.scope.target.Nest.Veiled as NestVeiled
import io.github.projectmapk.fixtures.scope.zone.*

// 競合形 (10): エイリアス付きで import した Nest.Veiled は、元の名前では star import（Nest.*）から外れる。
// 単純名 Veiled は後の star import（scope.zone.*）の非 sealed interface へ解決される → 非所属。
// 階層に属さないこのクラスへは何も生成されない（docs/test/ケース01-生成と実行時API.md API-60）
class ViaAliasedImport : Veiled

// エイリアスを使う宣言（使われない import は整形で除かれ、競合形が成立しなくなる）
fun veiledKinds(): List<NestVeiled.Enumish> = NestVeiled.Enumish.entries
