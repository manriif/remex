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
import remex.adapter.LambdaCall
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import remex.internal.value.leavesOfShape
import remex.internal.value.takesNull
import remex.server.adapter.resourceHandle
import remex.server.adapter.serverHandle
import remex.server.resource.isResource
import kotlin.reflect.KClass

/**
 * Pops values in field order: the arguments of a call from the operand stack, or the leaves of an
 * element. The position of a case comes as the client numbers it, so the session translates it.
 */
internal abstract class StackLeafReader(protected val tables: SessionTables) : LeafReader {

    override fun readBoolean(): Boolean = pop().asBoolean()

    override fun readByte(): Byte = pop().asByte()

    override fun readShort(): Short = pop().asShort()

    override fun readInt(): Int = pop().asInt()

    override fun readLong(): Long = pop().asLong()

    override fun readFloat(): Float = pop().asFloat()

    override fun readDouble(): Double = pop().asDouble()

    override fun readChar(): Char = pop().asChar()

    override fun readString(): String = pop().asString()

    override fun readByteArray(): ByteArray = pop().asByteArray()

    override fun readNullableBoolean(): Boolean? = pop().orNull { asBoolean() }

    override fun readNullableByte(): Byte? = pop().orNull { asByte() }

    override fun readNullableShort(): Short? = pop().orNull { asShort() }

    override fun readNullableInt(): Int? = pop().orNull { asInt() }

    override fun readNullableLong(): Long? = pop().orNull { asLong() }

    override fun readNullableFloat(): Float? = pop().orNull { asFloat() }

    override fun readNullableDouble(): Double? = pop().orNull { asDouble() }

    override fun readNullableChar(): Char? = pop().orNull { asChar() }

    override fun readNullableString(): String? = pop().orNull { asString() }

    override fun readNullableByteArray(): ByteArray? = pop().orNull { asByteArray() }

    override fun readCase(type: KClass<*>): Int = tables.serverCase(type, readInt())

    override fun knownFields(model: KClass<*>, fields: Int): BooleanArray =
        tables.knownFields(model)

    override fun missingField(model: KClass<*>, position: Int): Nothing =
        tables.missingField(model, position)

    ///////////////////////////////////////////////////////////////////////////
    // Resources, collections, sealed values and generic values
    ///////////////////////////////////////////////////////////////////////////

    override fun <T : Any> readResource(type: KClass<T>): T = pop().resource(type)

    override fun <T : Any> readHandle(type: KClass<T>): T = pop().handled(type)

    // The class bound to the marker is checked where a service takes the resource of the handle.
    override fun <T> readResourceHandle(): ResourceHandle<T> =
        resourceHandle(pop().resource(Any::class))

    override fun <T> readServerHandle(): ServerHandle<T> = serverHandle(pop().handled(Any::class))

    override fun <T> readList(element: (elements: LeafReader) -> T): List<T> =
        list(pop(), element)

    override fun <T> readSet(element: (elements: LeafReader) -> T): Set<T> =
        set(pop(), element)

    override fun <K, V> readMap(
        key: (entries: LeafReader) -> K,
        value: (entries: LeafReader) -> V
    ): Map<K, V> = map(pop(), key, value)

