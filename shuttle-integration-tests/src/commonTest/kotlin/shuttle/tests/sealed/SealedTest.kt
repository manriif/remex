package shuttle.tests.sealed

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.reference.SealedReference
import shuttle.server.ShuttleServer
import shuttle.tests.sealed.dsl.Describe
import shuttle.tests.sealed.dsl.Eval
import shuttle.tests.sealed.dsl.InvalidValue
import shuttle.tests.sealed.dsl.Parse
import shuttle.tests.sealed.dsl.Present
import shuttle.tests.sealed.dsl.Reject
import shuttle.tests.sealed.dsl.Series
import shuttle.tests.sealed.dsl.Sparse
import shuttle.transport.memory.MemoryTransport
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

            For(input.shapes) { _, shape ->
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

    // A variable of a sealed value may start null, from its sealed class.
    @Test
    fun nullStart() = sealed { client ->
        val found by client.programs.creating(Shapes, String.adapter) { input ->
            var first by Null(Shape)

            For(input.shapes) { control, shape ->
                If(shape.Is(Shape.Square)) {
                    first = shape
                    control.Break()
                }
            }

            val label by When(first) {
                Is(Shape.Square) { square -> square.side.ToString() }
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

            For(input.shapes) { _, shape ->
                When(shape) {
                    Is(Shape.Circle) { circle -> total += circle.radius * Literal(3) }
                    Is(Shape.Square) { square -> total += square.side * Literal(4) }
                    Is(Shape.Empty) { total += Literal(100) }
                }
            }

            val other by input.other.AsOrNull(Shape.Square)
            val side by other.Let { it.side } OrElse Literal(-1)

            val largest by If<SealedReference<Shape>>(input.main.Is(Shape.Circle)) {
                Shape.Square(side)
            }.Else {
                Shape.Circle(input.main.As(Shape.Square).side)
            }

            // A task returns values of different cases.
            val picked by Async<SealedReference<Shape>> {
                If(input.main.Is(Shape.Circle)) { Return(Shape.Empty()) }
                Shape.Square(Literal(2))
            }

            val text = input.main.ToString() + "/" + input.other.ToString()
            val kinds by ListOf(Shape.Circle(Literal(1)), Shape.Empty(), input.main, picked.Await())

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

            For(input.shapes) { _, shape ->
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

            Try<Unit> {
                described = Reject(Parse(text)).ToString()
            }.Catch(InvalidValue) { throwable ->
                val invalid by throwable
                described = invalid.data.value.ToString() + "/" + invalid.data.near.Size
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

    private fun sealed(block: suspend (ShuttleClient<SealedClientEnvironment>) -> Unit) = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(SealedServerEnvironment(SealedServerService()), transport)
        val client = ShuttleClient(SealedClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
