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

import remex.adapter.LambdaCall
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import remex.internal.session.FlowClosure
import remex.internal.session.Layout
import remex.internal.session.LayoutLeafReader
import remex.internal.session.LayoutTable
import remex.internal.value.ResourceId
import remex.internal.value.leavesOfShape
import remex.internal.value.takesNull
import remex.server.adapter.resourceHandle
import remex.server.adapter.serverHandle
import remex.server.resource.SessionResources
import remex.transport.Reader
import kotlin.reflect.KClass

/**
 * Reads what the client sent straight from what came, for the function that takes it, when no
 * program read it: the elements of a collection, see [ReceivedElements], or the arguments of a
 * direct call, see [DirectCallReader]. No value that a program would hold is made in between.
 *
 * The position of a case comes as the client numbers it, and a resource as its id, which the
 * session resolves, as [StackLeafReader] reads them from the values of a program.
 */
internal open class ReceivedLeafReader(
    reader: Reader,
    private val table: LayoutTable,
    private val tables: SessionTables,
    private val resources: SessionResources,
    layouts: List<Layout>? = null
) : LayoutLeafReader(reader, table, layouts) {

    override fun case(type: KClass<*>, case: Int): Int = tables.serverCase(type, case)

    override fun knownFields(model: KClass<*>, fields: Int): BooleanArray =
        tables.knownFields(model)

    override fun missingField(model: KClass<*>, position: Int): Nothing =
        tables.missingField(model, position)

    ///////////////////////////////////////////////////////////////////////////
    // Resource and handle
    ///////////////////////////////////////////////////////////////////////////

    // The resource of a handle that the session still keeps.
    private fun received(): Any {
        val key = resources.key(ResourceId(resource()))?.takeUnless { it.released }

        return checkNotNull(key) {
            "The resource is closed or belongs to another connection"
        }.resource
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> readResource(type: KClass<T>): T {
        val resource = received()

        require(type.isInstance(resource)) { "The resource is not a ${type.simpleName}" }
        return resource as T
    }

    // A resource is a handle of every marker it extends, held as itself.
    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> readHandle(type: KClass<T>): T {
        val value = received()

        require(type.isInstance(value)) { "The handle does not hold a ${type.simpleName}" }
        return value as T
    }

    override fun <T> readResourceHandle(): ResourceHandle<T> = resourceHandle(received())

    override fun <T> readServerHandle(): ServerHandle<T> = serverHandle(received())

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    // A value of a type parameter is held as the values of its leaves. One of an argument that
    // takes the null itself is null when its first leaf is.
    override fun readGeneric(shape: Int): Any? {
        val layouts = checkNotNull(leave(leavesOfShape(shape))) { "The leaves are laid out" }
        val decoder = LayoutDecoder(table, resources)
        val leaves = decoder.decodeLeaves(reader, layouts)

        decoder.take()?.check()

        val absent = takesNull(shape) && leaves.first() is RuntimeValue.Null
        return if (absent) null else GenericValue(leaves)
    }

    // The leaves of an absent value are read past.
    override fun readNullableGeneric(shape: Int): Any? {
        if (takesNull(shape)) {
            return readGeneric(shape)
        }

        val presence = readNullableBoolean()
        val value = readGeneric(shape)

        return value.takeIf { presence != null }
    }

    // A nullable value of an argument that takes the null itself has no presence.
    override fun absentGeneric(shape: Int, nullable: Boolean) {
        val presence = if (nullable && !takesNull(shape)) 1 else 0
        absent(leavesOfShape(shape) + presence)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams and lambdas, which no element of a list holds
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> flow(
        closure: FlowClosure,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Nothing = invalid(NO_STREAM)

    override fun absentFlow() = invalid(NO_STREAM)

    override fun absentFlowCollector() = invalid(NO_STREAM)

    override fun absentCallback() = invalid(NO_LAMBDA)

    override fun <T> readFlowCollector(
        element: (value: T, results: LeafWriter) -> Unit
    ): Nothing = invalid(NO_STREAM)

    override fun <F : Function<*>> readNullableLambda(read: () -> F): Nothing = invalid(NO_LAMBDA)

    override fun <F : Function<*>> readLambda(
        type: String,
        function: (call: LambdaCall) -> F
    ): Nothing = invalid(NO_LAMBDA)

    override fun <F : Function<*>> readCallback(
        type: String,
        function: (call: LambdaCall) -> F
    ): Nothing = invalid(NO_LAMBDA)

    override fun knowsInput(index: Int, inputs: Int): Boolean = invalid(NO_INPUT)
}

/**
 * Reads the arguments of the function of a direct call straight from the message of its
 * invocation, each by the layout of its input, see [InstalledProgram.directCall]. A message that
 * does not hold them fails the call, like a function that refuses its arguments.
 */
internal class DirectCallReader(
    message: Reader,
    program: InstalledProgram,
    tables: SessionTables,
    resources: SessionResources,
    private val unknownInputs: Int
) : ReceivedLeafReader(message, program.layouts.table, tables, resources, program.inputLayouts) {

    override fun knowsInput(index: Int, inputs: Int): Boolean = index < inputs - unknownInputs
}
