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
import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the faults of a service.
 */
@RemexGeneratedApi
public interface ServerFaultRegistrar<Service> {

    /**
     * Registers a concrete fault.
     *
     * [match] gives the model of a throwable that the fault fits, or `null`. [reconstruct] gives
     * the throwable that a function sees when a stream that it reads fails with the fault. Both
     * get the instance of the service that their session bound.
     */
    public fun <Model : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: LeafReader) -> Model,
        write: (model: Model, results: LeafWriter) -> Unit,
        match: (service: Service, throwable: Throwable) -> Model?,
        reconstruct: (service: Service, model: Model, cause: Throwable?) -> Throwable
    )

    /**
     * Registers an abstract fault, which is caught but never created nor sent. So it is never
     * read, matched nor rebuilt.
     */
    public fun <Model : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: LeafWriter) -> Unit
    )
}
