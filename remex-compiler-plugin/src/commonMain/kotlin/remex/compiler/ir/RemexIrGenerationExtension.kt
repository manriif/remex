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
package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import java.io.File

internal class RemexIrGenerationExtension(
    private val sourcePositions: Boolean,
    private val generatedSources: File?
) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        // First, so only the statements the user wrote get a position.
        if (sourcePositions) {
            SourcePositionIrGenerator(pluginContext, generatedSources).generate(moduleFragment)
        }

        // Before the lazy arguments, so a value widened as an argument moves widened.
        WideningIrGenerator(pluginContext).generate(moduleFragment)

        // After the positions, which a moved argument keeps.
        LazyArgumentIrGenerator(pluginContext).generate(moduleFragment)

        // The caches join their objects last, once nothing walks the declarations anymore.
        val caches = AdapterCaches(pluginContext)
        val adapters = AdapterIrGenerator(pluginContext, caches)

        moduleFragment.acceptChildrenVoid(adapters)
        adapters.addCaches()

        ServiceDefaultsIrGenerator(pluginContext).generate(moduleFragment)

        val generated = moduleFragment.generatedDeclarations()

        ClientServiceIrGenerator(pluginContext).generate(generated)
        ClientEnvironmentIrGenerator(pluginContext).generate(generated)
        ServerServiceIrGenerator(pluginContext, caches).generate(generated)
        ServerEnvironmentIrGenerator(pluginContext).generate(generated)
        caches.add()
    }
}
