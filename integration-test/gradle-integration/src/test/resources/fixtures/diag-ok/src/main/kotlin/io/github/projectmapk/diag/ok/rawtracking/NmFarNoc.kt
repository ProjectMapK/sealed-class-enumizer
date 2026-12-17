package io.github.projectmapk.diag.ok.rawtracking

import io.github.projectmapk.diag.ok.rawtracking.far.NmFarAlias
import io.github.projectmapk.diag.ok.rawtracking.far.NmFarHost.Nested.Alias as ImportedAlias

// docs/test/ケース04-診断.md DIA-32: 別 pkg typealias を明示 import した末端（companion 無し）→ 成立
class NmFarNoc(val v: Int) : NmFarAlias

// abstract 末端では companion が生成されないまま IR へ進むため、コンパイル完走まで見る
abstract class NmNestedImported : ImportedAlias

object NmNestedQualified : io.github.projectmapk.diag.ok.rawtracking.far.NmFarHost.Nested.Alias
