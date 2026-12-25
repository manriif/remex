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
import remex.internal.value.leavesOfShape
import remex.internal.value.takesNull
import remex.server.adapter.handleValue
import remex.server.adapter.resource
import remex.server.resource.checkResource
import kotlin.reflect.KClass

/**
 * Pushes the results of a service function in order, which the client stores in reverse. The
 * invocation owns a resource it returns. The position of a case leaves as the client numbers it.
 */
internal class StackLeafWriter(
    /**
     * Where the results are pushed.
     */
    var stack: MutableList<RuntimeValue>,
    private val invocation: Invocation
) : LeafWriter {

    override fun writeBoolean(value: Boolean) = push(RuntimeValue.OfBoolean(value))

    override fun writeByte(value: Byte) = push(RuntimeValue.OfByte(value))

    override fun writeShort(value: Short) = push(RuntimeValue.OfShort(value))

    override fun writeInt(value: Int) = push(RuntimeValue.OfInt(value))

    override fun writeLong(value: Long) = push(RuntimeValue.OfLong(value))

    override fun writeFloat(value: Float) = push(RuntimeValue.OfFloat(value))

    override fun writeDouble(value: Double) = push(RuntimeValue.OfDouble(value))

    override fun writeChar(value: Char) = push(RuntimeValue.OfChar(value))

    // A byte array a function returns is checked like one the program builds.
    override fun writeByteArray(value: ByteArray) {
        invocation.limits.checkSize(value.size)
        invocation.allocate { arrayBytes(value.size) }
        push(RuntimeValue.OfByteArray(value))
    }

    override fun writeNullableBoolean(value: Boolean?) = writeOrNull(value, ::writeBoolean)

    override fun writeNullableByte(value: Byte?) = writeOrNull(value, ::writeByte)

    override fun writeNullableShort(value: Short?) = writeOrNull(value, ::writeShort)

    override fun writeNullableInt(value: Int?) = writeOrNull(value, ::writeInt)

    override fun writeNullableLong(value: Long?) = writeOrNull(value, ::writeLong)

    override fun writeNullableFloat(value: Float?) = writeOrNull(value, ::writeFloat)

    override fun writeNullableDouble(value: Double?) = writeOrNull(value, ::writeDouble)

    override fun writeNullableChar(value: Char?) = writeOrNull(value, ::writeChar)

    override fun writeNullableByteArray(value: ByteArray?) = writeOrNull(value, ::writeByteArray)

    // A string a function returns is checked like one the program builds.
    override fun writeString(value: String) {
        invocation.limits.checkLength(value.length.toLong())
        invocation.allocate { textBytes(value.length) }
        stack += RuntimeValue.OfString(value)
    }

    override fun writeNullableString(value: String?) = writeOrNull(value, ::writeString)

    override fun writeCase(type: KClass<*>, case: Int) =
        writeInt(invocation.host.tables.clientCase(type, case))

    override fun knownFields(model: KClass<*>, fields: Int): BooleanArray =
        invocation.host.tables.knownFields(model)

    override fun writeResource(value: Any) {
        checkResource(value)
        invocation.own(value)
        stack += RuntimeValue.OfHandle(value)
    }

    override fun writeHandle(value: Any) {
        stack += RuntimeValue.OfHandle(HeldObject(value))
    }

    override fun writeResourceHandle(handle: ResourceHandle<*>) =
        writeResource(resource(handle, Any::class))

    override fun writeServerHandle(handle: ServerHandle<*>) =
        writeHandle(handleValue(handle, Any::class))

    override fun absent(leaves: Int) = repeat(leaves) {
        stack += RuntimeValue.Null
    }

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

    // A nullable value of an argument that takes the null itself has no presence.
    override fun absentGeneric(shape: Int, nullable: Boolean) {
        val presence = if (nullable && !takesNull(shape)) 1 else 0
        absent(leavesOfShape(shape) + presence)
    }

    // The elements of a returned collection count once made, what they hold once read.
    override fun <T> writeList(
        value: List<T>,
        element: (value: T, results: LeafWriter) -> Unit
    ) {
        invocation.allocate { bytes(value.size, SLOT_BYTES + ELEMENT_BYTES, OBJECT_BYTES) }
        stack += RuntimeValue.OfHandle(ReturnedElements(value, ReturnedItems(element, invocation)))
    }

    override fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: LeafWriter) -> Unit,
        value: (value: V, results: LeafWriter) -> Unit
    ) {
        invocation.allocate { bytes(map.size, ENTRY_BYTES + 2 * ELEMENT_BYTES, OBJECT_BYTES) }

        stack += RuntimeValue.OfHandle(
            ReturnedMap(map, ReturnedItems(key, invocation), ReturnedItems(value, invocation))
        )
    }

    override fun <T> writeSet(
        value: Set<T>,
        element: (value: T, results: LeafWriter) -> Unit
    ) {
        invocation.allocate { bytes(value.size, ENTRY_BYTES + ELEMENT_BYTES, OBJECT_BYTES) }
        stack += RuntimeValue.OfHandle(ReturnedSet(value, ReturnedItems(element, invocation)))
    }

    override fun <T> writeArray(
        value: Array<T>,
        element: (value: T, results: LeafWriter) -> Unit
    ) {
        invocation.allocate { bytes(value.size, SLOT_BYTES + ELEMENT_BYTES, OBJECT_BYTES) }

        val items = ReturnedItems(element, invocation)
        val elements = value.mapTo(ArrayList(value.size)) { item -> Element { items.leaves(item) } }

        stack += RuntimeValue.OfHandle(elements)
    }

    override fun <T> writeSealed(
        type: KClass<*>,
        case: Short,
        value: T,
        fields: (value: T, results: LeafWriter) -> Unit
    ) {
        val client = invocation.host.tables.clientCase(type, case.toInt()).toShort()

        invocation.allocate { OBJECT_BYTES + ELEMENT_BYTES }
        val items = ReturnedItems(fields, invocation)
        stack += RuntimeValue.OfHandle(SealedValue(client, Element { items.leaves(value) }))
    }

    override fun writeNullSealed() {
        stack += RuntimeValue.Null
    }

    // Only a value the program gave has the leaves its type argument reads. A null value, of an
    // argument that takes the null itself or below an absent model, has null leaves.
    override fun writeGeneric(value: Any?, shape: Int) {
        val leaves = leavesOfShape(shape)

        if (value == null) {
            repeat(leaves) { stack += RuntimeValue.Null }
            return
        }

        check(value is GenericValue && value.leaves.size == leaves) {
            "A value of a type parameter of a function comes from a program, with its type argument"
        }

        stack += value.leaves
    }

    // The presence of a value of an argument that does not take the null itself, then the value.
    override fun writeNullableGeneric(value: Any?, shape: Int) {
        if (!takesNull(shape)) {
            stack += if (value == null) RuntimeValue.Null else RuntimeValue.OfBoolean(true)
        }

        writeGeneric(value, shape)
    }

    private fun push(value: RuntimeValue) {
        stack += value
    }

    // Null for an absent value, or what the write pushes.
    private inline fun <T : Any> writeOrNull(value: T?, write: (T) -> Unit) {
        if (value == null) {
            stack += RuntimeValue.Null
        } else {
            write(value)
        }
    }

}

internal const val ONLY_CLIENT = "Only the client writes the flows and the callbacks of an input"
