package io.github.projectmapk.sealedClassEnumizer.compiler.fir

import java.lang.reflect.Method
import java.lang.reflect.Modifier
import org.jetbrains.kotlin.config.KotlinCompilerVersion
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension

// 生成クラス（Enumish）の companion を replaceCompanionObjectSymbol で自前連結すると、
// symbol provider を経由しないため内部属性 ownerGenerator（FirGeneratedDeclarationsUtils.kt・internal）が
// 未設定のままになり、companion のメンバースコープ構築が NPE になる（FirGeneratedScopes.getExtensionsForClass）。
// コンパイラ本体の FirCompanionGenerationTransformer はソース宣言しか走査しないため、生成クラスの companion は
// この属性を自前で刻印するしかない。internal API へのリフレクションは、Kotlin のマイナーバージョン毎に
// アーティファクトを分割する方針（docs/概要.md §7）の下でバージョンに固定される。
// 対象が無いコンパイラは対応外であり、刻印できないまま進めず、原因を示して止める
internal object EnumizeOwnerGeneratorPatch {
    private const val FACADE_CLASS = "org.jetbrains.kotlin.fir.FirGeneratedDeclarationsUtilsKt"
    private const val SETTER_NAME = "setOwnerGenerator"

    // 実行中のコンパイラが持つ ownerGenerator の setter。持たなければ null
    val setter: Method? = facadeClass()?.methods?.firstOrNull(::isOwnerGeneratorSetter)

    fun stamp(declaration: FirClassLikeDeclaration, extension: FirDeclarationGenerationExtension) {
        val method =
            setter
                ?: error(
                    "sealed-class-enumizer does not support the Kotlin compiler in use " +
                        "(${KotlinCompilerVersion.VERSION}): the compiler-internal API it relies " +
                        "on ($FACADE_CLASS.$SETTER_NAME) was not found. " +
                        "Use the sealed-class-enumizer version built for this Kotlin version.",
                )
        method.invoke(null, declaration, extension)
    }

    private fun facadeClass(): Class<*>? = runCatching { Class.forName(FACADE_CLASS) }.getOrNull()

    private fun isOwnerGeneratorSetter(method: Method): Boolean =
        method.name.startsWith(SETTER_NAME) &&
            Modifier.isStatic(method.modifiers) &&
            method.parameterTypes.contentEquals(
                arrayOf(
                    FirClassLikeDeclaration::class.java,
                    FirDeclarationGenerationExtension::class.java,
                ),
            )
}
