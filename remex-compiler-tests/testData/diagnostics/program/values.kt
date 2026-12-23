// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.DeferredReference
import remex.client.dsl.reference.JobReference
import remex.client.dsl.reference.MutexReference
import remex.client.dsl.reference.ThrowableReference
import remex.reference.ArrayReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.OptionalReference
import remex.reference.SealedReference
import remex.reference.StringReference

@Model
class Box<T>(val value: T)

@Model
sealed interface Figure {

    @Model
    class Disc(val radius: Int) : Figure

    @Model
    data object Blank : Figure
}

// Values of different kinds have different leaves, so they cannot be compared or combined. Null
// has no shape of its own: the type of a var gives it one where an adapter builds a value of it,
// or where it is a job, a deferred or a mutex. A list cannot hold it alone, and a value of its
// type and its operations read it like Kotlin's null.
fun BlockScope<Unit>.values(number: IntReference, wide: LongReference, text: StringReference) {
    val same by number Equals Literal(2)
    val mixed by <!TYPE_MISMATCH, UPPER_BOUND_VIOLATED!>number <!INCOMPATIBLE_VALUES!>Equals<!> text<!>
    val widened by <!TYPE_MISMATCH, UPPER_BOUND_VIOLATED!>number <!INCOMPATIBLE_VALUES!>Equals<!> wide<!>
    val optional by number Equals Null
    val branches by If(same) { number }.Else { <!RETURN_TYPE_MISMATCH!>text<!> }
    var nothing by Null
    var typed: OptionalReference<IntReference> by Null
    var job: OptionalReference<JobReference> by Null
    var task: OptionalReference<DeferredReference<IntReference>> by Null
    var mutex: OptionalReference<MutexReference> by Null
    var boxed: OptionalReference<Box.Reference<Int?, OptionalReference<IntReference>>> by Null
    var arrays: OptionalReference<Box.Reference<IntArray, ArrayReference<IntReference>>> by <!SHAPELESS_NULL!>Null<!>
    var failure: OptionalReference<ThrowableReference> by <!SHAPELESS_NULL!>Null<!>
    val nullText by Null.ToString()
    val nulls by ListOf(<!SHAPELESS_NULL!>Null<!>)

    nothing = Null
    Echo(mixed.ToString() + widened.ToString() + optional.ToString() + branches.ToString())
    Echo(typed.ToString() + nullText + nothing.ToString() + nulls.ToString())
    Echo(job.IsNull().ToString() + task.IsNull().ToString() + mutex.IsNull().ToString())
    Echo(boxed.ToString() + arrays.ToString() + failure.IsNull().ToString())
}

// A deferred takes only its exact type, like a callback: its task returned its value with the
// layout of that type. An Async typed with the wider type lays its value out like it. A deferred
// is still a job. Deferreds of different types cannot share a place, where Kotlin would infer a
// projected type for them.
fun BlockScope<Unit>.deferreds(number: IntReference, box: Box.Reference<Int, IntReference>) {
    val exact = Async { box }
    val other = Async { number }
    val alike by ListOf(exact, Async { box })
    val mixed by <!INCOMPATIBLE_DEFERREDS!>ListOf<!>(exact, other)
    var joined: DeferredReference<out OptionalReference<IntReference>> by <!INCOMPATIBLE_DEFERREDS!>other<!>
    val same: DeferredReference<Box.Reference<Int, IntReference>> = exact

    val wide: DeferredReference<OptionalReference<Box.Reference<Int, IntReference>>> =
        <!INITIALIZER_TYPE_MISMATCH!>exact<!>

    val typed: DeferredReference<OptionalReference<IntReference>> = Async { number }
    val job: JobReference = exact

    Echo(same.IsActive().ToString() + wide.IsActive().ToString())
    Echo(typed.IsActive().ToString() + job.IsActive().ToString())
    Echo(alike.Size.ToString() + mixed.Size.ToString() + joined.IsActive().ToString())
}

// Twins of different cases that share a place get a type that no value is, where the program
// holds a value of their sealed class. The type argument names that class. Twins of one case
// stay twins.
fun BlockScope<Unit>.cases(radius: IntReference) {
    val mixed by <!INCOMPATIBLE_CASES!>ListOf<!>(Figure.Disc(radius), Figure.Blank())
    val typed by ListOf<SealedReference<Figure>>(Figure.Disc(radius), Figure.Blank())
    val alike by ListOf(Figure.Disc(radius), Figure.Disc(radius))

    val chosen by <!INCOMPATIBLE_CASES!>When<!>(radius) {
        Equals(1) { Figure.Disc(radius) }
        Equals(2) { Figure.Blank() }
    }.Else {
        Figure.Blank()
    }

    val named by When<_, _, SealedReference<Figure>>(radius) {
        Equals(1) { Figure.Disc(radius) }
        Equals(2) { Figure.Blank() }
    }.Else {
        Figure.Blank()
    }

    Echo(mixed.Size.ToString() + typed.Size.ToString() + alike.Size.ToString())
    Echo(chosen.ToString() + named.ToString())
}

