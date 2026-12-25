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
package remex.client.fault

import remex.adapter.ModelAdapter
import remex.adapter.TwinDescriptor
import remex.client.toShortChecking
import remex.utils.closeable.CloseableScope
import kotlin.reflect.KClass

internal class ClientFaultRegistrarImpl(
    private val faults: MutableList<CatchableImpl<*, *>>,
    private val namespace: Short,
    private val scope: CloseableScope
) : ClientFaultRegistrar {

    private fun <T : CatchableImpl<*, *>> add(
        create: (identifier: Short) -> T
    ): T = scope.notClosed({ "Registrar is closed" }) {
        val fault = create(faults.size.toShortChecking())
        faults.add(fault)
        fault
    }

    override fun <Model : Any, Export : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        adapter: ModelAdapter<Model, Export>,
        reconstructor: FaultReconstructor<Model>,
        match: (throwable: Throwable) -> Model?
    ): ConcreteCatchable<Model, Export> = add { identifier ->
        CatchableImpl.Concrete(
            name = name,
            signature = signature,
            namespace = namespace,
            identifier = identifier,
            model = model,
            parent = parent,
            adapter = adapter,
            reconstructor = reconstructor,
            matcher = match
        )
    }

    override fun <Model : Any, Export : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        descriptor: TwinDescriptor<Export>
    ): Catchable<Model, Export> = add { identifier ->
        CatchableImpl.Abstract(
            name = name,
            signature = signature,
            namespace = namespace,
            identifier = identifier,
            model = model,
            parent = parent,
            exportDescriptor = descriptor
        )
    }
}
