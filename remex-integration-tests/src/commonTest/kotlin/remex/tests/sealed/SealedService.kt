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
@file:Suppress("unused")

package remex.tests.sealed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.fold
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Inline
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.dsl.BlockScope
import remex.reference.IntReference
import remex.reference.SealedReference
import remex.stdlib.IllegalArgumentException

// A value of a SQLite column: a sealed level, cases with fields and an object case.
@Model
sealed interface SqlValue {

    @Model
    sealed interface Number : SqlValue

    // No case extends it, so no value is one, like a Kotlin class nothing extends.
    @Model
    sealed interface Blob : SqlValue

    @Model
    class Integer(val value: Long) : Number

    @Model
    class Real(val value: Double) : Number

    @Model
    class Text(val value: String) : SqlValue

    @Model
    data object Null : SqlValue
}

@Model
class Row(val values: List<SqlValue>, val first: SqlValue?)

// A recursive hierarchy, whose cases hold values of it.
@Model
sealed interface Expr {

    @Model
    class Num(val value: Int) : Expr

    @Model
    class Add(val left: Expr, val right: Expr) : Expr

    @Model
    class Neg(val inner: Expr) : Expr
}

// A fault holding a sealed value and a list of them, which cross like any other value.
@Fault
class InvalidValue(val value: SqlValue, val near: List<SqlValue>) :
    IllegalArgumentException("Invalid value")

// The exception both sides know, matched and rebuilt for the client and the server.
class InvalidValueException(val value: SqlValue, val near: List<SqlValue>) :
    kotlin.IllegalArgumentException("Invalid value")

interface SealedFaults : SealedService.Faults {

    override fun invalidValue(throwable: Throwable): InvalidValue? =
        (throwable as? InvalidValueException)?.let { InvalidValue(it.value, it.near) }

    override fun invalidValue(model: InvalidValue, cause: Throwable?): Throwable =
        InvalidValueException(model.value, model.near)
}

@Service(id = "test.SealedService", faults = [InvalidValue::class])
interface SealedService {

    fun describe(value: SqlValue): String

    fun parse(text: String): SqlValue

    fun rowOf(count: Int): Row

    fun values(count: Int): Flow<SqlValue>

    suspend fun sum(values: Flow<SqlValue>): Double

    fun eval(expr: Expr): Int

    // Every other value of a row, the others absent.
    fun sparse(count: Int): List<SqlValue?>

    fun present(values: List<SqlValue?>): Int

    fun gaps(count: Int): Flow<SqlValue?>

    // Fails with the value and the values around it.
    fun reject(value: SqlValue): Int

    // 1 + (2 + (... + count)), built on the server.
    fun series(count: Int): Expr

    // An inline function of a sealed model, which the client service writes with a When.
    @Inline
    fun Shape.perimeter(): Int
}

// Shapes built and read by programs.
@Model
sealed interface Shape {

    @Model
    class Circle(val radius: Int) : Shape

    @Model
    class Square(val side: Int) : Shape

    @Model
    data object Empty : Shape
}

@Model
class Shapes(val shapes: List<Shape>, val main: Shape, val other: Shape?)

// Absent shapes among the others, like nullable elements of a Kotlin list.
@Model
class SparseShapes(val shapes: List<Shape?>)

@Model
class Measured(val total: Int, val largest: Shape, val text: String, val kinds: List<Shape>)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(SealedService::class)
class SealedServerService : SealedFaults {

    override fun describe(value: SqlValue): String = when (value) {
        is SqlValue.Integer -> "integer ${value.value}"
        is SqlValue.Real -> "real ${value.value}"
        is SqlValue.Text -> "text ${value.value}"
        SqlValue.Null -> "null"
    }

    override fun parse(text: String): SqlValue = when {
        text == "null" -> SqlValue.Null
        text.toLongOrNull() != null -> SqlValue.Integer(text.toLong())
        text.toDoubleOrNull() != null -> SqlValue.Real(text.toDouble())
        else -> SqlValue.Text(text)
    }

    override fun rowOf(count: Int): Row {
        val values = List(count) { parse(listOf("$it", "$it.5", "t$it", "null")[it % 4]) }
        return Row(values, values.firstOrNull())
    }

    override fun values(count: Int): Flow<SqlValue> = rowOf(count).values.asFlow()

    override fun sparse(count: Int): List<SqlValue?> =
        rowOf(count).values.mapIndexed { index, value ->
            value.takeIf { index % 2 == 0 }
        }

    override fun present(values: List<SqlValue?>): Int = values.count { it != null }

    override fun gaps(count: Int): Flow<SqlValue?> = sparse(count).asFlow()

    override fun reject(value: SqlValue): Int =
        throw InvalidValueException(value, listOf(SqlValue.Integer(1), SqlValue.Null))

    override fun eval(expr: Expr): Int = when (expr) {
        is Expr.Num -> expr.value
        is Expr.Add -> eval(expr.left) + eval(expr.right)
        is Expr.Neg -> -eval(expr.inner)
    }

    override fun series(count: Int): Expr =
        (count - 1 downTo 1).fold<Int, Expr>(Expr.Num(count)) { right, value ->
            Expr.Add(Expr.Num(value), right)
        }

    override suspend fun sum(values: Flow<SqlValue>): Double = values.fold(0.0) { total, value ->
        total + when (value) {
            is SqlValue.Integer -> value.value.toDouble()
            is SqlValue.Real -> value.value
            is SqlValue.Text, SqlValue.Null -> 0.0
        }
    }
}

@ServerEnvironment(SealedServerService::class)
interface SealedServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(SealedService::class)
class SealedClientService : SealedFaults {

    // A sealed model is read as its sealed reference.
    context(provider: Provider)
    override fun <R> BlockScope<R>.perimeter(receiver: SealedReference<Shape>): IntReference {
        var total by 0

        When(receiver) {
            Is(Shape.Circle) { total = it.Radius * Literal(6) }
            Is(Shape.Square) { total = it.Side * Literal(4) }
            Is(Shape.Empty) { total = Literal(0) }
        }

        return total
    }
}

@ClientEnvironment(SealedClientService::class)
interface SealedClientEnvironment
