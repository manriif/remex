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
package remex.server.fault

import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.utils.closeable.CloseableScope
import kotlin.reflect.KClass

internal class ServerFaultRegistrarImpl<S>(
    private val serviceId: String,
    private val faults: MutableList<RegisteredFault<*>>,
    private val bindings: MutableList<FaultBinding<*, S>>,
    private val scope: CloseableScope
) : ServerFaultRegistrar<S> {

    override fun <Model : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: LeafReader) -> Model,
        write: (model: Model, results: LeafWriter) -> Unit,
        match: (service: S, throwable: Throwable) -> Model?,
        reconstruct: (service: S, model: Model, cause: Throwable?) -> Throwable
    ) {
        val fault = RegisteredFault.Concrete(
            service = serviceId,
            name = name,
            signature = signature,
            model = model,
            parentModel = parent,
            write = write,
            read = read
        )

        add(fault)
        bindings += FaultBinding(fault, match, reconstruct)
    }

    override fun <Model : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: LeafWriter) -> Unit
    ) {
        add(RegisteredFault.Abstract(serviceId, name, signature, model, parent, write))
    }

    private fun add(fault: RegisteredFault<*>) = scope.notClosed({ "Registrar is closed" }) {
        require(faults.none { it.name == fault.name }) {
            "Service $serviceId declares the fault ${fault.name} twice"
        }

        faults += fault
    }
}
