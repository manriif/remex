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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.ReferenceInternal
import remex.client.fault.Catchable
import remex.reference.BooleanReference
import remex.reference.OptionalReference
import remex.reference.StringReference

/**
 * A throwable that a program holds, like a Kotlin `Throwable`, such as the one that a `Catch` gets.
 *
 * It gives its message and its cause, tells which fault it is, and narrows to that fault to read
 * its data. A program can throw it again, or pass it as the cause of another fault.
 *
 * ```kotlin
 * Try<Unit> {
 *     Import(file)
 * }.Catch(Throwable) { failure ->
 *     If(failure Is IllegalStateException) {
 *         Echo(failure.Message OrElse Literal("no message"))
 *     }
 *
 *     Throw(failure)
 * }
 * ```
 */
public abstract class ThrowableReference internal constructor() :
    ReferenceInternal<ThrowableReference> {

    /**
     * The message of the throwable, or `null` when it has none.
     */
    public abstract val Message: OptionalReference<StringReference>

    /**
     * The cause of the throwable, or `null` when it has none.
     */
    public abstract val Cause: OptionalReference<ThrowableReference>

    /**
     * Tells whether this throwable is the fault of [fault], or one of its descendants, like
     * Kotlin's `is`.
     */
    public abstract infix fun Is(fault: Catchable<*, *>): BooleanReference

    /**
     * Returns this throwable as the fault of [fault], to read its data, like Kotlin's `as`. It
     * throws a `ClassCastException` when it is not that fault.
     */
    public abstract fun <T> As(fault: Catchable<*, T>): FaultReference<T>

    /**
     * Returns this throwable as the fault of [fault], or `null` when it is not that fault, like
     * Kotlin's `as?`.
     */
    public abstract fun <T> AsOrNull(fault: Catchable<*, T>): OptionalReference<FaultReference<T>>
}

/**
 * A throwable of a known fault, like the one that a `Catch` gets, which gives the [Data] of the
 * fault.
 *
 * @param T the model of the fault
 */
public abstract class FaultReference<T> internal constructor() : ThrowableReference() {

    /**
     * The data of the fault, a model with its fields, as in `failure.Data.Id`.
     */
    public abstract val Data: T
}
