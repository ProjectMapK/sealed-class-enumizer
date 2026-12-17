package io.github.projectmapk.diag.ok.rawtracking.far

// docs/test/ケース04-診断.md DIA-32 用: 基底を指す別パッケージの typealias
typealias NmFarAlias = io.github.projectmapk.diag.ok.rawtracking.NmAl

// ネストした別名も展開先は末端と同じパッケージの基底
class NmFarHost {
    class Nested {
        typealias Alias = NmFarAlias
    }
}
