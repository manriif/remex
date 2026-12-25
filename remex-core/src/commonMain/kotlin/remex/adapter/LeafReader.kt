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
 * Reads the leaves of values in the order they were written, each kind of leaf with its own
 * function. The generated code of a model or of a service function reads a value through it, and
 * each side of the wire gives its own reader.
 */
@RemexGeneratedApi
public interface LeafReader : Leaves {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a `Boolean`.
     */
    public fun readBoolean(): Boolean

    /**
     * Reads a `Byte`.
     */
    public fun readByte(): Byte

    /**
     * Reads a `Short`.
     */
    public fun readShort(): Short

    /**
     * Reads an `Int`.
     */
    public fun readInt(): Int

    /**
     * Reads a `Long`.
     */
    public fun readLong(): Long

    /**
     * Reads a `Float`.
     */
    public fun readFloat(): Float

    /**
     * Reads a `Double`.
     */
    public fun readDouble(): Double

    /**
     * Reads a `Char`.
     */
    public fun readChar(): Char

    /**
     * Reads a `String`.
     */
    public fun readString(): String

    /**
     * Reads a `ByteArray`.
     */
    public fun readByteArray(): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Nullable builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a nullable `Boolean`.
     */
    public fun readNullableBoolean(): Boolean?

    /**
     * Reads a nullable `Byte`.
     */
    public fun readNullableByte(): Byte?

    /**
     * Reads a nullable `Short`.
     */
    public fun readNullableShort(): Short?

    /**
     * Reads a nullable `Int`.
     */
    public fun readNullableInt(): Int?

    /**
     * Reads a nullable `Long`.
     */
    public fun readNullableLong(): Long?

    /**
     * Reads a nullable `Float`.
     */
    public fun readNullableFloat(): Float?

    /**
     * Reads a nullable `Double`.
     */
    public fun readNullableDouble(): Double?

    /**
     * Reads a nullable `Char`.
     */
    public fun readNullableChar(): Char?

    /**
     * Reads a nullable `String`.
     */
    public fun readNullableString(): String?

    /**
     * Reads a nullable `ByteArray`.
     */
    public fun readNullableByteArray(): ByteArray?

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads the position of an entry of an enum or of an object of a sealed hierarchy, as the
     * server numbers the cases of [type], the enum or the root of the hierarchy.
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    public fun readCase(type: KClass<*>): Int

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Fails the read of the field at [position] of the [model], which the client does not
     * know and which has no default.
     *
     * @throws IllegalArgumentException always
     */
    public fun missingField(model: KClass<*>, position: Int): Nothing

    ///////////////////////////////////////////////////////////////////////////
    // Resource and handle
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a resource that the server keeps, which the client passed by its handle.
     *
     * @throws IllegalArgumentException if the resource is not of [type], the type bound to the
     * marker of the handle
     */
    public fun <T : Any> readResource(type: KClass<T>): T

    /**
     * Reads the object of a handle that a program passed, of [type], the type bound to the marker
     * of the handle.
     */
    public fun <T : Any> readHandle(type: KClass<T>): T

    /**
     * Reads the handle of a resource that a model holds. The server gives the handle of the
     * resource that it keeps, the client the one of its session.
     */
    public fun <T> readResourceHandle(): ResourceHandle<T>

    /**
     * Reads the handle of a server object that a model holds, which only the server gives.
     */
    public fun <T> readServerHandle(): ServerHandle<T>

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a list, which came whole, its elements read like those of a flow.
     */
    public fun <T> readList(element: (elements: LeafReader) -> T): List<T>

    /**
     * Reads a set, which came whole, its elements read with [element].
     */
    public fun <T> readSet(element: (elements: LeafReader) -> T): Set<T>

    /**
     * Reads a map, which came whole as its entries, each read as a key then a value.
     */
    public fun <K, V> readMap(
        key: (entries: LeafReader) -> K,
        value: (entries: LeafReader) -> V
    ): Map<K, V>

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a value of the sealed hierarchy of [type] with [read], given the index of its case
     * among the [cases] that start at [first], as the server numbers them.
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    public fun <T> readSealed(
        type: KClass<*>,
        first: Short,
        cases: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T

    /**
     * Reads a nullable value of a sealed hierarchy, like [readSealed].
     */
    public fun <T> readNullableSealed(
        type: KClass<*>,
        first: Short,
        cases: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T?

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a value of a type parameter of a function: the leaves of its type argument, which the
     * [shape] of that argument counts. The server holds them without knowing their type, equal to
     * another value when all its leaves are. It is `null` for an absent one.
     */
    public fun readGeneric(shape: Int): Any?

    /**
     * Reads a nullable value of a type parameter of a function, like [readGeneric]: one leaf for a
     * builtin argument, its presence then its leaves for any other.
     */
    public fun readNullableGeneric(shape: Int): Any?

    ///////////////////////////////////////////////////////////////////////////
    // Stream
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a flow, valid until the function returns. Each collection reads the source anew. A
     * flow of an element is read while its element is the current one.
     */
    public fun <T> readFlow(element: (elements: LeafReader) -> T): Flow<T>

    /**
     * Reads a flow collector, valid until the function returns. Each emission waits until it is
     * taken.
     */
    public fun <T> readFlowCollector(
        element: (value: T, results: LeafWriter) -> Unit
    ): FlowCollector<T>

    ///////////////////////////////////////////////////////////////////////////
    // Lambda
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a nullable lambda with [read], or gives `null` when the program passes none.
     */
    public fun <F : Function<*>> readNullableLambda(read: () -> F): F?

    /**
     * Reads the lambda that the program passes, as the function that [function] makes of its
     * call, once. That function, of any arity, passes its values on and returns what the call
     * reads. Every call that passes the same lambda gets the same function of the [type], named
     * by its classes.
     */
    public fun <F : Function<*>> readLambda(
        type: String,
        function: (call: LambdaCall) -> F
    ): F

    /**
     * Reads a callback of the client that the program passes. It is called back like a lambda,
     * and each call is a round trip to the client.
     */
    public fun <F : Function<*>> readCallback(
        type: String,
        function: (call: LambdaCall) -> F
    ): F

    /**
     * Whether the client sends the input at [index] of the [inputs] that the function declares.
     * An older client may lack the last parameters that have defaults, which then take them.
     */
    public fun knowsInput(index: Int, inputs: Int): Boolean
}
