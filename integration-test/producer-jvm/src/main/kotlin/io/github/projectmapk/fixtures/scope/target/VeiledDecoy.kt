package io.github.projectmapk.fixtures.scope.target

// 競合形 (5) の囮: 同一 pkg のトップレベルにある private な同名クラス
// （docs/test/ケース01-生成と実行時API.md API-60）。このファイルの外からは見えないため、他ファイルの
// 単純名 Veiled は同一 pkg の段で確定せず、後続の段（star import）で解決される
private class Veiled
