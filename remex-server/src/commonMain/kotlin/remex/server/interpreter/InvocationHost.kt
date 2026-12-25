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
package remex.server.interpreter

import kotlinx.coroutines.Job
import remex.adapter.LeafReader
import remex.internal.session.Leaf
import remex.server.fault.BoundFaults
import remex.server.fault.RegisteredFault
import remex.server.function.ServerFunction
import remex.server.service.ValueOrder
import remex.transport.Writer

/**
 * What an invocation reaches outside its program.
 */
internal interface InvocationHost {

    /**
     * The concrete faults the session bound to its instances of the services.
     */
    val faults: BoundFaults

    /**
     * How the client declares the enums, the sealed hierarchies and the models that cross.
     */
    val tables: SessionTables

    /**
     * Whether the invocation ended. A lambda it passed then runs as an event, and the client no
     * longer answers its requests.
     */
    val ended: Boolean

    /**
     * Whether the session ended, which expires the lambdas of its programs.
     */
    val expired: Boolean

    /**
     * The job of the session, below which an event run in place leaves its tasks. The end of the
     * session cancels and awaits them.
     */
    val session: Job

    /**
     * The input of the local, which the client sent with the invocation.
     */
    fun import(index: Short): RuntimeValue

    /**
     * The arguments of the function of a direct call, read straight from the message of the
     * invocation, which decoded no input.
     */
    fun arguments(unknownInputs: Int): LeafReader

    suspend fun echo(message: String)

    fun function(namespace: Short, identifier: Short): ServerFunction

    fun fault(namespace: Short, identifier: Short): RegisteredFault<*>

    /**
     * The text of a composite one of the services declares, read from its transfer.
     */
    fun compositeText(key: Long): (LeafReader) -> String

    /**
     * The order that one of the services declares under the key, of a composite or of a model.
     */
    fun order(key: Long): ValueOrder<*>

    /**
     * The most specific fault that fits, among those of the namespace, then of its dependencies,
     * then of the stdlib service. Those of every service are tried for [EVERY_SERVICE], in the
     * order of the environment.
     */
    fun match(throwable: Throwable, namespace: Short?): FaultMatch

    /**
     * The stdlib fault of the model, for a failure that an instruction raises as a fault of its
     * own, since no Kotlin throwable stands for it on every platform.
     */
    fun match(model: Any): FaultMatch

    /**
     * The nearest concrete fault the client knows, from the matched one up, with its leaves.
     */
    fun encode(writer: Writer, match: FaultMatch, invocation: Invocation)

    /**
     * A flow of the client, whose elements the collection reads. A function reads them
     * [straight] from what came, when their layout allows, see [ClientElements.kept].
     */
    suspend fun open(
        collection: Long,
        source: FlowSource.Client,
        straight: Boolean
    ): ClientElements

    suspend fun close(collection: Long)

    /**
     * The session keeps a resource an element holds, the client receives its id.
     * A failing client collector fails here with its fault.
     */
    suspend fun emit(collector: Short, leaves: List<RuntimeValue>)

    /**
     * Emits the element at once when the collector has room for it, like [emit], or gives false.
     */
    fun tryEmit(collector: Short, leaves: List<RuntimeValue>): Boolean

    /**
     * The value of a leaf that the client sent with its type, a resource by its id included.
     */
    fun value(leaf: Leaf?): RuntimeValue

    /**
     * Closes a resource for the program, which the session may keep. Throws the failure of the
     * close. The session then tries again later, like for any resource that refused.
     */
    suspend fun close(resource: Any)

    /**
     * Sends a call of a callback of the client with its values, then waits for its reply.
     */
    suspend fun callback(index: Short, values: List<RuntimeValue>): CallbackReply

    /**
     * Closes the resources an event created and nothing kept.
     */
    suspend fun closeUnkept(resources: List<Any>)
}
