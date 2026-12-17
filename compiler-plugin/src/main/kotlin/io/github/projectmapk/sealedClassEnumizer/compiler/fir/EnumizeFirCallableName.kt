package io.github.projectmapk.sealedClassEnumizer.compiler.fir

import org.jetbrains.kotlin.fir.declarations.FirDeclaration
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.name.Name

// 生成対象メンバーと同じ宣言種別（名前付き関数・プロパティ）の名前
val FirDeclaration.callableNameOrNull: Name?
    get() =
        when (this) {
            is FirNamedFunction,
            is FirProperty -> symbol.name
            else -> null
        }

// 生成の抑止と ENUMIZE_MEMBER_CONFLICT の報告で同じ手動宣言を対象にする。
// 再照会時に自前の生成結果を手動宣言と取り違えない
internal val FirDeclaration.manuallyDeclaredNameOrNull: Name?
    get() = callableNameOrNull?.takeUnless { symbol.isGeneratedByEnumize }
