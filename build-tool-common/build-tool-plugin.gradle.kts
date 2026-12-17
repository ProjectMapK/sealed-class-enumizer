// Gradle / Maven のプラグインへ、ビルドで決まる座標と Kotlin の版判定を同梱する。
// 両者に実行時依存を追加せず、同じクラスパスに載ってもクラス名が衝突しないよう、
// 共通ソースにも各プラグインのパッケージ宣言を付ける
val tool =
    when (project.name) {
        "sealed-class-enumizer-gradle-plugin" -> "gradle"
        "sealed-class-enumizer-maven-plugin" -> "maven"
        else -> error("ビルドツール用のプラグインではありません: ${project.path}")
    }

val kotlinVersion = the<VersionCatalogsExtension>().named("libs").findVersion("kotlin").get()

// Gradle 側は公開オブジェクトであり、自動追加する依存の座標も持つ
val coordinates = buildMap {
    if (tool == "gradle") put("GROUP", project.group.toString())
    put("VERSION", project.version.toString())
    put("KOTLIN_VERSION", kotlinVersion.requiredVersion)
    if (tool == "gradle") {
        put("COMPILER_PLUGIN_ARTIFACT", project(":sealed-class-enumizer-compiler-plugin").name)
        put("RUNTIME_API_ARTIFACT", project(":sealed-class-enumizer-runtime-api").name)
    }
    put("COMPILER_PLUGIN_ID", providers.gradleProperty("compilerPluginId").get())
}

tasks.register("generateCoordinates") {
    val packageName = "io.github.projectmapk.sealedClassEnumizer.$tool"
    val visibility = if (tool == "gradle") "" else "internal "
    val constants = coordinates
    val support = rootProject.file("build-tool-common/src/main/kotlin/KotlinVersionSupport.kt")
    val outputDir = layout.buildDirectory.dir("generated/sources/coordinates/kotlin")
    inputs.property("packageName", packageName)
    inputs.property("visibility", visibility)
    inputs.property("coordinates", constants)
    inputs.file(support).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(outputDir)
    doLast {
        val dir = outputDir.get().dir(packageName.replace('.', '/')).asFile
        dir.mkdirs()
        val header = "// generateCoordinates タスクが生成するファイル（手動編集しない）。\npackage $packageName\n\n"
        dir.resolve("SealedClassEnumizerCoordinates.kt")
            .writeText(
                buildString {
                    append(header)
                    appendLine("${visibility}object SealedClassEnumizerCoordinates {")
                    constants.forEach { (name, value) ->
                        appendLine("    const val $name: String = \"$value\"")
                    }
                    appendLine("}")
                },
            )
        dir.resolve(support.name).writeText(header + support.readText())
    }
}
