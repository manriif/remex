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
import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the faults of a client service. The generated stub of the service calls it.
 */
@RemexGeneratedApi
public interface ClientFaultRegistrar {

    /**
     * Registers a concrete fault, which the client rebuilds when it receives it, and sends when a
     * stream that it feeds fails, so [adapter] carries it both ways. The matcher gives null for a
     * throwable that the fault does not fit.
     */
    public fun <Model : Any, Export : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        adapter: ModelAdapter<Model, Export>,
        reconstructor: FaultReconstructor<Model>,
        match: (throwable: Throwable) -> Model?
    ): ConcreteCatchable<Model, Export>

    /**
     * Registers an abstract fault, which programs catch but which never crosses on its own, so it
     * is neither converted, rebuilt nor matched.
     */
    public fun <Model : Any, Export : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        descriptor: TwinDescriptor<Export>
    ): Catchable<Model, Export>
}