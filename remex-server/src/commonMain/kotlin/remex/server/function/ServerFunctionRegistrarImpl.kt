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
import remex.utils.closeable.CloseableScope

internal class ServerFunctionRegistrarImpl<S>(
    private val functions: MutableList<RegisteredFunction<S>>,
    private val scope: CloseableScope
) : ServerFunctionRegistrar<S> {

    private fun add(
        receiver: String?,
        name: String,
        signature: Long,
        bind: (service: S) -> ServerFunction
    ) = scope.notClosed({ "Registrar is closed" }) {
        functions += RegisteredFunction(receiver, name, signature, alias = false, bind)
    }

    override fun alias(signature: Long, alias: Long, unknownInputs: Int) =
        scope.notClosed({ "Registrar is closed" }) {
            val function = functions.single { !it.alias && it.signature == signature }

            functions += RegisteredFunction(function.receiver, function.name, alias, alias = true) {
                when (val bound = function.bind(it)) {
                    is Regular -> ServerFunction.Regular(unknownInputs, bound.call)
                    is Suspend -> ServerFunction.Suspend(unknownInputs, bound.call)
                    is Blocking -> ServerFunction.Blocking(unknownInputs, bound.call)
                }
            }
        }

    override fun register(
        receiver: String?,
        name: String,
        signature: Long,
        call: (service: S, arguments: LeafReader, results: LeafWriter) -> Unit
    ) {
        add(receiver, name, signature) { service ->
            ServerFunction.Regular { arguments, results ->
                call(service, arguments, results)
            }
        }
    }

    override fun register(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: S,
            arguments: LeafReader,
            results: LeafWriter
        ) -> Unit
    ) {
        add(receiver, name, signature) { service ->
            ServerFunction.Suspend { arguments, results ->
                call(service, arguments, results)
            }
        }
    }

    override fun registerBlocking(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: S,
            arguments: LeafReader,
            results: LeafWriter,
            blocking: BlockingCall
        ) -> Unit
    ) {
        add(receiver, name, signature) { service ->
            ServerFunction.Blocking { arguments, results, blocking ->
                call(service, arguments, results, blocking)
            }
        }
    }
}
