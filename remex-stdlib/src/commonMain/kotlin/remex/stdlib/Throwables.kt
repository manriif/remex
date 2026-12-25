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
package remex.stdlib

import remex.annotation.Fault

// The faults of the Kotlin throwables every client can rebuild, in the Kotlin hierarchy.
// They are named like those throwables, so a service fault extends one like an exception would.
// A file importing them refers to the Kotlin throwables through the kotlin package.

/**
 * The fault of [kotlin.Throwable], which every fault extends.
 *
 * @property message the message of the throwable
 */
@Fault
public open class Throwable(public val message: String?)

///////////////////////////////////////////////////////////////////////////
// Errors
///////////////////////////////////////////////////////////////////////////

/**
 * The fault of [kotlin.Error].
 */
@Fault
public open class Error(message: String?) : Throwable(message)

/**
 * The fault of [kotlin.AssertionError].
 */
@Fault
public open class AssertionError(message: String?) : Error(message)

/**
 * The fault of [kotlin.NotImplementedError].
 */
@Fault
public open class NotImplementedError(message: String?) : Error(message)

///////////////////////////////////////////////////////////////////////////
// Exceptions
///////////////////////////////////////////////////////////////////////////

/**
 * The fault of [kotlin.Exception].
 */
@Fault
public open class Exception(message: String?) : Throwable(message)

/**
 * The fault of [kotlin.text.CharacterCodingException].
 */
@Fault
public open class CharacterCodingException(message: String?) : Exception(message)

/**
 * The fault of [kotlin.RuntimeException].
 */
@Fault
public open class RuntimeException(message: String?) : Exception(message)

/**
 * The fault of [kotlin.ArithmeticException].
 */
@Fault
public open class ArithmeticException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.ClassCastException].
 */
@Fault
public open class ClassCastException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.ConcurrentModificationException].
 */
@Fault
public open class ConcurrentModificationException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.IllegalArgumentException].
 */
@Fault
public open class IllegalArgumentException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.NumberFormatException].
 */
@Fault
public open class NumberFormatException(message: String?) : IllegalArgumentException(message)

/**
 * The fault of [kotlin.IllegalStateException].
 */
@Fault
public open class IllegalStateException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.IndexOutOfBoundsException].
 */
@Fault
public open class IndexOutOfBoundsException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.NoSuchElementException].
 */
@Fault
public open class NoSuchElementException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.NoWhenBranchMatchedException], which a `When` that covers every case throws
 * when its subject matches none of them.
 */
@Fault
public open class NoWhenBranchMatchedException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.NullPointerException].
 */
@Fault
public open class NullPointerException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlin.UnsupportedOperationException].
 */
@Fault
public open class UnsupportedOperationException(message: String?) : RuntimeException(message)
