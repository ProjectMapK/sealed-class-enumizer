import com.vanniktech.maven.publish.GradlePublishPlugin

plugins {
    alias(libs.plugins.kotlin.jvm)
    // java-gradle-plugin と maven-publish を適用し、Plugin Portal への公開（publishPlugins）と
    // sources / javadoc jar の構成も担う
    alias(libs.plugins.gradle.plugin.publish)
    alias(libs.plugins.vanniktech.maven.publish)
    alias(libs.plugins.dokka)
}

kotlin { jvmToolchain(17) }

dependencies {
    compileOnly(libs.kotlin.gradle.plugin.api)
    // DSL の LabelCase と runtime-api の宣言の一致検証（LabelCaseTest）のため、依存はテストにのみ持つ
    testImplementation(project(":sealed-class-enumizer-runtime-api"))
    testImplementation(libs.kotlin.test)
}

tasks.test { useJUnitPlatform() }

// plugin id はコンパイラプラグイン ID と同一とする（値の正はルートの gradle.properties）
val pluginId = providers.gradleProperty("compilerPluginId").get()

gradlePlugin {
    website = providers.gradleProperty("POM_URL")
    vcsUrl = providers.gradleProperty("POM_URL")
    plugins {
        create("sealedClassEnumizer") {
            id = pluginId
            implementationClass =
                "io.github.projectmapk.sealedClassEnumizer.gradle.SealedClassEnumizerGradlePlugin"
            displayName = "Sealed Class Enumizer"
            description =
                "Applies the sealed-class-enumizer Kotlin compiler plugin and adds its runtime API dependency."
            tags = listOf("kotlin", "kotlin-compiler-plugin", "sealed-class", "enum")
        }
    }
}

// Maven Central 公開設定（POM の共通値はルート、モジュール別値は本モジュールの gradle.properties。
// plugin marker の publication も含めて署名・公開の対象になる）
mavenPublishing {
    publishToMavenCentral()
    signAllPublications()
    configure(GradlePublishPlugin())
}

apply(from = rootProject.file("build-tool-common/build-tool-plugin.gradle.kts"))

kotlin.sourceSets.getByName("main").kotlin.srcDir(tasks.named("generateCoordinates"))
