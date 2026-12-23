package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.fixtures.scope.target.Nest.*

// 競合形 (8): 単純名 Cloneable は star import した Nest.Cloneable ではなく、名前を指定する既定の import
// （kotlin.Cloneable）へ解決される → 非所属。階層に属さないこのクラスへは何も生成されない
// （docs/test/ケース01-生成と実行時API.md API-60）
class ViaBuiltinName : Cloneable
