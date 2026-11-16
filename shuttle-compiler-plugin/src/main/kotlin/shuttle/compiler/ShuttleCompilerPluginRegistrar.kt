/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package shuttle.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import shuttle.compiler.fir.service.ApiGeneration
import shuttle.compiler.ir.ShuttleIrGenerationExtension
import java.io.File

internal class ShuttleCompilerPluginRegistrar : CompilerPluginRegistrar() {

    override val pluginId: String = ShuttleBuildConfig.COMPILER_PLUGIN_ID
    override val supportsK2: Boolean = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val apiOutput =
            configuration.get(ShuttleOptions.apiOutput)
        val apiSources =
            configuration.getList(ShuttleOptions.apiSources)
        val sourcePositions =
            configuration.get(ShuttleOptions.sourcePositions, false)
        val generatedSources =
            configuration.get(ShuttleOptions.generatedSources)?.let(::File)

        val generation = apiOutput?.let {
            ApiGeneration(output = File(it), sources = apiSources.map(::File))
        }

        FirExtensionRegistrarAdapter.registerExtension(ShuttleFirExtensionRegistrar(generation))
        IrGenerationExtension.registerExtension(
            ShuttleIrGenerationExtension(sourcePositions, generatedSources)
        )
    }
}
