package io.github.projectmapk.fixtures.scope.zone

// 基底と同名の非 sealed interface（docs/test/ケース01-生成と実行時API.md API-60 競合形 (10) の解決先）。
// パッケージ名は、star import の並びで scope.target.Nest.* より後ろに来るものにしている
// （整形は import を辞書順に並べる。除外されるべき候補が先頭側に来る並びで検証する）
interface Veiled
