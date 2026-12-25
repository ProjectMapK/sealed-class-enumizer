package io.github.projectmapk.sealedClassEnumizer.compiler

import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi

// サービス登録（META-INF/services）と実装の対応を固定する。
// 登録は実行時にしか効かず、名前がずれても本モジュールのコンパイルは通るため、
// 登録ファイルから引けるクラスをここで実体と突き合わせる
@OptIn(ExperimentalCompilerApi::class)
class EnumizeServiceRegistrationTest {
    private data class Registration(
        val compilerPluginRegistrars: List<Class<*>>,
        val commandLineProcessors: List<Class<*>>,
    )

    @Test
    fun `サービス登録から引ける実装は本プラグインの入口と一致する`() {
        assertEquals(
            Registration(
                compilerPluginRegistrars = listOf(EnumizeCompilerPluginRegistrar::class.java),
                commandLineProcessors = listOf(EnumizeCommandLineProcessor::class.java),
            ),
            Registration(
                compilerPluginRegistrars = registeredClasses(CompilerPluginRegistrar::class.java),
                commandLineProcessors = registeredClasses(CommandLineProcessor::class.java),
            ),
        )
    }

    private fun registeredClasses(service: Class<*>): List<Class<*>> =
        ServiceLoader.load(service).map { it.javaClass }
}
