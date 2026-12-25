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
package remex.server.function

import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.annotation.RemexGeneratedApi

/**
 * Registers the functions of a service. A call gets the instance of the service that its session
 * bound.
 *
 * The receiver of each function is the name of the type that the function belongs to, or `null`
 * for a function of the service itself.
 */
@RemexGeneratedApi
public interface ServerFunctionRegistrar<Service> {

    /**
     * Registers a regular function, called without suspending.
     */
    public fun register(
        receiver: String?,
        name: String,
        signature: Long,
        call: (
            service: Service,
            arguments: LeafReader,
            results: LeafWriter
        ) -> Unit
    )

    /**
     * Registers a suspend function.
     */
    public fun register(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: Service,
            arguments: LeafReader,
            results: LeafWriter
        ) -> Unit
    )

    /**
     * Registers [alias], the signature of the function of [signature] as an older client knows
     * it, without its [unknownInputs] last inputs, which have defaults.
     */
    public fun alias(signature: Long, alias: Long, unknownInputs: Int)

    /**
     * Registers a blocking function, whose call runs its implementation through [BlockingCall].
     */
    public fun registerBlocking(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: Service,
            arguments: LeafReader,
            results: LeafWriter,
            blocking: BlockingCall
        ) -> Unit
    )
}
