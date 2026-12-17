package io.github.projectmapk.sweep.taimpl

import io.github.projectmapk.sealedClassEnumizer.Enumize
import io.github.projectmapk.sealedClassEnumizer.Enumized

// 別名を経由しても、自階層と異なる生成型を引数とする手動継承は不一致
typealias SwWrongBase = Enumized<SwTiEx.Enumish>

@Enumize
sealed interface SwWrong : SwWrongBase

// 未解決の supertype を辿るときにも、循環する別名で停止できること
typealias SwCycleA = SwCycleB
typealias SwCycleB = SwCycleA
object SwCycleLeaf : SwCycleA
