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
package remex.client.program

import remex.adapter.Adapter
import remex.adapter.UnitAdapter
import remex.client.dsl.BlockScope
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableProgram
import remex.client.invocable.Invoker
import remex.utils.closeable.AtomicCloseableScope
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Environment>(
    private val invoker: Invoker,
    private val environment: Environment
) : ProgramFactory<Environment>,
    AtomicCloseableScope() {

    override fun <Input, Import : Any, Export : Any, Output> creating(
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>,
        build: context(Environment) BlockScope<Export>.(Import) -> Export
    ): Invocable.Provider<Input, Import, Export, Output> = notClosed({ "Factory is closed" }) {
        PropertyDelegateProvider { _, property ->
            val program = InvocableProgram(
                invoker = invoker,
                name = property.name,
                environment = environment,
                inputAdapter = input,
                outputAdapter = output,
                build = build
            )

            ReadOnlyProperty { _, _ ->
                program
            }
        }
    }

    override fun <Export : Any, Output> creating(
        output: Adapter<Output, Export>,
        build: context(Environment) BlockScope<Export>.() -> Export
    ): Invocable.Provider<Unit, Unit, Export, Output> = creating(
        input = UnitAdapter,
        output = output,
        build = { build() }
    )

    override fun <Input, Import : Any> creating(
        input: Adapter<Input, Import>,
        build: context(Environment) BlockScope<Unit>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit> = creating(
        input = input,
        output = UnitAdapter,
        build = build
    )

    override fun creating(
        build: context(Environment) BlockScope<Unit>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = creating(
        input = UnitAdapter,
        output = UnitAdapter,
        build = { build() }
    )
}