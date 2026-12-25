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
package remex.client.function

import remex.adapter.Adapter
import remex.client.compiler.reference.absent
import remex.client.compiler.reference.holdsNull
import remex.client.compiler.reference.leavesOf
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableFunction
import remex.client.invocable.Invoker
import remex.client.service.RegisteredFunction
import remex.client.toShortChecking
import remex.utils.closeable.CloseableScope
import remex.utils.concurrent.SpinLock

internal class ClientFunctionRegistrarImpl(
    private val invoker: Invoker,
    private val functions: MutableList<RegisteredFunction>,
    private val namespace: Short,
    private val scope: CloseableScope
) : ClientFunctionRegistrar {

    // The identifier of the function, its position among those of the service.
    private fun register(
        receiver: String?,
        name: String,
        signature: Long
    ): Short = scope.notClosed({ "Registrar is closed" }) {
        val identifier = functions.size.toShortChecking()
        functions.add(RegisteredFunction(receiver, name, signature))

        identifier
    }

    override fun <Input, Import : Any, Export : Any, Output> register(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>
    ): Invocable<Input, Import, Export, Output> = InvocableFunction(
        invoker = invoker,
        name = name,
        namespace = namespace,
        identifier = register(receiver, name, signature),
        suspend = suspend,
        importAdapter = input,
        exportAdapter = output
    )

    override fun registerGeneric(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean
    ): GenericFunction = GenericFunctionImpl(name, register(receiver, name, signature), suspend)

    // The invocables of the function share its identifier, one for each set of type arguments.
    private inner class GenericFunctionImpl(
        private val name: String,
        private val identifier: Short,
        private val suspend: Boolean
    ) : GenericFunction {

        private val lock = SpinLock()

        // A direct call builds the program of its invocable, so each set of type arguments keeps
        // its invocable. The adapter of a generic model equals another one of the same
        // arguments, so a call that builds its adapter in place finds its invocable too.
        private val invocables = HashMap<List<Adapter<*, *>>, Invocable<*, *, *, *>>()

        @Suppress("UNCHECKED_CAST")
        override fun <Input, Import : Any, Export : Any, Output> invocable(
            typeArguments: List<Adapter<*, *>>,
            input: Adapter<Input, Import>,
            output: Adapter<Output, Export>
        ): Invocable<Input, Import, Export, Output> = lock.withLock {
            invocables.getOrPut(typeArguments) {
                InvocableFunction(
                    invoker = invoker,
                    name = name,
                    namespace = namespace,
                    identifier = identifier,
                    suspend = suspend,
                    importAdapter = input,
                    exportAdapter = output,
                    shapes = typeArguments.map(::shapeOf)
                )
            }
        } as Invocable<Input, Import, Export, Output>
    }

    // How a value of the type argument crosses, which the server reads it by: the number of its
    // leaves, negative for an argument that takes the null itself.
    private fun shapeOf(adapter: Adapter<*, *>): Int {
        val leaves = leavesOf(absent(adapter)).size
        return if (adapter.holdsNull) -leaves else leaves
    }
}
