package io.github.projectmapk.ickacc

// companion とネストした末端のアクセサが同じクラスに集まる。改名の影響をこのファイルに絞る
class KaPriv(val v: Int) : KaSi {
    private companion object

    private class First : KaSi
    private object Second : KaSi
}
