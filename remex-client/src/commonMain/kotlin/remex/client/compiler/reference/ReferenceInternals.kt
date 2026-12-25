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
@file:Suppress("FunctionName")

package remex.client.compiler.reference

import remex.client.compiler.block.HasOperand
import remex.client.compiler.block.Operand
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.OptionalReference
import remex.reference.Reference
import remex.reference.StringReference

internal interface ReferenceInternal<out R : Reference> : Reference, HasOperand {

    val valueType: ValueType<*>

    fun withOperand(operand: Operand): R

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        @Suppress("UNCHECKED_CAST")
        val <R : Reference> R.referenceImpl: ReferenceInternal<R>
            get() = resolved<ReferenceInternal<*>>() as ReferenceInternal<R>
    }
}

/**
 * The operations of a nullable value, which a non-null builtin has too.
 */
internal interface OptionalOperationsInternal<T> {

    fun IsNull(): BooleanReference

    fun IsNotNull(): BooleanReference

    fun ToString(): StringReference

    fun Equals(other: OptionalReference<T>): BooleanReference

    fun NotEquals(other: OptionalReference<T>): BooleanReference

    fun OrElse(fallback: T): T

    fun OrElse(fallback: OptionalReference<T>): OptionalReference<T>

    fun OrThrow(): T
}

/**
 * A nullable value. Its operand is its check, null when the value is absent.
 * A builtin checks itself, any other value has a presence before its leaves.
 */
internal interface OptionalReferenceInternal<T> :
    OptionalReference<T>,
    OptionalOperationsInternal<T>,
    ReferenceInternal<OptionalReference<T>> {

    val value: T
    val checksItself: Boolean

    // The check combined with the other check, then each leaf with the other leaf.
    fun zip(
        other: OptionalReferenceInternal<*>?,
        combine: (Leaf, Leaf?) -> Operand
    ): OptionalReferenceInternal<T>
}

internal interface BuiltinReferenceInternal<P : BuiltinReference<P>> :
    ReferenceInternal<P>,
    OptionalOperationsInternal<P>,
    BuiltinReference<P> {

    val type: BuiltinType<*, P>

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        @Suppress("UNCHECKED_CAST")
        val <R : BuiltinReference<R>> BuiltinReference<R>.impl: BuiltinReferenceInternal<R>
            get() = resolved<BuiltinReferenceInternal<*>>() as BuiltinReferenceInternal<R>
    }
}

///////////////////////////////////////////////////////////////////////////
// Resolution
///////////////////////////////////////////////////////////////////////////

/**
 * The client creates every reference of a program, so each one is of its implementation.
 */
internal inline fun <reified I> Reference.resolved(): I =
    this as? I ?: error("${this::class.simpleName} is not a reference of the Remex client")
