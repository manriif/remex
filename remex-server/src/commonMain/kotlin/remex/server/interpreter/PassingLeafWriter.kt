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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import remex.internal.session.LayoutLeafWriter
import remex.internal.session.LayoutTable
import remex.internal.value.leavesOfShape
import remex.internal.value.takesNull
import remex.server.adapter.resource
import remex.server.resource.SessionResources
import remex.server.resource.checkResource
import remex.transport.Writer
import kotlin.reflect.KClass

/**
 * Writes what a service function returned straight to the client, when no program read it: the
 * elements of a list, a set or a map leave as the function returned them, without the values that
 * a program would hold.
 *
 * The position of a case leaves as the client numbers it, and a string or a byte array is checked
 * and counted like one that the program holds, as [StackLeafWriter] does.
 */
internal class PassingLeafWriter(
    writer: Writer,
    table: LayoutTable,
    private val invocation: Invocation,
    private val resources: SessionResources,
    private val encoder: LayoutEncoder
) : LayoutLeafWriter(writer, table) {

    private val tables = invocation.host.tables

    override fun case(type: KClass<*>, case: Int): Int = tables.clientCase(type, case)

    override fun knownFields(model: KClass<*>, fields: Int): BooleanArray =
        tables.knownFields(model)

    override fun writeString(value: String) {
        invocation.limits.checkLength(value.length.toLong())
        invocation.allocate { textBytes(value.length) }
        super.writeString(value)
    }

    override fun writeByteArray(value: ByteArray) {
        invocation.limits.checkSize(value.size)
        invocation.allocate { arrayBytes(value.size) }
        super.writeByteArray(value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resource and handle
    ///////////////////////////////////////////////////////////////////////////

    // The session keeps the resource from now on.
    override fun writeResource(value: Any) {
        checkResource(value)
        resource(resources.keep(value).id)
    }

    override fun writeResourceHandle(handle: ResourceHandle<*>) =
        writeResource(resource(handle, Any::class))

    override fun writeHandle(value: Any) = invalid("A handle never leaves the server")

    override fun writeServerHandle(handle: ServerHandle<*>) =
        invalid("A handle never leaves the server")

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    // A value of a type parameter is the leaves that a program gave, which leave by their layouts.
    override fun writeGeneric(value: Any?, shape: Int) {
        val leaves = leavesOfShape(shape)

        if (value == null) {
            return absent(leaves)
        }

        check(value is GenericValue && value.leaves.size == leaves) {
            "A value of a type parameter of a function comes from a program, with its type argument"
        }

        val layouts = checkNotNull(leave(leaves)) { "What a function returned is laid out" }
        encoder.encodeLeaves(writer, value.leaves, layouts)
    }

    // The presence of a value of an argument that does not take the null itself, then the value.
    override fun writeNullableGeneric(value: Any?, shape: Int) {
        if (!takesNull(shape)) {
            writeNullableBoolean(if (value == null) null else true)
        }

        writeGeneric(value, shape)
    }

    // A nullable value of an argument that takes the null itself has no presence.
    override fun absentGeneric(shape: Int, nullable: Boolean) {
        val presence = if (nullable && !takesNull(shape)) 1 else 0
        absent(leavesOfShape(shape) + presence)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Client only
    ///////////////////////////////////////////////////////////////////////////

    override fun absentFlow() = invalid(ONLY_CLIENT)

    override fun absentFlowCollector() = invalid(ONLY_CLIENT)

    override fun absentCallback() = invalid(ONLY_CLIENT)

    override fun <T> writeFlow(
        value: Flow<T>,
        element: (value: T, elements: LeafWriter) -> Unit
    ) = invalid(ONLY_CLIENT)

    override fun <T> writeFlowCollector(
        value: FlowCollector<T>,
        element: (elements: LeafReader) -> T
    ) = invalid(ONLY_CLIENT)

    override fun <F : Function<*>> writeCallback(
        value: F,
        call: suspend (function: F, values: LeafReader, result: LeafWriter) -> Unit
    ) = invalid(ONLY_CLIENT)
}
