package shuttle.tests.sealed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.fold
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.stdlib.IllegalArgumentException

// A value of a SQLite column: a sealed level, cases with fields and an object case.
@FunctionTransfer
sealed interface SqlValue {

    @FunctionTransfer
    sealed interface Number : SqlValue

    // No case extends it, so no value is one, like a Kotlin class nothing extends.
    @FunctionTransfer
    sealed interface Blob : SqlValue

    @FunctionTransfer
    class Integer(val value: Long) : Number

    @FunctionTransfer
    class Real(val value: Double) : Number

    @FunctionTransfer
    class Text(val value: String) : SqlValue

    @FunctionTransfer
    data object Null : SqlValue
}

@FunctionOutput
class Row(val values: List<SqlValue>, val first: SqlValue?)

// A recursive hierarchy, whose cases hold values of it.
@FunctionTransfer
sealed interface Expr {

    @FunctionTransfer
    class Num(val value: Int) : Expr

    @FunctionTransfer
    class Add(val left: Expr, val right: Expr) : Expr

    @FunctionTransfer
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
}

// Shapes built and read by programs.
@ProgramTransfer
sealed interface Shape {

    @ProgramTransfer
    class Circle(val radius: Int) : Shape

    @ProgramTransfer
    class Square(val side: Int) : Shape

    @ProgramTransfer
    data object Empty : Shape
}

@ProgramInput
class Shapes(val shapes: List<Shape>, val main: Shape, val other: Shape?)

// Absent shapes among the others, like nullable elements of a Kotlin list.
@ProgramInput
class SparseShapes(val shapes: List<Shape?>)

@ProgramOutput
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
        rowOf(count).values.mapIndexed { index, value -> value.takeIf { index % 2 == 0 } }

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
class SealedClientService : SealedFaults

@ClientEnvironment(SealedClientService::class)
interface SealedClientEnvironment
