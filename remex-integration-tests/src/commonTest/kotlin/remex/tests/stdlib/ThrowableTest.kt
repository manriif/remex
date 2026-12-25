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
package remex.tests.stdlib

import remex.client.adapter.adapter
import remex.client.stdlib.dsl.ClassCastException
import remex.client.stdlib.dsl.GetValue
import remex.client.stdlib.dsl.IllegalArgumentException
import remex.client.stdlib.dsl.IllegalStateException
import remex.client.stdlib.dsl.IsEmpty
import remex.client.stdlib.dsl.NoSuchElementException
import remex.client.stdlib.dsl.NoWhenBranchMatchedException
import remex.client.stdlib.dsl.RuntimeException
import remex.client.stdlib.dsl.Throwable
import remex.stdlib.StdlibFaults
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ThrowableTest {

    // Like Kotlin, a caught throwable gives its message and its cause, which is tested and
    // narrowed to a fault with is, as and as?.
    @Test
    fun cause() = roundTrip { client ->
        val cause by client.programs.creating(String.adapter, String.adapter) { text ->
            var found by "none"
            var checks by "none"

            Try<Unit> {
                Try {
                    Throw(IllegalStateException(text))
                }.Catch(IllegalStateException) { throwable ->
                    Throw(IllegalArgumentException(Literal("outer"), cause = throwable))
                }
            }.Catch(IllegalArgumentException) { throwable ->
                val inner by throwable.Cause.OrThrow()

                found = throwable.Message.OrElse(Literal("?")) + "/" +
                        inner.As(IllegalStateException).Data.Message.OrElse(Literal("?"))

                checks = (inner Is RuntimeException).ToString() + "/" +
                        (inner Is NoSuchElementException).ToString() + "/" +
                        inner.AsOrNull(NoSuchElementException).IsNull().ToString() + "/" +
                        inner.Cause.IsNull().ToString()
            }

            found + "/" + checks
        }

        assertEquals("outer/inner/true/false/true/true", cause("inner"))
    }

    // A throwable of the server, caught as any throwable, gives its Kotlin message, and as fails
    // like Kotlin's with a ClassCastException.
    @Test
    fun anyThrowable() = roundTrip { client ->
        val caught by client.programs.creating(String.adapter, String.adapter) { key ->
            var message by "none"
            var cast by "none"

            Try {
                val _ = MapOf(Literal("a") To Literal(1)).GetValue(key)
            }.Catch(Throwable) { throwable ->
                message = throwable.Message.OrElse(Literal("?"))

                Try {
                    val wrong by throwable.As(IllegalStateException)
                    cast = wrong.Message.OrElse(Literal("?"))
                }.Catch(ClassCastException) { _ ->
                    cast = Literal("cast")
                }
            }

            message + "/" + cast
        }

        assertEquals("Key z is missing in the map./cast", caught("z"))
    }

    // The fault of Kotlin's NoWhenBranchMatchedException is created and caught like any other.
    // A direct caller gets what the stdlib rebuilds it to: Kotlin's exception where Kotlin gives
    // it, on the JVM and JS, and a RuntimeException elsewhere.
    @Test
    fun noWhenBranch() = roundTrip { client ->
        val thrown by client.programs.creating(String.adapter, String.adapter) { text ->
            var found by "none"

            If(text.IsEmpty()) {
                Throw(NoWhenBranchMatchedException(Literal("unmatched")))
            }

            Try<Unit> {
                Throw(NoWhenBranchMatchedException(text))
            }.Catch(NoWhenBranchMatchedException) { failure ->
                found = failure.Message.OrElse(Literal("?"))
            }

            found
        }

        val model = remex.stdlib.NoWhenBranchMatchedException("unmatched")
        val rebuilt = object : StdlibFaults {}.noWhenBranchMatchedException(model, cause = null)
        val failure = assertFailsWith<kotlin.RuntimeException> { thrown("") }

        assertEquals("caught", thrown("caught"))
        assertEquals(rebuilt::class, failure::class)
        assertEquals("unmatched", failure.message)
    }
}
