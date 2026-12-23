// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.EnumWhenScope
import remex.client.dsl.reference.Condition
import remex.reference.CollectionReference
import remex.reference.CompositeReference
import remex.reference.EnumReference
import remex.reference.OptionalReference
import remex.reference.SealedObjectReference
import remex.reference.SealedReference

enum class Level { Low, Medium, High }

@Model
sealed interface Shape {

    @Model
    sealed interface Round : Shape

    @Model
    class Circle(val radius: Int) : Round

    @Model
    class Oval(val width: Int) : Round

    @Model
    class Square(val side: Int) : Shape

    @Model
    data object Empty : Shape
}

sealed class Signal {

    sealed class Stop : Signal() {

        data object Kill : Stop()

        companion object : Stop()
    }

    data object Hangup : Signal()
}

enum class Status { Ok, Error, Busy }

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = value.ordinal

    override fun unmap(transfer: Int): Status = Status.entries[transfer]
}

@OptIn(RemexGeneratedApi::class)
val Signals = SealedObjectMapper<Signal>(
    listOf(Signal.Stop, Signal.Stop.Kill, Signal.Hangup),
    listOf(2, 1, 1)
)

// Like Kotlin's when, a When on an enum takes every entry or an Else, as a value and as a
// statement. A branch with a guard, an ElseIf and a branch on collections take no entry for sure,
// and a subject that may be null needs a branch for it.
fun BlockScope<Unit>.entries(
    level: EnumReference<Level>,
    missing: OptionalReference<EnumReference<Level>>,
    allowed: CollectionReference<EnumReference<Level>>,
    busy: Condition
) {
    val covered by When(level) {
        Is(Level.Low, Level.Medium) { Literal(1) }
        Is(Level.High) { Literal(2) }
    }

    val uncovered by <!NON_EXHAUSTIVE_WHEN!>When<!>(level) {
        Is(Level.Low) { Literal(1) }
        Is(Level.Medium).If(busy) { Literal(2) }
        ElseIf(busy) { Literal(3) }
        In(allowed) { Literal(4) }
    }

    // A guard after several entries takes none of them for sure.
    val guarded by <!NON_EXHAUSTIVE_WHEN!>When<!>(level) {
        Is(Level.Low, Level.Medium).If(busy) { Literal(1) }
        Is(Level.High) { Literal(2) }
    }

    val other by When(level) {
        Is(Level.Low) { Literal(1) }
    }.Else {
        Literal(0)
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(level) {
        Is(Level.Low) { Echo("low") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(missing) {
        Is(Level.Low, Level.Medium, Level.High) { Echo("some") }
    }

    When(missing) {
        Is(Null) { Echo("none") }
        Is(Level.Low, Level.Medium, Level.High) { Echo("some") }
    }

    Echo(covered.ToString() + uncovered.ToString() + other.ToString())
}

// The branches of the highest levels, which a function writes for the scope it takes.
fun <R> EnumWhenScope<R, Level, Unit>.highest(body: BlockScope<R>.() -> Unit) {
    Is(Level.Medium, Level.High, body = body)
}

// The branches that the source does not show are left to the client: those that a Kotlin loop
// or a function writes, an entry kept in a Kotlin variable, and a When that may still take its
// Else.
fun BlockScope<Unit>.unread(level: EnumReference<Level>) {
    val low = Level.Low

    When(level) {
        Level.entries.forEach { entry -> Is(entry) { Echo("any") } }
    }

    When(level) {
        Is(Level.Low) { Echo("low") }
        highest { Echo("high") }
    }

    When(level) {
        Is(low) { Echo("low") }
    }

    val kept = When(level) {
        Is(Level.Low) { Echo("low") }
    }

    kept.Else { Echo("other") }
}

// A branch written without a body waits for its guard, so one left alone is no branch.
fun BlockScope<Unit>.bodiless(
    level: EnumReference<Level>,
    allowed: CollectionReference<EnumReference<Level>>,
    busy: Condition
) {
    When(level) {
        <!BRANCH_WITHOUT_BODY!>Is(Level.Low)<!>
        Is(Level.Medium).If(busy) { Echo("medium") }
        <!BRANCH_WITHOUT_BODY!>In(allowed)<!>
    }.Else {
        Echo("other")
    }
}

// A sealed class stands for the cases below it, and the guard of a case reads it.
fun BlockScope<Unit>.cases(shape: SealedReference<Shape>, absent: SealedReference<Shape?>) {
    When(shape) {
        In(Shape.Round) { _ -> Echo("round") }
        Is(Shape.Square) { _ -> Echo("square") }
        Is(Shape.Empty) { Echo("empty") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(shape) {
        Is(Shape.Circle) { _ -> Echo("circle") }
        Is(Shape.Square).If({ square -> square.Side GreaterThan Literal(1) }) { _ -> Echo("square") }
        Is(Shape.Empty) { Echo("empty") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(absent) {
        In(Shape.Round) { _ -> Echo("round") }
        Is(Shape.Square) { _ -> Echo("square") }
        Is(Shape.Empty) { Echo("empty") }
    }

    When(absent) {
        Is(Null) { Echo("none") }
        In(Shape.Round) { _ -> Echo("round") }
        Is(Shape.Square) { _ -> Echo("square") }
        Is(Shape.Empty) { Echo("empty") }
    }
}

// A companion stands for its whole class with Is, and for itself alone with Equals.
@OptIn(RemexGeneratedApi::class)
fun BlockScope<Unit>.objects(
    signal: SealedObjectReference<Signal>,
    absent: OptionalReference<SealedObjectReference<Signal>>
) {
    When(signal, Signals) {
        Is(Signal.Stop) { Echo("stop") }
        Is(Signal.Hangup) { Echo("hangup") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(signal, Signals) {
        Equals(Signal.Stop) { Echo("stop") }
        Is(Signal.Hangup) { Echo("hangup") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(absent, Signals) {
        Is(Signal.Stop, Signal.Hangup) { Echo("some") }
    }
}

// An enum that a composite maps takes its entries as Kotlin values. A reference and a range take
// none for sure.
@OptIn(RemexGeneratedApi::class)
fun BlockScope<Unit>.mapped(status: CompositeReference<Status, StatusMapper>) {
    When(status, { status }, Status.entries) {
        Equals(Status.Ok, Status.Error) { Echo("known") }
        Equals(Status.Busy) { Echo("busy") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(status, { status }, Status.entries) {
        Equals(Status.Ok) { Echo("ok") }
        Equals(status) { Echo("itself") }
        In(Status.Error..Status.Busy) { Echo("failing") }
    }
}

// A Boolean has two values, which only the Kotlin values take for sure.
fun BlockScope<Unit>.booleans(flag: Condition) {
    When(flag) {
        Equals(true) { Echo("on") }
        Equals(false) { Echo("off") }
    }

    <!NON_EXHAUSTIVE_WHEN!>When<!>(flag) {
        Equals(true) { Echo("on") }
        Equals(Literal(false)) { Echo("off") }
    }
}
