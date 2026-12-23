@file:OptIn(UnsafeDuringIrConstructionAPI::class)

package io.github.projectmapk.sealedClassEnumizer.compiler.ir

import io.github.projectmapk.sealedClassEnumizer.compiler.EnumizeKey
import io.github.projectmapk.sealedClassEnumizer.compiler.EnumizeLabelCase
import io.github.projectmapk.sealedClassEnumizer.compiler.EnumizeNames
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.descriptors.DescriptorVisibility
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.addConstructor
import org.jetbrains.kotlin.ir.builders.declarations.buildClass
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrInstanceInitializerCallImpl
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.symbols.IrPropertySymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.addChild
import org.jetbrains.kotlin.ir.util.constructedClass
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.createThisReceiverParameter
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.isToString
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

// IR 生成で共有する参照（runtime-api のシンボル・ビルトイン型）と、プラグイン生成宣言の取り回し。
// 参照はすべて ClassId / CallableId からの静的参照であり、名前解決を経ない（docs/コンパイラプラグイン設計02.md §4.2）。
// defaultLabelCase はプロジェクト既定の label ケース（CLI オプション由来。docs/概要.md §4）
class EnumizeIrContext(val pluginContext: IrPluginContext, val defaultLabelCase: EnumizeLabelCase) {
    val generatedOrigin: IrDeclarationOrigin = IrDeclarationOrigin.GeneratedByPlugin(EnumizeKey)

    // 参照先は runtime-api と stdlib の固定シンボルに限られるため、プラグインの動作に必須な
    // ライブラリの宣言を引く入口を使う（参照は全ファイルからの lookup として IC へ記録される）
    private val finder: DeclarationFinder = pluginContext.finderForBuiltins()

    val holderBaseConstructor: IrConstructorSymbol =
        finder.findConstructors(EnumizeNames.ENTRIES_HOLDER_BASE_CLASS_ID).singleOrNull()
            ?: error(
                "runtime-api class not found on classpath: ${EnumizeNames.ENTRIES_HOLDER_BASE_CLASS_ID}",
            )

    val holderEntriesProperty: IrPropertySymbol = holderProperty(EnumizeNames.ENTRIES)

    val holderEnumizedRootClassProperty: IrPropertySymbol =
        holderProperty(EnumizeNames.ENUMIZED_ROOT_CLASS)

    val holderCreateEntries: IrSimpleFunctionSymbol = holderFunction(EnumizeNames.CREATE_ENTRIES)

    val holderGetByLabel: IrSimpleFunctionSymbol = holderFunction(EnumizeNames.GET_BY_LABEL)

    val holderGetByLabelOrNull: IrSimpleFunctionSymbol =
        holderFunction(EnumizeNames.GET_BY_LABEL_OR_NULL)

    val listOfVararg: IrSimpleFunctionSymbol =
        finder
            .findFunctions(CallableId(FqName("kotlin.collections"), Name.identifier("listOf")))
            .single { symbol ->
                symbol.owner.parameters.size == 1 &&
                    symbol.owner.parameters.single().varargElementType != null
            }

    val stringType: IrType = pluginContext.irBuiltIns.stringType

    private val anyClass: IrClass = pluginContext.irBuiltIns.anyClass.owner

    val anyConstructor: IrConstructorSymbol = anyClass.constructors.first().symbol

    val anyToString: IrSimpleFunctionSymbol = anyClass.functions.single { it.isToString() }.symbol

    fun kClassTypeOf(argument: IrType): IrType =
        pluginContext.irBuiltIns.kClassClass.typeWith(argument)

    fun listTypeOf(argument: IrType): IrType = pluginContext.irBuiltIns.listClass.typeWith(argument)

    private fun builder(symbol: IrSymbol): DeclarationIrBuilder =
        DeclarationIrBuilder(pluginContext, symbol)

    // 式 1 つを返すボディを充填する（プラグインが組み立てるメンバーのボディはすべてこの形）
    fun fillReturning(function: IrFunction, expression: IrBuilderWithScope.() -> IrExpression) {
        function.body = builder(function.symbol).irBlockBody { +irReturn(expression()) }
    }

    // IR-only の object を container の直下へ追加する（docs/コンパイラプラグイン設計02.md §4.1・§4.3）。
    // FIR に宣言を持たないため、supertype とコンストラクタ（super 委譲とインスタンス初期化）までを
    // ここで組み立てる。supertype は superConstructor が構築するクラスへ superTypeArguments を与えた型
    fun addGeneratedObject(
        container: IrClass,
        name: Name,
        visibility: DescriptorVisibility,
        superConstructor: IrConstructorSymbol,
        vararg superTypeArguments: IrType,
    ): IrClass {
        val generated =
            pluginContext.irFactory.buildClass {
                this.name = name
                kind = ClassKind.OBJECT
                modality = Modality.FINAL
                this.visibility = visibility
                origin = generatedOrigin
            }
        container.addChild(generated)
        generated.createThisReceiverParameter()
        generated.superTypes =
            listOf(superConstructor.owner.constructedClass.symbol.typeWith(*superTypeArguments))
        val constructor = generated.addConstructor {
            isPrimary = true
            this.visibility = DescriptorVisibilities.PRIVATE
            origin = generatedOrigin
        }
        constructor.body =
            builder(constructor.symbol).irBlockBody {
                +irDelegatingConstructorCall(superConstructor.owner).apply {
                    superTypeArguments.forEachIndexed { index, argument ->
                        typeArguments[index] = argument
                    }
                }
                +IrInstanceInitializerCallImpl(
                    UNDEFINED_OFFSET,
                    UNDEFINED_OFFSET,
                    generated.symbol,
                    pluginContext.irBuiltIns.unitType,
                )
            }
        return generated
    }

    // 生成プロパティの getter を、ボディ充填できる状態にして返す。
    // 生成プロパティは getter-only であり backing field を持たないが、FIR 側の宣言が default アクセサ形の
    // ため Fir2Ir が field を実体化することがあり、interface 上ではそれが不正な class file（instance field）
    // になるため、ここで除去する
    fun prepareGeneratedGetter(container: IrClass, name: Name): IrSimpleFunction? {
        val property =
            container.declarations.filterIsInstance<IrProperty>().firstOrNull {
                it.isGeneratedByEnumize && it.name == name
            } ?: return null
        property.backingField = null
        return property.getter
    }

    fun generatedFunction(container: IrClass, name: Name): IrSimpleFunction? =
        container.declarations.filterIsInstance<IrSimpleFunction>().firstOrNull {
            it.isGeneratedByEnumize && it.name == name
        }

    private fun holderProperty(name: Name): IrPropertySymbol =
        finder.findProperties(CallableId(EnumizeNames.ENTRIES_HOLDER_BASE_CLASS_ID, name)).single()

    private fun holderFunction(name: Name): IrSimpleFunctionSymbol =
        finder.findFunctions(CallableId(EnumizeNames.ENTRIES_HOLDER_BASE_CLASS_ID, name)).single()
}
