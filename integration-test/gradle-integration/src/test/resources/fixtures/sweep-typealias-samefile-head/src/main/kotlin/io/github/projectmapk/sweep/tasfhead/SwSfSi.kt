package io.github.projectmapk.sweep.tasfhead

import io.github.projectmapk.sealedClassEnumizer.Enumize
import io.github.projectmapk.sealedClassEnumizer.Enumized
import java.lang.reflect.ParameterizedType

// 生成型を含む別名を、同一ファイル内の基底の supertype として使う
typealias SwSfAlias = Enumized<SwSfSi.Enumish>

@Enumize
sealed interface SwSfSi : SwSfAlias {
    data object L : SwSfSi
}

// object への supertype 注入が、別名経由の protected コンストラクタの可視性検査を壊さないこと
@Enumize
sealed class SwRoot<T>

typealias SwCtor = SwRoot<String>

object SwLeaf : SwCtor()

fun main() {
    val base: SwSfAlias = SwSfSi.L
    check(base.asEnumish() === SwSfSi.Enumish.entries.single())
    check(SwRoot.Enumish.valueOf("SwLeaf") === SwLeaf.asEnumish())
    val parent = SwLeaf::class.java.genericSuperclass as ParameterizedType
    println("OUT:ARG=" + parent.actualTypeArguments.single().typeName)
    println("OUT:ENTRIES=" + SwRoot.Enumish.entries.joinToString(",") { it.label })
}
