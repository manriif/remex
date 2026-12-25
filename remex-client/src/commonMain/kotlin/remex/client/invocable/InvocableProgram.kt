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
package remex.client.invocable

import remex.adapter.Adapter
import remex.client.compiler.SourceFrame
import remex.client.compiler.block.Block
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.SourceCall

internal class InvocableProgram<Environment, Input, Import, Export : Any, Output>(
    invoker: Invoker,
    name: String,
    private val environment: Environment,
    inputAdapter: Adapter<Input, Import>,
    outputAdapter: Adapter<Output, Export>,
    private val build: context(Environment) BlockScope<Export>.(Import) -> Export
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    name = name,
    inputAdapter = inputAdapter,
    outputAdapter = outputAdapter
) {

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<LocalVariable<*>>
    ) {
        val caller = block.frame

        // The body is a frame of its own, called from the statement invoking the program when it
        // runs inside another one.
        block.frame = SourceFrame(SourceCall(name, task = false), null, caller)
        // The body gives its output, or returns it early. Both go through Return.
        block.scoped { Return(build(environment, this, import)) }
        block.frame = caller
    }
}