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
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SubjectWhenTest {

    // A branch takes the values it equals, as Kotlin values or references, or a range.
    @Test
    fun ints() = roundTrip { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val label by When(value) {
                Equals(1, 2) { Literal("small") }
                In(3..9) { Literal("digit") }
                Equals(value * Literal(1)) { Literal("itself") }
            }.Else {
                Literal("never")
            }

            Return(label)
        }

        assertEquals("small", labels(2))
        assertEquals("digit", labels(7))
        assertEquals("itself", labels(42))
    }

    // A nullable subject takes a branch of Null, like Kotlin's null ->, and no range holds null.
    @Test
    fun nullables() = roundTrip { client ->
        val labels by client.programs.creating(Int.adapter.nullable, String.adapter) { value ->
            val label by When(value) {
                Equals(Null) { Literal("none") }
                Equals(0) { Literal("zero") }
                In(1..9) { Literal("digit") }
            }.Else {
                Literal("many")
            }

            val flag by When(value.Let { it GreaterThan Literal(5) }) {
                Equals(true) { Literal("big") }
                Equals(Null) { Literal("unknown") }
            }.Else {
                Literal("small")
            }

            Return(label + "," + flag)
        }

        assertEquals("none,unknown", labels(null))
        assertEquals("zero,small", labels(0))
        assertEquals("digit,big", labels(7))
        assertEquals("many,big", labels(42))
    }

    // A long takes Kotlin longs and ranges, and a subject computed from the input.
    @Test
    fun longs() = roundTrip { client ->
        val sizes by client.programs.creating(Long.adapter, String.adapter) { value ->
            val size by When(value * Literal(1000L)) {
                In(0L..999L) { Literal("bytes") }
                In(1_000L..999_999L) { Literal("kilobytes") }
            }.Else {
                Literal("large")
            }

            Return(size)
        }

        assertEquals("bytes", sizes(0))
        assertEquals("kilobytes", sizes(5))
        assertEquals("large", sizes(1000))
    }

    // Strings and chars, a char taking ranges too.
    @Test
    fun stringsAndChars() = roundTrip { client ->
        val kinds by client.programs.creating(String.adapter, String.adapter) { text ->
            val word by When(text) {
                Equals("yes", "y") { Literal("agreed") }
                Equals("no") { Literal("refused") }
            }.Else {
                Literal("unknown")
            }

            val initial by When(text[Literal(0)]) {
                In('a'..'m') { Literal("first half") }
                Equals('y', 'z') { Literal("end") }
            }.Else {
                Literal("other")
            }

            Return(word + Literal(", ") + initial)
        }

        assertEquals("agreed, end", kinds("yes"))
        assertEquals("unknown, first half", kinds("maybe"))
        assertEquals("refused, other", kinds("no"))
    }

    // A branch takes several ranges or collections, like Kotlin's in a..b, in c ->.
    @Test
    fun rangesAndCollections() = roundTrip { client ->
        val grades by client.programs.creating(Double.adapter, String.adapter) { score ->
            val names by ListOf(Literal("bob"), Literal("cy"))

            val grade by When(score) {
                In(0.0..4.9, 9.5..10.0) { Literal("extreme") }
                In(5.0..9.4) { Literal("middle") }
            }.Else {
                Literal("invalid")
            }

            val name by When(Literal("cy")) {
                In(names) { Literal("known") }
                In("a".."m") { Literal("early") }
            }.Else {
                Literal("unknown")
            }

            Return(grade + Literal(", ") + name)
        }

        assertEquals("extreme, known", grades(2.0))
        assertEquals("middle, known", grades(7.0))
        assertEquals("invalid, known", grades(11.0))
    }

    // A Boolean has two values, so a when that takes both gives its value without an else, like
    // Kotlin's. Only the Kotlin values count, since a reference may hold either.
    @Test
    fun booleans() = roundTrip { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val large by value GreaterThan Literal(5)

            val label by When(large) {
                Equals(true) { Literal("large") }
                Equals(false) { Literal("small") }
            }

            When(value Equals Literal(0)) {
                Equals(true, false) { Echo("covered") }
            }

            Return(label)
        }

        // The compiler reports the branches that the source shows, so a Kotlin loop writes one
        // of these, which only the client then checks.
        val uncovered by client.programs.creating(Int.adapter, String.adapter) { value ->
            val large by value GreaterThan Literal(5)

            val label by When(large) {
                listOf(true).forEach { Equals(it) { Literal("large") } }
                Equals(Literal(false)) { Literal("small") }
            }

            Return(label)
        }

        val missing = assertFailsWith<IllegalStateException> { uncovered(0) }

        assertEquals("large", labels(7))
        assertEquals("small", labels(2))

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for false, or an Else",
            missing.message
        )
    }

    // A branch with a guard is tested in its place, on a value, a reference, a range, a
    // collection or null, and an ElseIf tests a condition alone.
    @Test
    fun guards() = roundTrip { client ->
        val labels by client.programs.creating(Int.adapter.nullable, String.adapter) { value ->
            val strict by value.Let { it GreaterThan Literal(100) } OrElse Literal(true)
            val known by ListOf(Literal(7), Literal(8))

            val label by When(value) {
                Equals(Null).If(strict) { Literal("none at all") }
                Equals(0).If(strict) { Literal("never") }
                Equals(0) { Literal("zero") }
                In(known).If(!strict) { Literal("known") }
                In(1..9).If(!strict) { Literal("digit") }
                Equals(Literal(500)).If(strict) { Literal("five hundred") }
                ElseIf(strict) { Literal("strict") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        val words by client.programs.creating(String.adapter, String.adapter) { word ->
            val long by word.Length GreaterThan Literal(3)

            val label by When(word) {
                Equals("stop").If(long) { Literal("stop!") }
                In("a".."m").If(long) { Literal("long early") }
                In("a".."m") { Literal("early") }
            }.Else {
                Literal("late")
            }

            Return(label)
        }

        assertEquals("none at all", labels(null))
        assertEquals("zero", labels(0))
        assertEquals("known", labels(7))
        assertEquals("digit", labels(3))
        assertEquals("five hundred", labels(500))
        assertEquals("strict", labels(200))
        assertEquals("other", labels(42))
        assertEquals("stop!", words("stop"))
        assertEquals("long early", words("alpha"))
        assertEquals("early", words("ab"))
        assertEquals("late", words("zeta"))
    }

    // A guard follows several values, references, ranges or collections, which Kotlin's when
    // cannot write. The branch is taken when any of them matches and the guard holds.
    @Test
    fun guardedSeveral() = roundTrip { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val large by value GreaterThan Literal(50)
            val fours by ListOf(Literal(4))
            val sixes by ListOf(Literal(6))

            val label by When(value) {
                Equals(1, 2, 60).If(large) { Literal("picked") }
                Equals(Literal(1), Literal(70)).If(!large) { Literal("reference") }
                In(3..5, 80..90).If(large) { Literal("range") }
                In(fours, sixes).If(!large) { Literal("listed") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        assertEquals("picked", labels(60))
        assertEquals("reference", labels(1))
        assertEquals("range", labels(85))
        assertEquals("listed", labels(4))
        assertEquals("listed", labels(6))
        assertEquals("other", labels(2))
        assertEquals("other", labels(70))
    }
}
