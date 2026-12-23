package io.github.projectmapk.sealedClassEnumizer

// entries は階層で共有する単一インスタンスであり、呼び出し側からの変更を受け付けない実装で包む。
// 生成コードが組み立てるリストは、JVM ではダウンキャストや Java の API（Collections.sort 等）から
// 要素を書き換えられ、書き換えは以後の entries / valueOf へ及ぶ
internal class EnumishEntries<T>(private val kinds: List<T>) : AbstractList<T>(), RandomAccess {
    override val size: Int
        get() = kinds.size

    override fun get(index: Int): T = kinds[index]
}
