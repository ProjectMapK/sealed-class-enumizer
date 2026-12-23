package io.github.projectmapk.fixtures.scope.target

import io.github.projectmapk.sealedClassEnumizer.Enumize

// 競合形 (7): 外側クラス VaultRoom の superclass が持つ同名ネストクラスは private で見えないため
// 飛ばされ、同一 pkg のトップレベル基底 Relic へ解決される → 所属
// （docs/test/ケース01-生成と実行時API.md API-60）
@Enumize sealed interface Relic

open class Vault {
    private class Relic
}

class VaultRoom : Vault() {
    class ViaPastInherited : Relic
}
