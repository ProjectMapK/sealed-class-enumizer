package io.github.projectmapk.fixtures.scope

import io.github.projectmapk.fixtures.scope.other.Base as OtherBase
import io.github.projectmapk.fixtures.scope.target.Base as DecoyBase
import io.github.projectmapk.fixtures.scope.target.Depot
import io.github.projectmapk.fixtures.scope.target.Holder
import io.github.projectmapk.fixtures.scope.target.Nest
import io.github.projectmapk.fixtures.scope.target.Relic
import io.github.projectmapk.fixtures.scope.target.ShellHost
import io.github.projectmapk.fixtures.scope.target.Tag
import io.github.projectmapk.fixtures.scope.target.VaultRoom
import io.github.projectmapk.fixtures.scope.target.ViaAliasedImport
import io.github.projectmapk.fixtures.scope.target.ViaBuiltinName
import io.github.projectmapk.fixtures.scope.target.ViaCallable
import io.github.projectmapk.fixtures.scope.target.ViaImport
import io.github.projectmapk.fixtures.scope.target.ViaSecondStar
import io.github.projectmapk.fixtures.scope.target.ViaStar
import io.github.projectmapk.fixtures.scope.target.ViaStarPastPrivate
import io.github.projectmapk.fixtures.scope.target.viaCallableTag
import io.github.projectmapk.fixtures.scope.zone.Veiled as ZoneVeiled
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

// raw 追跡スコープ順の競合形（docs/test/ケース01-生成と実行時API.md API-51・API-60）。
// 表記単独形の成立はケース04 DIA-31/32 が正典
class RawTrackingTest {
    // 競合 4 形の優先関係を entries 所属 / 非所属 + コンパイル成立で固定する
    @Test
    fun scopePriorityDecidesMembership() {
        // (1) 明示 import Holder.Base vs 同一 pkg 囮 = import 勝ち → 所属
        assertEquals(listOf("ViaImport"), Holder.Base.Enumish.entries.map { it.label })
        assertSame(Holder.Base.Enumish.valueOf("ViaImport"), ViaImport().asEnumish())

        // (2) scope.other.* star import vs 同一 pkg 囮 = 同一 pkg 勝ち → 非所属。
        // ViaStar は囮 interface の実装としてコンパイル成功している（sealed の同一 pkg 制約により
        // scope.other.Base が勝つ構成はコンパイル不能）
        assertEquals(emptyList(), OtherBase.Enumish.entries)
        val viaStar: Any = ViaStar()
        assertTrue(viaStar is DecoyBase)
        assertFalse(viaStar is Holder.Base)

        // (3) 明示 import vs ホストの内側ネスト同名 = ネスト勝ち → 非所属
        val viaNest: Any = ShellHost.ViaNest()
        assertTrue(viaNest is ShellHost.Base)
        assertFalse(viaNest is Holder.Base)

        // (4) 同名の関数だけを取り込む明示 import vs 同一 pkg 基底 = import は分類子を束縛しない → 所属。
        // 関数としての Tag は import 先へ解決されたままである
        assertEquals(listOf("ViaCallable"), Tag.Enumish.entries.map { it.label })
        assertSame(Tag.Enumish.valueOf("ViaCallable"), ViaCallable().asEnumish())
        assertEquals("tag:x", viaCallableTag())
    }

    // docs/test/ケース01-生成と実行時API.md API-60: 各スコープ段の候補の採否がコンパイラ本体の型解決と
    // 一致する（採れない候補は飛ばして次の候補・次の段へ進む）
    @Test
    fun scopeCandidatesAreAcceptedAsTheCompilerDoes() {
        // (5)(6)(9): 不可視の同名宣言と、続くネスト部を持たない同名クラスは飛ばされる → 所属
        assertEquals(
            listOf(Depot.ViaLowerScope::class, ViaSecondStar::class, ViaStarPastPrivate::class),
            Nest.Veiled.Enumish.entries.map { it.enumizedClass },
        )
        // (7): 外側クラスの superclass が持つ不可視の同名ネストクラスは飛ばされる → 所属
        assertEquals(
            listOf(VaultRoom.ViaPastInherited::class),
            Relic.Enumish.entries.map { it.enumizedClass },
        )

        // (8)(10): 組み込み型と同名の単純名と、エイリアス付き import で star import から外れた名前は
        // 基底を指さない → 非所属。階層に属さないクラスへは何も生成されない
        val viaBuiltinName: Any = ViaBuiltinName()
        val viaAliasedImport: Any = ViaAliasedImport()
        assertTrue(viaBuiltinName is Cloneable)
        assertTrue(viaAliasedImport is ZoneVeiled)
        assertEquals(emptyList(), Nest.Cloneable.Enumish.entries)
        assertEquals(
            emptyList(),
            listOf(viaBuiltinName, viaAliasedImport).flatMap { generatedApiOf(it.javaClass) },
        )
    }

    // プラグインが末端へ生成する宣言（companion と asEnumish）のうち、そのクラスに存在するもの
    private fun generatedApiOf(type: Class<*>): List<String> =
        type.declaredClasses.map { it.name } +
            type.declaredMethods.filter { it.name == "asEnumish" }.map { "${type.name}#${it.name}" }
}
