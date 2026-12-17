package io.github.projectmapk.sealedClassEnumizer.compiler

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

// runtime-api の宣言（docs/概要.md §2）と生成物（docs/コンパイラプラグイン設計01.md）の名前定数。
// RUNTIME_PACKAGE は runtime-api モジュールのパッケージと一致していなければならない。
object EnumizeNames {
    val RUNTIME_PACKAGE: FqName = FqName("io.github.projectmapk.sealedClassEnumizer")

    val ENUMIZE_ANNOTATION_CLASS_ID: ClassId = ClassId(RUNTIME_PACKAGE, Name.identifier("Enumize"))
    val ENUMIZE_ANNOTATION_FQ_NAME: FqName = ENUMIZE_ANNOTATION_CLASS_ID.asSingleFqName()
    val ENUMISH_LABEL_ANNOTATION_CLASS_ID: ClassId =
        ClassId(RUNTIME_PACKAGE, Name.identifier("EnumishLabel"))
    val ENUMISH_LABEL_ANNOTATION_FQ_NAME: FqName =
        ENUMISH_LABEL_ANNOTATION_CLASS_ID.asSingleFqName()
    val ENUMISH_CLASS_ID: ClassId = ClassId(RUNTIME_PACKAGE, Name.identifier("Enumish"))
    val ENUMISH_COMPANION_CLASS_ID: ClassId =
        ClassId(RUNTIME_PACKAGE, Name.identifier("EnumishCompanion"))
    val ENUMIZED_CLASS_ID: ClassId = ClassId(RUNTIME_PACKAGE, Name.identifier("Enumized"))
    val ENTRIES_HOLDER_BASE_CLASS_ID: ClassId =
        ClassId(RUNTIME_PACKAGE, Name.identifier("EnumishEntriesHolder"))

    val ENUMISH_NAME: Name = Name.identifier("Enumish")
    val ENTRIES_HOLDER_NAME: Name = Name.identifier("\$EntriesHolder")

    // 参照不能 kind 用の IR-only アクセサ（docs/コンパイラプラグイン設計02.md §4.3）。
    // ネスト object・トップレベル関数とも接頭辞に kind の相対名を続ける
    const val KIND_ACCESSOR_NESTED_PREFIX: String = "\$EnumizeKindAccessor\$"
    val KIND_ACCESSOR_GET: Name = Name.identifier("get")
    const val KIND_ACCESSOR_TOP_LEVEL_PREFIX: String = "\$enumizeKindAccessor\$"

    val LABEL: Name = Name.identifier("label")
    val ENUMISH_COMPANION_PROPERTY: Name = Name.identifier("enumishCompanion")
    val ENUMIZED_CLASS_PROPERTY: Name = Name.identifier("enumizedClass")
    val AS_ENUMISH: Name = Name.identifier("asEnumish")
    val ENTRIES: Name = Name.identifier("entries")
    val VALUE_OF: Name = Name.identifier("valueOf")
    val VALUE_OF_OR_NULL: Name = Name.identifier("valueOfOrNull")
    val ENUMIZED_ROOT_CLASS: Name = Name.identifier("enumizedRootClass")
    val CREATE_ENTRIES: Name = Name.identifier("createEntries")
    val GET_BY_LABEL: Name = Name.identifier("getByLabel")
    val GET_BY_LABEL_OR_NULL: Name = Name.identifier("getByLabelOrNull")
    val VALUE_PARAMETER: Name = Name.identifier("value")
    val TO_STRING: Name = Name.identifier("toString")

    // 手動宣言と衝突しうる生成メンバー。宣言生成と衝突診断が同じ集合を使う。
    // 末端 object は自身が kind も兼ねる（docs/コンパイラプラグイン設計01.md §5.3）
    internal val KIND_MEMBERS = setOf(LABEL, ENUMIZED_CLASS_PROPERTY)
    internal val LEAF_CLASS_MEMBERS = setOf(AS_ENUMISH)
    internal val LEAF_OBJECT_MEMBERS = KIND_MEMBERS + LEAF_CLASS_MEMBERS

    // label カスタマイズの引数名（docs/概要.md §4）: @Enumize の labelCase。CLI オプション名
    // （EnumizeCommandLineProcessor）もこの定数から導出して同名に揃える。
    // @EnumishLabel の value は EnumishCompanion.valueOf の値引数と名前が一致しているだけの
    // 別宣言だが、定数は VALUE_PARAMETER を共用する（ENTRIES と同じ扱い）
    val LABEL_CASE_PARAMETER: Name = Name.identifier("labelCase")
}
