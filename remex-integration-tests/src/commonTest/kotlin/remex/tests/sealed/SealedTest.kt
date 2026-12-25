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
package remex.tests.sealed

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.reference.DeferredReference
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.Last
import remex.reference.ListReference
import remex.reference.SealedReference
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.sealed.dsl.Describe
import remex.tests.sealed.dsl.Eval
import remex.tests.sealed.dsl.InvalidValue
import remex.tests.sealed.dsl.Parse
import remex.tests.sealed.dsl.Perimeter
import remex.tests.sealed.dsl.Present
import remex.tests.sealed.dsl.Reject
import remex.tests.sealed.dsl.Series
import remex.tests.sealed.dsl.Sparse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class SealedTest {

    // A sealed value crosses as its case, an object case as the object itself.
    @Test
    fun directCalls() = sealed { client ->
        assertEquals("integer 3", client.describe(SqlValue.Integer(3)))
        assertEquals("text a", client.describe(SqlValue.Text("a")))
        assertEquals("null", client.describe(SqlValue.Null))

        assertEquals(2.5, assertIs<SqlValue.Real>(client.parse("2.5")).value)
        assertEquals("x", assertIs<SqlValue.Text>(client.parse("x")).value)
        assertSame(SqlValue.Null, client.parse("null"))
    }

    // Output models hold sealed values, in lists and nullable fields too.
    @Test
    fun outputModels() = sealed { client ->
        val row = client.rowOf(5)
        val described = row.values.map { client.describe(it) }

        assertEquals(listOf("integer 0", "real 1.5", "text t2", "null", "integer 4"), described)
        assertEquals(0, assertIs<SqlValue.Integer>(row.first).value)
        assertNull(client.rowOf(0).first)
    }

    // Flows of sealed values cross both ways.
    @Test
    fun flows() = sealed { client ->
        assertEquals(listOf("0", "1.5", "t2"), client.values(3).toList().map(::text))

        val values = flowOf(
            SqlValue.Integer(2),
            SqlValue.Real(5.5),
            SqlValue.Text("x"),
            SqlValue.Null
        )

        assertEquals(7.5, client.sum(values))
    }

    // Programs test values against a case or a sealed class, and pass them to functions.
    @Test
    fun functionValues() = sealed { client ->
        val described by client.programs.creating(String.adapter, String.adapter) { text ->
            val value by Parse(text)

            val kind by If(value.Is(SqlValue.Number)) {
                Literal("number ")
            }.Else {
                Literal("other ")
            }

            val blob by If(value.Is(SqlValue.Blob)) {
                Literal("blob ")
            }.Else {
                Literal("")
            }

            blob + kind + Describe(value)
        }

        assertEquals("number integer 3", described("3"))
        assertEquals("number real 1.5", described("1.5"))
        assertEquals("other text a", described("a"))
        assertEquals("other null", described("null"))
    }

    // A branch In finds the value in its collections in its place, like Kotlin's in, cases being
    // equal when their fields are, like data classes.
    @Test
    fun subjectIn() = sealed { client ->
        val kinds by client.programs.creating(Shapes, String.adapter) { input ->
            val small by ListOf<SealedReference<Shape>>(
                Shape.Circle(Literal(1)),
                Shape.Square(Literal(1))
            )

            var text by ""

            For(input.Shapes) { _, shape ->
                val kind by When(shape) {
                    In(small) { Literal("small") }
                    Is(Shape.Circle) { Literal("circle") }
                }.Else {
                    Literal("other")
                }

                text = text + kind + Literal(",")
            }

            Return(text)
        }

        val shapes = listOf(
            Shape.Circle(1),
            Shape.Circle(2),
            Shape.Square(1),
            Shape.Square(3),
            Shape.Empty
        )

        assertEquals(
            "small,circle,small,other,other,",
            kinds(Shapes(shapes, Shape.Circle(1), null))
        )
    }

    // A when that takes every case gives its value without an else, like Kotlin's. A sealed class
    // stands for the cases below it, and a null value has its own branch.
    @Test
    fun exhaustiveWhen() = sealed { client ->
        val kinds by client.programs.creating(Shapes, String.adapter) { input ->
            var text by ""

            For(input.Shapes) { _, shape ->
                val kind by When(shape) {
                    Is(Shape.Circle) { Literal("circle ") + it.Radius.ToString() }
                    Is(Shape.Square) { Literal("square ") + it.Side.ToString() }
                    Is(Shape.Empty) { Literal("empty") }
                }

                text = text + kind + Literal(",")
            }

            val other by When(input.Other) {
                Is(Shape.Circle) { _ -> Literal("circle") }
                Is(Shape.Square) { _ -> Literal("square") }
                Is(Null) { Literal("none") }
                Is(Shape.Empty) { Literal("empty") }
            }

            Return(text + other)
        }

        val values by client.programs.creating(String.adapter, String.adapter) { text ->
            val value by Parse(text)

            val kind by When(value) {
                In(SqlValue.Number) { Literal("number ") + Describe(it) }
                Is(SqlValue.Text) { it.Value }
                Is(SqlValue.Null) { Literal("null") }
            }

            Return(kind)
        }

        val shapes = listOf(Shape.Circle(2), Shape.Square(3), Shape.Empty)
        val empty = listOf(Shape.Empty)

        assertEquals("circle 2,square 3,empty,none", kinds(Shapes(shapes, Shape.Empty, null)))
        assertEquals("empty,square", kinds(Shapes(empty, Shape.Empty, Shape.Square(1))))
        assertEquals("number integer 3", values("3"))
        assertEquals("number real 1.5", values("1.5"))
        assertEquals("a", values("a"))
        assertEquals("null", values("null"))
    }

    // The guard of a branch reads the value as the case of the branch, and leaves the value to
    // the branches below when it does not hold.
    @Test
    fun guards() = sealed { client ->
        val kinds by client.programs.creating(Shapes, String.adapter) { input ->
            val unit by ListOf<SealedReference<Shape>>(Shape.Square(Literal(1)))
            val strict by input.Main.Is(Shape.Empty)
            var text by ""

            For(input.Shapes) { _, shape ->
                val kind by When(shape) {
                    Is(Shape.Circle).If({ it.Radius GreaterThan Literal(5) }) { circle ->
                        Literal("large ") + circle.Radius.ToString()
                    }

                    Is(Shape.Circle) { _ -> Literal("circle") }
                    In(unit).If(strict) { Literal("unit") }
                    ElseIf(strict) { Literal("strict") }
                    Is(Shape.Square) { _ -> Literal("square") }
                    Is(Shape.Empty) { Literal("empty") }
                }

                text = text + kind + Literal(",")
            }

            // The guard of a null value, and the one of a sealed class.
            val other by When(input.Other) {
                Is(Null).If(strict) { Literal("none at all") }
                Is(Null) { Literal("none") }
            }.Else {
                Literal("some")
            }

            Return(text + other)
        }

        val values by client.programs.creating(String.adapter, String.adapter) { text ->
            val value by Parse(text)

            val kind by When(value) {
                In(SqlValue.Number).If({ it.Is(SqlValue.Real) }) { number ->
                    Literal("real ") + Describe(number)
                }
            }.Else {
                Literal("other")
            }

            Return(kind)
        }

        val shapes = listOf(Shape.Circle(9), Shape.Circle(2), Shape.Square(1), Shape.Square(3))

        assertEquals(
            "large 9,circle,square,square,none",
            kinds(Shapes(shapes, Shape.Circle(1), null))
        )

        assertEquals(
            "large 9,circle,unit,strict,none at all",
            kinds(Shapes(shapes, Shape.Empty, null))
        )

        assertEquals("real real 1.5", values("1.5"))
        assertEquals("other", values("3"))
    }

    // A when that leaves a case out must take an else, and a null value counts like a case. The
    // compiler reports the branches that the source shows, so a Kotlin loop writes one of these,
    // which only the client then checks.
    @Test
    fun uncovered() = sealed { client ->
        val cases by client.programs.creating(Shapes, String.adapter) { input ->
            val kind by When(input.Main) {
                listOf(Shape.Circle).forEach { Is(it) { _ -> Literal("circle") } }

                Is(Shape.Square).If({ it.Side GreaterThan Literal(1) }) { _ ->
                    Literal("square")
                }
            }

            Return(kind)
        }

        val absent by client.programs.creating(Shapes, String.adapter) { input ->
            When(input.Other) {
                listOf(Shape.Circle).forEach { Is(it) { _ -> Echo("circle") } }
                Is(Shape.Square) { _ -> Echo("square") }
                Is(Shape.Empty) { Echo("empty") }
            }

            Return(Literal("done"))
        }

        val shapes = Shapes(emptyList(), Shape.Empty, null)
        val missing = assertFailsWith<IllegalStateException> { cases(shapes) }
        val nullable = assertFailsWith<IllegalStateException> { absent(shapes) }

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for Empty, Square, or an Else",
            missing.message
        )

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for Null, or an Else",
            nullable.message
        )
    }

    // A variable of a sealed value may start null, from its sealed class.
    @Test
    fun nullStart() = sealed { client ->
        val found by client.programs.creating(Shapes, String.adapter) { input ->
            var first by Null(Shape)

            For(input.Shapes) { control, shape ->
                If(shape.Is(Shape.Square)) {
                    first = shape
                    control.Break()
                }
            }

            val label by When(first) {
                Is(Shape.Square) { it.Side.ToString() }
            }.Else {
                Literal("none")
            }

            Return(label)
        }

        val squares = listOf(Shape.Circle(1), Shape.Square(3), Shape.Square(4))

        assertEquals("3", found(Shapes(squares, Shape.Circle(1), null)))
        assertEquals("none", found(Shapes(listOf(Shape.Circle(1)), Shape.Circle(1), null)))
    }

    // A program reads cases with When, As and AsOrNull, builds them, and returns them.
    @Test
    fun programShapes() = sealed { client ->
        val measured by client.programs.creating(Shapes, Measured) { input ->
            var total by 0

            For(input.Shapes) { _, shape ->
                When(shape) {
                    Is(Shape.Circle) { total += it.Radius * Literal(3) }
                    Is(Shape.Square) { total += it.Side * Literal(4) }
                    Is(Shape.Empty) { total += Literal(100) }
                }
            }

            val other by input.Other.AsOrNull(Shape.Square)
            val side by other.Let { it.Side } OrElse Literal(-1)

            val largest by If<SealedReference<Shape>>(input.Main.Is(Shape.Circle)) {
                Shape.Square(side)
            }.Else {
                Shape.Circle(input.Main.As(Shape.Square).Side)
            }

            // A task returns values of different cases.
            val picked by Async<SealedReference<Shape>> {
                If(input.Main.Is(Shape.Circle)) { Return(Shape.Empty()) }
                Shape.Square(Literal(2))
            }

            val text = input.Main.ToString() + "/" + input.Other.ToString()
            val kinds by ListOf(Shape.Circle(Literal(1)), Shape.Empty(), input.Main, picked.Await())

            Measured(total, largest, text, kinds)
        }

        val shapes = listOf(Shape.Circle(2), Shape.Square(3), Shape.Empty)
        val result = measured(Shapes(shapes, Shape.Circle(5), Shape.Square(7)))

        assertEquals(6 + 12 + 100, result.total)
        assertEquals(7, assertIs<Shape.Square>(result.largest).side)
        assertEquals("Circle(radius=5)/Square(side=7)", result.text)
        assertEquals(listOf("circle 1", "empty", "circle 5", "empty"), result.kinds.map(::shape))

        val other = measured(Shapes(emptyList(), Shape.Square(4), null))

        assertEquals(4, assertIs<Shape.Circle>(other.largest).radius)
        assertEquals("Square(side=4)/null", other.text)
        assertEquals("square 2", shape(other.kinds.last()))
    }

    // A place typed with the sealed class holds any case, whatever the case that it got first: a
    // variable, like Kotlin's `var shape: Shape = Circle(1)`, a mutable list and the value of a
    // task. A value of a class below takes the cases of the class of its place, and a place that
    // may be null takes Null.
    @Test
    fun typedPlaces() = sealed { client ->
        val places by client.programs.creating(Boolean.adapter, String.adapter) { square ->
            var shape: SealedReference<Shape> by Shape.Circle(Literal(1))

            val shapes by MutableListOf<SealedReference<Shape>>(Shape.Circle(Literal(1)))

            var task: DeferredReference<SealedReference<Shape>> by Async {
                Shape.Circle(Literal(1))
            }

            var absent: SealedReference<Shape?> by Shape.Circle(Literal(1))
            var value: SealedReference<SqlValue> by Parse(Literal("1")).As(SqlValue.Number)

            // A list of one case read as a list of the sealed class, at any depth.
            val circles by ListOf(Shape.Circle(Literal(7)))
            val wide: ListReference<SealedReference<Shape>> = circles
            var listed by wide

            val rows by ListOf(circles)
            val wideRows: ListReference<ListReference<SealedReference<Shape>>> = rows
            var nested by wideRows

            If(square) {
                shape = Shape.Square(Literal(2))
                shapes.Add(Shape.Square(Literal(3)))
                task = Async { Shape.Square(Literal(4)) }
                absent = Null
                value = Parse(Literal("text"))
                listed = ListOf<SealedReference<Shape>>(Shape.Square(Literal(8)))
                nested = ListOf(listed)
            }

            // A place typed with a case takes its twin, then a value narrowed to that case.
            var kept: SealedReference<Shape.Circle> by Shape.Circle(Literal(1))

            When(listed.First()) {
                In(Shape.Circle) { kept = it }
            }.Else {
            }

            val chosen by If<DeferredReference<SealedReference<Shape>>>(square) {
                Async { Shape.Square(Literal(5)) }
            }.Else {
                Async { Shape.Circle(Literal(6)) }
            }

            val tasks by task.Await().ToString() + "/" + chosen.Await().ToString()
            val held by shape.ToString() + "/" + shapes.Last().ToString() + "/" + tasks

            val typed by absent.ToString() + "/" + value.ToString()
            val lists by listed.First().ToString() + "/" + nested.First().First().ToString()

            held + "/" + typed + "/" + lists + "/" + kept.ToString()
        }

        assertEquals(
            expected = "Circle(radius=1)/Circle(radius=1)/Circle(radius=1)/Circle(radius=6)/" +
                "Circle(radius=1)/Integer(value=1)/Circle(radius=7)/Circle(radius=7)/" +
                "Circle(radius=7)",
            actual = places(false)
        )

        assertEquals(
            expected = "Square(side=2)/Square(side=3)/Square(side=4)/Square(side=5)/" +
                "null/Text(value=text)/Square(side=8)/Square(side=8)/Circle(radius=1)",
            actual = places(true)
        )
    }

    // Values of different cases share a place typed with their sealed class: the branches of a
    // When and the elements of a list.
    @Test
    fun differentCases() = sealed { client ->
        val built by client.programs.creating(Int.adapter, String.adapter) { kind ->
            val shape by When<_, _, SealedReference<Shape>>(kind) {
                Equals(1) { Shape.Circle(Literal(1)) }
                Equals(2) { Shape.Square(Literal(2)) }
            }.Else {
                Shape.Empty()
            }

            val shapes by ListOf<SealedReference<Shape>>(Shape.Circle(Literal(3)), Shape.Empty())

            shape.ToString() + "/" + shapes.ToString()
        }

        assertEquals("Circle(radius=1)/[Circle(radius=3), Empty]", built(1))
        assertEquals("Square(side=2)/[Circle(radius=3), Empty]", built(2))
        assertEquals("Empty/[Circle(radius=3), Empty]", built(3))
    }

    // An object reads by its name alone, like a Kotlin data object, as a twin and as a value of
    // its sealed class.
    @Test
    fun objectText() = sealed { client ->
        val texts by client.programs.creating(Shapes, String.adapter) { input ->
            Shape.Empty().ToString() + "/" + input.Main.ToString()
        }

        assertEquals("Empty/Empty", texts(Shapes(emptyList(), Shape.Empty, null)))
        assertEquals("Empty/Circle(radius=1)", texts(Shapes(emptyList(), Shape.Circle(1), null)))
    }

    // An inline function reads a sealed model as its sealed reference.
    @Test
    fun inlineShapes() = sealed { client ->
        val perimeters by client.programs.creating(Shapes, Int.adapter) { input ->
            var total by input.Main.Perimeter()

            For(input.Shapes) { _, shape ->
                total += shape.Perimeter()
            }

            total
        }

        val shapes = listOf(Shape.Circle(2), Shape.Square(3), Shape.Empty)
        assertEquals(20 + 12 + 12, perimeters(Shapes(shapes, Shape.Square(5), null)))
    }

    // A sealed element may be null, like in a Kotlin list, both ways and in flows.
    @Test
    fun nullableElements() = sealed { client ->
        val sparse = client.sparse(4)

        assertEquals(listOf(true, false, true, false), sparse.map { it != null })
        assertEquals("t2", assertIs<SqlValue.Text>(sparse[2]).value)
        assertEquals(2, client.present(sparse))
        assertEquals(listOf(true, false, true), client.gaps(3).toList().map { it != null })

        val counted by client.programs.creating(SparseShapes, Int.adapter) { input ->
            var present by 0

            For(input.Shapes) { _, shape ->
                If(shape.IsNotNull()) {
                    present += Literal(1)
                }
            }

            Return(present + Present(Sparse(Literal(5))))
        }

        assertEquals(2 + 3, counted(SparseShapes(listOf(Shape.Circle(1), null, Shape.Empty))))
    }

    // A fault holds sealed values and collections, raised by a function or by a client flow, and
    // caught and created by programs.
    @Test
    fun faultValues() = sealed { client ->
        val direct = assertFailsWith<InvalidValueException> { client.reject(SqlValue.Text("x")) }

        assertEquals("x", assertIs<SqlValue.Text>(direct.value).value)
        assertEquals(1, assertIs<SqlValue.Integer>(direct.near.first()).value)
        assertSame(SqlValue.Null, direct.near.last())

        // A client flow fails with the fault, which crosses to the server and back.
        val broken = flow<SqlValue> {
            throw InvalidValueException(SqlValue.Real(2.5), listOf(SqlValue.Text("y")))
        }

        val relayed = assertFailsWith<InvalidValueException> { client.sum(broken) }

        assertEquals(2.5, assertIs<SqlValue.Real>(relayed.value).value)
        assertEquals("y", assertIs<SqlValue.Text>(relayed.near.single()).value)

        val caught by client.programs.creating(String.adapter, String.adapter) { text ->
            var described by ""

            Try {
                described = Reject(Parse(text)).ToString()
            }.Catch(InvalidValue) { throwable ->
                val invalid by throwable
                described = invalid.Data.Value.ToString() + "/" + invalid.Data.Near.Size
            }

            Return(described)
        }

        assertEquals("Text(value=t9)/2", caught("t9"))

        val thrown by client.programs.creating(String.adapter, Int.adapter) { text ->
            val value by Parse(text)
            Throw(InvalidValue(value, ListOf(value, value)))
        }

        val created = assertFailsWith<InvalidValueException> { thrown("t8") }

        assertEquals("t8", assertIs<SqlValue.Text>(created.value).value)
        assertEquals(2, created.near.size)
    }

    // A recursive hierarchy crosses both ways, and programs build and pass it.
    @Test
    fun recursive() = sealed { client ->
        val expr = Expr.Add(Expr.Num(1), Expr.Neg(Expr.Add(Expr.Num(2), Expr.Num(5))))

        assertEquals(-6, client.eval(expr))
        assertEquals(10, client.eval(client.series(4)))

        val computed by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val tree by Expr.Add(Expr.Neg(Expr.Num(count)), Series(count))
            Eval(tree)
        }

        assertEquals(10 - 4, computed(4))
    }

    private fun text(value: SqlValue): String = when (value) {
        is SqlValue.Integer -> "${value.value}"
        is SqlValue.Real -> "${value.value}"
        is SqlValue.Text -> value.value
        SqlValue.Null -> "null"
    }

    private fun shape(value: Shape): String = when (value) {
        is Shape.Circle -> "circle ${value.radius}"
        is Shape.Square -> "square ${value.side}"
        Shape.Empty -> "empty"
    }

    private fun sealed(block: suspend (RemexClient<SealedClientEnvironment>) -> Unit) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(SealedServerEnvironment { SealedServerService() }, transport)
        val client = RemexClient(SealedClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
