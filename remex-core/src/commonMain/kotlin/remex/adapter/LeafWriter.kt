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
package remex.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import kotlin.reflect.KClass

/**
 * Writes the leaves of values in order, each kind of leaf with its own function. The generated
 * code of a model or of a service function writes a value through it, and each side of the wire
 * gives its own writer.
 */
@RemexGeneratedApi
public interface LeafWriter : Leaves {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a `Boolean`.
     */
    public fun writeBoolean(value: Boolean)

    /**
     * Writes a `Byte`.
     */
    public fun writeByte(value: Byte)

    /**
     * Writes a `Short`.
     */
    public fun writeShort(value: Short)

    /**
     * Writes an `Int`.
     */
    public fun writeInt(value: Int)

    /**
     * Writes a `Long`.
     */
    public fun writeLong(value: Long)

    /**
     * Writes a `Float`.
     */
    public fun writeFloat(value: Float)

    /**
     * Writes a `Double`.
     */
    public fun writeDouble(value: Double)

    /**
     * Writes a `Char`.
     */
    public fun writeChar(value: Char)

    /**
     * Writes a `String`.
     */
    public fun writeString(value: String)

    /**
     * Writes a `ByteArray`.
     */
    public fun writeByteArray(value: ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Nullable builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a nullable `Boolean`.
     */
    public fun writeNullableBoolean(value: Boolean?)

    /**
     * Writes a nullable `Byte`.
     */
    public fun writeNullableByte(value: Byte?)

    /**
     * Writes a nullable `Short`.
     */
    public fun writeNullableShort(value: Short?)

    /**
     * Writes a nullable `Int`.
     */
    public fun writeNullableInt(value: Int?)

    /**
     * Writes a nullable `Long`.
     */
    public fun writeNullableLong(value: Long?)

    /**
     * Writes a nullable `Float`.
     */
    public fun writeNullableFloat(value: Float?)

    /**
     * Writes a nullable `Double`.
     */
    public fun writeNullableDouble(value: Double?)

    /**
     * Writes a nullable `Char`.
     */
    public fun writeNullableChar(value: Char?)

    /**
     * Writes a nullable `String`.
     */
    public fun writeNullableString(value: String?)

    /**
     * Writes a nullable `ByteArray`.
     */
    public fun writeNullableByteArray(value: ByteArray?)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes the position of an entry of an enum or of an object of a sealed hierarchy, given as
     * the server numbers the cases of [type], the enum or the root of the hierarchy, as the client
     * numbers them.
     *
     * @throws IllegalStateException if the client does not know the case
     */
    public fun writeCase(type: KClass<*>, case: Int)

    ///////////////////////////////////////////////////////////////////////////
    // Resource and handle
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a resource, which Remex owns from now on and closes once nothing can reach it.
     *
     * @param value an `AutoCloseable`, or a `SuspendCloseable` of the server
     * @throws IllegalArgumentException if the value is neither
     */
    public fun writeResource(value: Any)

    /**
     * Writes the object of a handle, which stays on the server. Remex never closes it.
     */
    public fun writeHandle(value: Any)

    /**
     * Writes the handle of a resource that a model holds. The server writes the resource of its
     * handle, which Remex owns from now on, the client the resource of its session.
     */
    public fun writeResourceHandle(handle: ResourceHandle<*>)

    /**
     * Writes the handle of a server object that a model holds, which only the server writes.
     */
    public fun writeServerHandle(handle: ServerHandle<*>)

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a list. The list itself is kept, and each element is written when a program first
     * reads it.
     */
    public fun <T> writeList(
        value: List<T>,
        element: (value: T, results: LeafWriter) -> Unit
    )

    /**
     * Writes a map. The map itself is kept. Each key is written once a program first reads the
     * map, and each value when a program first reads it.
     */
    public fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: LeafWriter) -> Unit,
        value: (value: V, results: LeafWriter) -> Unit
    )

    /**
     * Writes a set. The set itself is kept, and each element is written once a program first
     * reads the set, since a set finds an element by its hash.
     */
    public fun <T> writeSet(
        value: Set<T>,
        element: (value: T, results: LeafWriter) -> Unit
    )

    /**
     * Writes an array, which is wrapped once, so a program changes its own elements, never the
     * array itself.
     */
    public fun <T> writeArray(
        value: Array<T>,
        element: (value: T, results: LeafWriter) -> Unit
    )

    ///////////////////////////////////////////////////////////////////////////
    // Stream and callback
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a flow of an input, which only the client gives. Its elements are written with
     * [element] as the server collects them.
     */
    public fun <T> writeFlow(
        value: Flow<T>,
        element: (value: T, elements: LeafWriter) -> Unit
    )

    /**
     * Writes a flow collector of an input, which only the client gives. It takes the elements
     * that the server emits, each read with [element].
     */
    public fun <T> writeFlowCollector(
        value: FlowCollector<T>,
        element: (elements: LeafReader) -> T
    )

    /**
     * Writes a callback of an input, which only the client gives. Each time the server calls it
     * back, [call] reads its values, calls the [value] with them and writes its result.
     */
    public fun <F : Function<*>> writeCallback(
        value: F,
        call: suspend (function: F, values: LeafReader, result: LeafWriter) -> Unit
    )

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a value of the sealed hierarchy of [type], by its [case] as the server numbers it. Its
     * fields are written when a program first reads them.
     *
     * @throws IllegalStateException if the client does not know the case
     */
    public fun <T> writeSealed(
        type: KClass<*>,
        case: Short,
        value: T,
        fields: (value: T, results: LeafWriter) -> Unit
    )

    /**
     * Writes `null` for a nullable sealed value, or below an absent model.
     */
    public fun writeNullSealed()

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a value of a type parameter of a function as it was read: the leaves of its type
     * argument, which the [shape] of that argument counts. They are null below an absent model.
     */
    public fun writeGeneric(value: Any?, shape: Int)

    /**
     * Writes a nullable value of a type parameter of a function, like [writeGeneric]: one leaf for
     * a builtin argument, its presence then its leaves for any other.
     */
    public fun writeNullableGeneric(value: Any?, shape: Int)
}
