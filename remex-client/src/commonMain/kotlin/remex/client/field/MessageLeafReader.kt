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
package remex.client.field

import kotlinx.coroutines.flow.Flow
import remex.adapter.LambdaCall
import remex.adapter.LeafCodec
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.client.invocable.ReturnedFlows
import remex.client.resource.SessionResourceHandle
import remex.client.session.ClientSession
import remex.handle.ResourceHandle
import remex.internal.session.FlowClosure
import remex.internal.session.Layout
import remex.internal.session.LayoutLeafReader
import remex.internal.session.LayoutTable
import remex.internal.value.ResourceId
import remex.transport.Reader
import kotlin.reflect.KClass

/**
 * Reads the leaves that the client receives straight from their message, in order: those of an
 * output, of an element of a flow or of a collection, of the values of a callback, or of the data
 * of a fault.
 *
 * The server numbers the cases as the client does and sends every field that the client knows, so
 * a case and a field are read as they come. A resource becomes a handle of the [session], which
 * only accepts its own. A flow collects through the program that returned it.
 *
 * @param layouts the layout of each leaf at the top, or `null` when the leaves carry their types
 * @property session the session that the leaves came through, or `null` for the data of a fault,
 * which holds no resource
 * @property flows the flows of the execution, or `null` for the data of a fault, which holds none
 */
internal class MessageLeafReader(
    reader: Reader,
    private val table: LayoutTable?,
    layouts: List<Layout>?,
    private val session: ClientSession?,
    private val flows: ReturnedFlows?
) : LayoutLeafReader(reader, table, layouts) {

    override fun case(type: KClass<*>, case: Int): Int = case

    override fun knownFields(model: KClass<*>, fields: Int): BooleanArray = allKnown(fields)

    override fun missingField(model: KClass<*>, position: Int): Nothing =
        error("The server sends every field of ${model.simpleName} that the client knows")

    // A flow of an output is one of its leaves.
    override fun absentFlow() = absent(1)

    @Suppress("UNCHECKED_CAST")
    override fun <T> readResourceHandle(): ResourceHandle<T> {
        val session = checkNotNull(session) { "A fault cannot hold a resource" }
        return SessionResourceHandle<Any>(ResourceId(resource()), session) as ResourceHandle<T>
    }

    override fun <T> readServerHandle(): Nothing = error("A handle never leaves the server")

    override fun <T> flow(
        closure: FlowClosure,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Flow<T> {
        val flows = checkNotNull(flows) { "A fault cannot hold a flow" }
        val table = checkNotNull(table) { "A fault cannot hold a flow" }

        return flows.flow(closure, table, element, read)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Server only
    ///////////////////////////////////////////////////////////////////////////

    override fun absentFlowCollector() = serverOnly()

    override fun absentCallback() = serverOnly()

    override fun absentGeneric(shape: Int, nullable: Boolean) = serverOnly()

    override fun <T : Any> readResource(type: KClass<T>): Nothing = serverOnly()

    override fun <T : Any> readHandle(type: KClass<T>): Nothing = serverOnly()

    override fun readGeneric(shape: Int): Nothing = serverOnly()

    override fun readNullableGeneric(shape: Int): Nothing = serverOnly()

    override fun <T> readFlowCollector(
        element: (value: T, results: LeafWriter) -> Unit
    ): Nothing = serverOnly()

    override fun <F : Function<*>> readNullableLambda(read: () -> F): Nothing = serverOnly()

    override fun <F : Function<*>> readLambda(
        type: String,
        function: (call: LambdaCall) -> F
    ): Nothing = serverOnly()

    override fun <F : Function<*>> readCallback(
        type: String,
        function: (call: LambdaCall) -> F
    ): Nothing = serverOnly()

    override fun knowsInput(index: Int, inputs: Int): Nothing = serverOnly()

    private fun serverOnly(): Nothing = error("Only the server reads this from a program")
}

///////////////////////////////////////////////////////////////////////////
// Decoding
///////////////////////////////////////////////////////////////////////////

/**
 * Reads a value from a received message, each of its leaves laid out by the layout at its place
 * in [layouts].
 */
internal fun <T> LeafCodec<T>.decode(
    reader: Reader,
    layouts: List<Layout>,
    table: LayoutTable,
    session: ClientSession,
    flows: ReturnedFlows
): T = MessageLeafReader(reader, table, layouts, session, flows).read()

/**
 * Reads the data of a fault, whose leaves carry their types and never hold a resource nor a flow.
 */
internal fun <T> LeafCodec<T>.decodeLeaves(reader: Reader): T =
    MessageLeafReader(reader, table = null, layouts = null, session = null, flows = null).read()
