package io.github.projectmapk.sealedClassEnumizer.compiler.fir

import kotlin.test.Test
import kotlin.test.assertNotNull

// EnumizeOwnerGeneratorPatch はコンパイラ内部の API をリフレクションで引くため、コンパイラ側の
// 改名・移動・シグネチャの変更はコンパイル時に現れない。ビルドに使う Kotlin の版で対象が引けることを
// ここで担保する: Kotlin の版を上げて対象が変わると、このテストが失敗して追随漏れを検知できる
class EnumizeOwnerGeneratorPatchTest {
    @Test
    fun `コンパイラ内部の ownerGenerator の setter を引ける`() {
        assertNotNull(
            EnumizeOwnerGeneratorPatch.setter,
            "コンパイラ内部の ownerGenerator の setter が見つからない（Kotlin 側の変更に追随が必要）",
        )
    }
}
