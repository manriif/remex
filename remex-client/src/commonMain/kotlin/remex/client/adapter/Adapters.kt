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
package remex.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.Adapter
import remex.adapter.BuiltinAdapter
import remex.adapter.BuiltinAdapters
import remex.adapter.CollectorAdapter
import remex.adapter.FlowAdapter
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference
import remex.reference.StringReference

/**
 * The adapter of `Boolean` values, for the input or the output of a program, as in
 * `creating(Boolean.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Boolean?`.
 */
public val Boolean.Companion.adapter: BuiltinAdapter<Boolean, BooleanReference>
    get() = BuiltinAdapters.Boolean

/**
 * The adapter of `Byte` values, for the input or the output of a program, as in
 * `creating(Byte.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Byte?`.
 */
public val Byte.Companion.adapter: BuiltinAdapter<Byte, ByteReference>
    get() = BuiltinAdapters.Byte

/**
 * The adapter of `Short` values, for the input or the output of a program, as in
 * `creating(Short.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Short?`.
 */
public val Short.Companion.adapter: BuiltinAdapter<Short, ShortReference>
    get() = BuiltinAdapters.Short

/**
 * The adapter of `Int` values, for the input or the output of a program, as in
 * `creating(Int.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Int?`.
 */
public val Int.Companion.adapter: BuiltinAdapter<Int, IntReference>
    get() = BuiltinAdapters.Int

/**
 * The adapter of `Long` values, for the input or the output of a program, as in
 * `creating(Long.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Long?`.
 */
public val Long.Companion.adapter: BuiltinAdapter<Long, LongReference>
    get() = BuiltinAdapters.Long

/**
 * The adapter of `Float` values, for the input or the output of a program, as in
 * `creating(Float.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Float?`.
 */
public val Float.Companion.adapter: BuiltinAdapter<Float, FloatReference>
    get() = BuiltinAdapters.Float

/**
 * The adapter of `Double` values, for the input or the output of a program, as in
 * `creating(Double.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Double?`.
 */
public val Double.Companion.adapter: BuiltinAdapter<Double, DoubleReference>
    get() = BuiltinAdapters.Double

/**
 * The adapter of `Char` values, for the input or the output of a program, as in
 * `creating(Char.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `Char?`.
 */
public val Char.Companion.adapter: BuiltinAdapter<Char, CharReference>
    get() = BuiltinAdapters.Char

/**
 * The adapter of `String` values, for the input or the output of a program, as in
 * `creating(String.adapter, Int.adapter) { ... }`. Its `nullable` adapts a `String?`.
 */
public val String.Companion.adapter: BuiltinAdapter<String, StringReference>
    get() = BuiltinAdapters.String

/**
 * The adapter of byte arrays, for the input or the output of a program. `ByteArray` has no
 * companion, so it takes this name instead of `ByteArray.adapter`.
 */
public val ByteArrayAdapter: BuiltinAdapter<ByteArray, ByteArrayReference>
    get() = BuiltinAdapters.ByteArray

///////////////////////////////////////////////////////////////////////////
// Streams
///////////////////////////////////////////////////////////////////////////

/**
 * The adapter of a flow of the values of this adapter, for a program that takes or returns a
 * flow, as in `creating(Int.adapter, Summary.flow) { ... }`.
 */
public val <Value, Reference> Adapter<Value, Reference>.flow:
    Adapter<Flow<Value>, FlowReference<Reference>>
    get() = FlowAdapter(this)

/**
 * The adapter of a flow collector of the values of this adapter, which a program emits into.
 */
public val <Value, Reference> Adapter<Value, Reference>.collector:
    Adapter<FlowCollector<Value>, FlowCollectorReference<Reference>>
    get() = CollectorAdapter(this)
