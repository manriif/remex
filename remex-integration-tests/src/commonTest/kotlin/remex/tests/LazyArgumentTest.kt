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
package remex.tests

import remex.client.adapter.adapter
import remex.client.stdlib.dsl.Any
import remex.tests.dsl.Bits
import remex.tests.dsl.First
import kotlin.test.Test
import kotlin.test.assertEquals

// A function that an argument calls runs only where Kotlin would run it. First fails on an empty
// text, so a call that runs too early fails the program.
class LazyArgumentTest {

    // The right side of And and Or runs only when the left one does not decide, like && and ||.
    @Test
    fun shortCircuit() = roundTrip { client ->
        val starts by client.programs.creating(String.adapter, String.adapter) { text ->
            val filled by (text.Length GreaterThan Literal(0)) And (First(text) Equals Literal('a'))
            val empty by (text.Length Equals Literal(0)) Or (First(text) Equals Literal('a'))
            val nested by (text.Length GreaterThan Literal(0)) And
                ((First(text) Equals Literal('b')) Or (Bits(text.Length) Equals Literal(2)))

            Return(filled.ToString() + "," + empty.ToString() + "," + nested.ToString())
        }

        assertEquals("false,true,false", starts(""))
        assertEquals("true,true,true", starts("abc"))
        assertEquals("false,false,true", starts("bc"))
    }

    // A condition that calls nothing stays an expression, which a value held with = reads again.
    @Test
    fun pureCondition() = roundTrip { client ->
        val counted by client.programs.creating(Int.adapter, Int.adapter) { limit ->
            var index by 0

            @Suppress("REEVALUATED_REFERENCE")
            val inside = (index LessThan limit) And (index NotEquals Literal(100))

            While(inside) {
                index += Literal(1)
            }

            index
        }

        assertEquals(5, counted(5))
    }

    // A fallback runs only when the value is null, and a transform only when it is not, like ?:
    // and ?.let.
    @Test
    fun nullable() = roundTrip { client ->
        val firsts by client.programs.creating(String.adapter, String.adapter) { text ->
            val present by Optional(Literal('z')) OrElse First(text)
            val presentOptional by Optional(Literal('z')) OrElse Optional(First(text))
            val skipped by Null(String).Let { First(it) }

            val nonEmpty by If(text.Length Equals Literal(0)) {
                Null(String)
            }.Else {
                Optional(text)
            }

            val transformed by nonEmpty.Let { First(it) } OrElse Literal('-')

            Return(
                present.ToString() + presentOptional.ToString() + skipped.ToString() +
                    transformed.ToString()
            )
        }

        val absent by client.programs.creating(String.adapter, String.adapter) { text ->
            val fallback by Null(Char) OrElse First(text)
            val optionalFallback by Null(Char) OrElse Optional(First(text))

            Return(fallback.ToString() + optionalFallback.ToString())
        }

        assertEquals("zznull-", firsts(""))
        assertEquals("zznulla", firsts("abc"))
        assertEquals("aa", absent("abc"))
    }

    // A transform that never gives a value, like one that returns, gives a value that is always
    // null, like the one of x?.let { return it } in Kotlin.
    @Test
    fun returningTransform() = roundTrip { client ->
        val early by client.programs.creating(String.adapter, String.adapter) { text ->
            val nonEmpty by If(text.Length Equals Literal(0)) {
                Null(String)
            }.Else {
                Optional(text)
            }

            val returned by nonEmpty.Let { Return(Literal("returned ") + it) }
            val fallback by returned OrElse First(text + "x")
            val skipped by returned.Let { First(text) }

            Return(
                returned.ToString() + "," + returned.IsNull().ToString() + "," +
                    (returned Equals Null).ToString() + "," + fallback.ToString() + "," +
                    skipped.ToString()
            )
        }

        assertEquals("returned abc", early("abc"))
        assertEquals("null,true,true,x,null", early(""))
    }

    // A While condition calls its functions before each turn, the one of a Do after each turn,
    // after a Continue too.
    @Test
    fun loops() = roundTrip { client ->
        val counted by client.programs.creating(Int.adapter, Int.adapter) { limit ->
            var count by 0
            var turns by 0

            While(Bits(count) LessThan limit) {
                count += Literal(1)
            }

            Do { loop ->
                turns += Literal(1)

                If(turns LessThan Literal(3)) {
                    loop.Continue()
                }

                While(Bits(turns) LessThan limit)
            }

            Return(count * Literal(100) + turns)
        }

        assertEquals(707, counted(3))
    }

    // An ElseIf condition calls its functions only when no branch before it ran.
    @Test
    fun elseIf() = roundTrip { client ->
        val classified by client.programs.creating(String.adapter, String.adapter) { text ->
            val label by If(text.Length Equals Literal(0)) {
                Literal("empty")
            }.ElseIf(First(text) Equals Literal('a')) {
                Literal("a")
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        assertEquals("empty", classified(""))
        assertEquals("a", classified("abc"))
        assertEquals("other", classified("bc"))
    }

    // The condition of a When branch calls its functions only when the program tests the branch,
    // and so do the values of a branch on a subject.
    @Test
    fun whenBranches() = roundTrip { client ->
        val classified by client.programs.creating(String.adapter, String.adapter) { text ->
            val condition by When {
                (text.Length Equals Literal(0)) { Literal("empty") }
                (First(text) Equals Literal('a')) { Literal("a") }
            }.Else {
                Literal("other")
            }

            val subject by When(text) {
                Equals("") { Literal("empty") }
                Equals(First(text).ToString()) { Literal("single") }
            }.Else {
                Literal("longer")
            }

            Return(condition + "," + subject)
        }

        assertEquals("empty,empty", classified(""))
        assertEquals("a,single", classified("a"))
        assertEquals("other,longer", classified("bc"))
    }

    // A condition may call an inline function, a program and a Let, and its lazy arguments run
    // their calls only where Kotlin would, like in a block.
    @Test
    fun whenExpressions() = roundTrip { client ->
        val bits by client.programs.creating(Int.adapter, Int.adapter) { Bits(it) }

        val classified by client.programs.creating(String.adapter, String.adapter) { text ->
            val label by When {
                (text.Length Equals Literal(0)) { Literal("empty") }
                (ListOf(Literal("x"), Literal("y")).Any { it Equals text }) { Literal("listed") }
                (bits(text.Length) Equals Literal(2)) { Literal("two bits") }

                ((text.Length GreaterThan Literal(3)) And (First(text) Equals Literal('a'))) {
                    Literal("long a")
                }

                (Optional(text).Let { First(it) Equals Literal('b') } OrElse Literal(false)) {
                    Literal("b")
                }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        assertEquals("empty", classified(""))
        assertEquals("listed", classified("x"))
        assertEquals("two bits", classified("abc"))
        assertEquals("long a", classified("abcd"))
        assertEquals("b", classified("b"))
        assertEquals("other", classified("zz"))
    }
}
