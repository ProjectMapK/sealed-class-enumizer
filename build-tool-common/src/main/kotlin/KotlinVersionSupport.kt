// 対応外の Kotlin への適用を警告するための版判定。サポートはマイナー一致とする（同一 <major>.<minor>
// ならパッチ・プレリリースの差は対応内。版形式 <KotlinVersion>-<自版> の下で、成果物は対応マイナーの
// 全パッチへ同一物を配るため）
internal object KotlinVersionSupport {
    // 非互換の実害はコンパイル時に顕在化するため、原因を示す警告に留める
    fun warningFor(appliedKotlinVersion: String?, projectName: String?): String? {
        if (appliedKotlinVersion == null) return null
        val supported = SealedClassEnumizerCoordinates.KOTLIN_VERSION
        if (isSupported(appliedKotlinVersion, supported)) return null
        return "sealed-class-enumizer ${SealedClassEnumizerCoordinates.VERSION} targets Kotlin " +
            "$supported and is not verified against Kotlin $appliedKotlinVersion applied to " +
            "$projectName. Compilation may fail; use the plugin version matching your Kotlin version."
    }

    fun isSupported(appliedKotlinVersion: String, supportedKotlinVersion: String): Boolean =
        majorMinorOf(appliedKotlinVersion) == majorMinorOf(supportedKotlinVersion)

    private fun majorMinorOf(version: String): String = version.split('.').take(2).joinToString(".")
}
