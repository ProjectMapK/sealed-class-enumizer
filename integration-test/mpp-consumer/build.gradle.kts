// MPP 純消費側（docs/test/テスト戦略.md §4）。プラグイン未適用の KMP モジュールの
// 共通コードから mpp-producer の生成 API を参照できること（跨モジュール × MPP）を検証する

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins { kotlin("multiplatform") }

group = "io.github.projectmapk"

version = "1.0-SNAPSHOT"

kotlin {
    jvmToolchain(17)

    jvm()
    js { nodejs() }
    wasmJs { nodejs() }
    // wasmWasi のターゲット宣言と実行環境の DSL は KGP でまだ実験的であり、明示的なオプトインを要求する。
    // 実行環境は wasmtime とする（Node.js は Wasm コンポーネントモデルを扱えず、wasmWasi では非推奨）
    @OptIn(ExperimentalWasmDsl::class) wasmWasi { wasmtime() }
    val os = System.getProperty("os.name")
    when {
        os.startsWith("Windows") -> mingwX64()
        os.startsWith("Mac") -> macosArm64()
        else -> linuxX64()
    }

    sourceSets {
        commonMain { dependencies { implementation(project(":mpp-producer")) } }
        commonTest { dependencies { implementation(kotlin("test")) } }
    }
}
