package io.github.projectmapk.diag.ok.rawtracking

import io.github.projectmapk.diag.ok.rawtracking.far.*
import io.github.projectmapk.diag.ok.rawtracking.far.NmFarHost.Nested.*

// docs/test/ケース04-診断.md DIA-32: 別 pkg typealias を star import した末端（companion 無し）→ 成立
class NmStarNoc(val v: Int) : NmFarAlias

class NmNestedStar : Alias
