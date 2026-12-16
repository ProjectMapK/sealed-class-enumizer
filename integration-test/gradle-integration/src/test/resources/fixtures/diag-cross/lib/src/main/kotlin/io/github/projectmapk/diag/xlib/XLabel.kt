package io.github.projectmapk.diag.xlib

// docs/test/ケース04-診断.md DIA-43: バイナリから読む場合も default 実装と抽象宣言を区別する
interface XLabel {
    val label: String get() = "default"
}

interface XAbstractLabel {
    val label: String
}
