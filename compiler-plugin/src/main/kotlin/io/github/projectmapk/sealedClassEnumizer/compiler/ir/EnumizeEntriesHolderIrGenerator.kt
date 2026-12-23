@file:OptIn(UnsafeDuringIrConstructionAPI::class)

package io.github.projectmapk.sealedClassEnumizer.compiler.ir

import io.github.projectmapk.sealedClassEnumizer.compiler.EnumizeNames
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.builders.declarations.addFunction
import org.jetbrains.kotlin.ir.builders.declarations.addGetter
import org.jetbrains.kotlin.ir.builders.declarations.addProperty
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.expressions.impl.IrClassReferenceImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrVarargImpl
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.starProjectedType
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.copyTo
import org.jetbrains.kotlin.ir.util.defaultType

// $EntriesHolder の IR-only 生成（docs/コンパイラプラグイン設計02.md §4）。生成するのは supertype の指定・
// enumizedRootClass の実装・createEntries() の実装の 3 つだけであり、遅延初期化・探索・失敗メッセージは
// runtime-api の EnumishEntriesHolder 側が持つ。IR-only のためメタデータに載らず、
// Kotlin ソースからは不可視（ABI 保証外）
class EnumizeEntriesHolderIrGenerator(private val ctx: EnumizeIrContext) {

    // enumish の中にネストして生成し、IR 上の帰属を基底ファイルにする（P1 の実装）。
    // kind の取得は kindProviders に委ねる（参照可能な kind は直接参照、参照不能な kind は
    // EnumizeKindAccessorIrGenerator が生成したアクセサ呼び出し。docs/コンパイラプラグイン設計02.md §4.3）
    fun generate(
        enumish: IrClass,
        base: IrClass,
        kindProviders: List<EnumizeKindProvider>,
    ): IrClass {
        val holder =
            ctx.addGeneratedObject(
                enumish,
                EnumizeNames.ENTRIES_HOLDER_NAME,
                DescriptorVisibilities.PUBLIC,
                ctx.holderBaseConstructor,
                enumish.defaultType,
            )
        generateEnumizedRootClassOverride(holder, base)
        generateCreateEntriesOverride(holder, enumish, kindProviders)
        return holder
    }

    private fun generateEnumizedRootClassOverride(holder: IrClass, base: IrClass) {
        val baseStarType = base.symbol.starProjectedType
        val returnType = ctx.kClassTypeOf(baseStarType)
        val property = holder.addProperty {
            name = EnumizeNames.ENUMIZED_ROOT_CLASS
            visibility = DescriptorVisibilities.PROTECTED
            origin = ctx.generatedOrigin
        }
        property.overriddenSymbols = listOf(ctx.holderEnumizedRootClassProperty)
        val getter = property.addGetter {
            this.returnType = returnType
            visibility = DescriptorVisibilities.PROTECTED
            origin = ctx.generatedOrigin
        }
        val thisReceiver = holder.thisReceiver ?: error("thisReceiver missing for \$EntriesHolder")
        getter.parameters = listOf(thisReceiver.copyTo(getter, type = holder.defaultType))
        getter.overriddenSymbols =
            listOfNotNull(ctx.holderEnumizedRootClassProperty.owner.getter?.symbol)
        ctx.fillReturning(getter) {
            IrClassReferenceImpl(
                UNDEFINED_OFFSET,
                UNDEFINED_OFFSET,
                returnType,
                base.symbol,
                baseStarType,
            )
        }
    }

    private fun generateCreateEntriesOverride(
        holder: IrClass,
        enumish: IrClass,
        kindProviders: List<EnumizeKindProvider>,
    ) {
        val enumishType = enumish.defaultType
        val returnType = ctx.listTypeOf(enumishType)
        val function =
            holder.addFunction(
                name = EnumizeNames.CREATE_ENTRIES.asString(),
                returnType = returnType,
                modality = Modality.FINAL,
                visibility = DescriptorVisibilities.PROTECTED,
                origin = ctx.generatedOrigin,
            )
        function.overriddenSymbols = listOf(ctx.holderCreateEntries)
        ctx.fillReturning(function) {
            // §3 の順序（コンパイラ提供の継承者リストの走査順）をそのまま listOf(...) の並びにする
            val kinds =
                IrVarargImpl(
                    UNDEFINED_OFFSET,
                    UNDEFINED_OFFSET,
                    ctx.pluginContext.irBuiltIns.arrayClass.typeWith(enumishType),
                    enumishType,
                    kindProviders.map { provider -> provider() },
                )
            irCall(ctx.listOfVararg, returnType).apply {
                typeArguments[0] = enumishType
                arguments[0] = kinds
            }
        }
    }
}
