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
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.LeafCodec
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.client.resource.idIn
import remex.client.session.ClientSession
import remex.client.stream.GivenCallback
import remex.client.stream.GivenCollector
import remex.client.stream.GivenFlow
import remex.client.stream.GivenStreams
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import remex.internal.codec.ValueBuffer
import remex.internal.codec.decodeList
import remex.internal.session.LayoutLeafWriter
import remex.internal.session.LayoutTable
import remex.internal.session.Leaf
import remex.internal.session.decodeLeaf
import remex.transport.Writer
import kotlin.reflect.KClass

/**
 * Writes the leaves that the client sends straight to their message, in order: those of an input,
 * of an element of a flow or of a collection, of the result of a callback, or of the data of a
 * fault.
 *
 * The server numbers the cases and skips the fields it does not know itself, so a case and a field
 * are written as the client declares them. A resource is written as its id, by a handle of the
 * [session] only.
 *
 * A flow, a collector and a callback are no leaf. The server asks for each by its place among
 * those of the input, so they are kept apart, in the order they are written.
 *
 * @property streams what the leaves at the top give the server by its place, or `null` where they
 * hold none, like the data of a fault
 */
internal class MessageLeafWriter(
    writer: Writer,
    table: LayoutTable?,
    private val session: ClientSession?,
    var streams: GivenStreams? = null
) : LayoutLeafWriter(writer, table) {

    // An element of a collection or a case holds no flow, collector or callback.
    private fun given(): GivenStreams = checkNotNull(streams.takeIf { depth == 0 }) {
        "Only an input or an element of a flow holds a flow"
    }

    override fun case(type: KClass<*>, case: Int): Int = case

    override fun knownFields(model: KClass<*>, fields: Int): BooleanArray = allKnown(fields)

    ///////////////////////////////////////////////////////////////////////////
    // Resource and handle
    ///////////////////////////////////////////////////////////////////////////

    override fun writeResourceHandle(handle: ResourceHandle<*>) {
        val session = checkNotNull(session) { "A literal cannot hold a resource" }
        resource(handle.idIn(session).id)
    }

    override fun writeServerHandle(handle: ServerHandle<*>) =
        error("A handle never comes from the client")

    override fun writeResource(value: Any) = serverOnly()

    override fun writeHandle(value: Any) = serverOnly()

    ///////////////////////////////////////////////////////////////////////////
    // Stream and callback
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> writeFlow(value: Flow<T>, element: (value: T, elements: LeafWriter) -> Unit) {
        given().flows += GivenFlow(value, element)
    }

    override fun <T> writeFlowCollector(
        value: FlowCollector<T>,
        element: (elements: LeafReader) -> T
    ) {
        given().collectors += GivenCollector(value, element)
    }

    override fun <F : Function<*>> writeCallback(
        value: F,
        call: suspend (function: F, values: LeafReader, result: LeafWriter) -> Unit
    ) {
        given().callbacks += GivenCallback(value, call)
    }

    override fun absentFlow() {
        given().flows += null
    }

    override fun absentFlowCollector() {
        given().collectors += null
    }

    override fun absentCallback() {
        given().callbacks += null
    }

    ///////////////////////////////////////////////////////////////////////////
    // Server only
    ///////////////////////////////////////////////////////////////////////////

    override fun absentGeneric(shape: Int, nullable: Boolean) = serverOnly()

    override fun writeGeneric(value: Any?, shape: Int) = serverOnly()

    override fun writeNullableGeneric(value: Any?, shape: Int) = serverOnly()

    private fun serverOnly(): Nothing = error("Only the server writes this to a program")
}

///////////////////////////////////////////////////////////////////////////
// Encoding
///////////////////////////////////////////////////////////////////////////

/**
 * Writes the data of a fault, as an element whose leaves carry their types.
 */
internal fun <T> LeafCodec<T>.encodeLeaves(writer: Writer, value: T, session: ClientSession?) {
    MessageLeafWriter(writer, table = null, session).element(null) { it.write(value) }
}

/**
 * The leaves of a [value] known when a program is built, which holds no resource.
 */
internal fun <T> LeafCodec<T>.leaves(value: T): List<Leaf?> {
    val written = ValueBuffer()
    encodeLeaves(written, value, session = null)

    return written.reader().decodeList { decodeLeaf() }
}

// Every field known, for a model of any size. A longer array replaces a shorter one, and either
// answers for the model that asked.
private var AllKnown = BooleanArray(16) { true }

/**
 * An array that tells every one of the [fields] of a model known, as the client knows all of its
 * own.
 */
internal fun allKnown(fields: Int): BooleanArray {
    val known = AllKnown

    if (known.size >= fields) {
        return known
    }

    return BooleanArray(fields) { true }.also { AllKnown = it }
}