    override fun <T> readSealed(
        type: KClass<*>,
        first: Short,
        cases: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T = sealed(pop(), type, first, cases, read)

    override fun <T> readNullableSealed(
        type: KClass<*>,
        first: Short,
        cases: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T? = pop().orNull { sealed(this, type, first, cases, read) }

    // A value of an argument that takes the null itself is null when its first leaf is, like a
    // null Int? given as a T.
    override fun readGeneric(shape: Int): Any? {
        val leaves = List(leavesOfShape(shape)) { pop() }
        val absent = takesNull(shape) && leaves.first() is RuntimeValue.Null

        return if (absent) null else GenericValue(leaves)
    }

    // The leaves of an absent value are read past.
    override fun readNullableGeneric(shape: Int): Any? {
        if (takesNull(shape)) {
            return readGeneric(shape)
        }

        val presence = pop()
        val value = readGeneric(shape)

        return value.takeIf { presence !is RuntimeValue.Null }
    }

    private fun <T> sealed(
        handle: RuntimeValue,
        type: KClass<*>,
        first: Short,
        count: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T {
        val value = resolve<SealedValue>(handle)
        val index = tables.serverCase(type, value.case.toInt()) - first

        if (index !in 0..<count) {
            invalid("Case ${value.case} is not one of the sealed class")
        }

        return value.fields.read { read(index, it) }
    }

    // A collection or a map that came from the client and that no program read is read straight
    // from what came.
    private fun <T> list(handle: RuntimeValue, element: (LeafReader) -> T): List<T> {
        val elements = resolve<List<Element>>(handle)
        val received = (elements as? ReceivedElements)?.read(tables, element)

        return received ?: elements.map { it.read(element) }
    }

    private fun <T> set(handle: RuntimeValue, element: (LeafReader) -> T): Set<T> {
        val elements = resolve<Set<Element>>(handle)
        val received = (elements as? ReceivedSet)?.read(tables, element)

        return received ?: elements.mapTo(LinkedHashSet()) { it.read(element) }
    }

    private fun <K, V> map(
        handle: RuntimeValue,
        key: (LeafReader) -> K,
        value: (LeafReader) -> V
    ): Map<K, V> {
        val held = resolve<Map<Element, Element>>(handle)
        val received = (held as? ReceivedMap)?.read(tables, key, value)

        if (received != null) {
            return received
        }

        val entries = held.entries

        return entries.associateTo(LinkedHashMap(entries.size)) { [entryKey, entryValue] ->
            entryKey.read(key) to entryValue.read(value)
        }
    }

    private inline fun <T> Element.read(element: (LeafReader) -> T): T =
        element(LeavesReader(leaves, tables))

    // A resource is a handle of every marker it extends, held as itself.
    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> RuntimeValue.handled(type: KClass<T>): T {
        val held = asHandle()
        val value = (held as? HeldObject)?.value ?: held.takeIf { it.isResource() }
            ?: invalid("The value is not a handle")

        require(type.isInstance(value)) {
            "The handle does not hold a ${type.simpleName}"
        }

        return value as T
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> RuntimeValue.resource(type: KClass<T>): T {
        val resource = asHandle()

        require(resource.isResource() && type.isInstance(resource)) {
            "The resource is not a ${type.simpleName}"
        }

        return resource as T
    }

    override fun absent(leaves: Int) = repeat(leaves) {
        val _ = pop()
    }

    override fun absentFlow() = absent(leaves = 1)

    // A collector and a callback of the input are each one leaf of the program.
    override fun absentFlowCollector() = absent(leaves = 1)

    override fun absentCallback() = absent(leaves = 1)

    // A nullable value of an argument that takes the null itself has no presence.
    override fun absentGeneric(shape: Int, nullable: Boolean) {
        val presence = if (nullable && !takesNull(shape)) 1 else 0
        absent(leavesOfShape(shape) + presence)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams and lambdas, which only the arguments of a call hold
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> readFlow(element: (elements: LeafReader) -> T): Flow<T> = invalid(NO_STREAM)

    override fun <T> readFlowCollector(
        element: (value: T, results: LeafWriter) -> Unit
    ): FlowCollector<T> = invalid(NO_STREAM)

    override fun <F : Function<*>> readNullableLambda(read: () -> F): F? = invalid(NO_LAMBDA)

    override fun <F : Function<*>> readLambda(
        type: String,
        function: (call: LambdaCall) -> F
    ): F = invalid(NO_LAMBDA)

    override fun <F : Function<*>> readCallback(
        type: String,
        function: (call: LambdaCall) -> F
    ): F = invalid(NO_LAMBDA)

    override fun knowsInput(index: Int, inputs: Int): Boolean = invalid(NO_INPUT)

    protected abstract fun pop(): RuntimeValue
}

internal const val NO_STREAM = "The value holds no flow nor flow collector"
internal const val NO_LAMBDA = "The value holds no lambda nor callback"
internal const val NO_INPUT = "The value is not the input of a function"

/**
 * Pops the arguments of a service function, whose streams live as long as the call.
 */
internal class CallReader(
    stack: ArrayDeque<RuntimeValue>,
    private val streams: CallStreams,
    private val unknownInputs: Int = 0
) : OperandReader(stack, streams.tables) {

    override fun knowsInput(index: Int, inputs: Int): Boolean = index < inputs - unknownInputs

    override fun <T> readFlow(element: (elements: LeafReader) -> T): Flow<T> =
        streams.flow(pop(), element)

    override fun <T> readFlowCollector(
        element: (value: T, results: LeafWriter) -> Unit
    ): FlowCollector<T> = streams.collector(pop(), element)

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    override fun <F : Function<*>> readNullableLambda(read: () -> F): F? {
        if (peek() !is RuntimeValue.Null) {
            return read()
        }

        val _ = pop()
        return null
    }

    override fun <F : Function<*>> readLambda(
        type: String,
        function: (call: LambdaCall) -> F
    ): F {
        val lambda = resolve<Lambda>(pop())
        return lambda.functions.of(type) { function(lambda) }
    }

    override fun <F : Function<*>> readCallback(
        type: String,
        function: (call: LambdaCall) -> F
    ): F {
        val callback = resolve<ClientCallback>(pop())
        return callback.functions.of(type) { function(callback) }
    }
}

/**
 * Pops the leaves of an element of a flow a service function reads.
 * A flow of the element has no leaf. The client lays it out after the others, in field order, and
 * the server opens it from the element. A nullable one is read whatever its presence, which
 * decides whether it is used.
 */
internal class ElementReader(
    leaves: List<RuntimeValue>,
    private val parent: FlowSource.Parent?,
    private val streams: CallStreams
) : LeavesReader(leaves, streams.tables) {

    private var nextStream = 0

    override fun <T> readFlow(element: (elements: LeafReader) -> T): Flow<T> {
        val parent = parent ?: invalid("Only an element of a client flow holds flows")
        val stream = (nextStream++).toShort()

        return streams.flow(FlowSource.Client(stream, parent), element)
    }

    // A flow of the element has no leaf, only its place among the flows of the element.
    override fun absentFlow() {
        nextStream++
    }

    override fun <T> readFlowCollector(
        element: (value: T, results: LeafWriter) -> Unit
    ): FlowCollector<T> = invalid("An element of a flow holds no collector")
}

/**
 * Pops values from the operand stack, the first one on top. The client pushes them in reverse.
 */
internal open class OperandReader(
    private val stack: ArrayDeque<RuntimeValue>,
    tables: SessionTables
) : StackLeafReader(tables) {

    override fun pop(): RuntimeValue = stack.removeLast()

    protected fun peek(): RuntimeValue = stack.last()
}

/**
 * Reads the leaves of an element in field order, without copying them.
 */
internal open class LeavesReader(
    private val leaves: List<RuntimeValue>,
    tables: SessionTables
) : StackLeafReader(tables) {

    private var next = 0

    override fun pop(): RuntimeValue = leaves[next++]
}
