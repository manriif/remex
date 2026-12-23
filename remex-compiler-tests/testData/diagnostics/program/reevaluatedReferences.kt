// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.client.dsl.BlockScope
import remex.client.stdlib.StdlibClientService
import remex.client.stdlib.dsl.Count
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.IsEmpty
import remex.client.stdlib.dsl.MaxWith
import remex.client.stdlib.dsl.NaturalOrder
import remex.client.stdlib.dsl.Trim
import remex.reference.IntReference

// A val set with = reads its value again at each use, so it follows the program variables and the
// mutable collections it reads. A collection is created once, and by reads a value once.
fun BlockScope<Unit>.values(input: IntReference) {
    var count by input
    val numbers by MutableListOf(Literal(1), Literal(2))

    val <!REEVALUATED_REFERENCE!>size<!> = numbers.Size
    val <!REEVALUATED_REFERENCE!>current<!> = count
    val <!REEVALUATED_REFERENCE!>next<!> = count + Literal(1)
    val sum = input + Literal(1)
    val list = MutableListOf(Literal(3))
    val first by numbers[Literal(0)]

    @Suppress("REEVALUATED_REFERENCE")
    val live = numbers.Size

    // An And whose right side calls a function runs once where it is written, like the call.
    val created = (count GreaterThan Literal(0)) And MutableListOf(Literal(1)).IsEmpty()
    val <!REEVALUATED_REFERENCE!>bounded<!> = (count GreaterThan Literal(0)) And
        (count LessThan Literal(9))

    count += Literal(1)
    Echo(size.ToString() + current.ToString() + next.ToString() + sum.ToString())
    Echo(list.Size.ToString() + first.ToString() + live.ToString())
    Echo(created.ToString() + bounded.ToString())
}

// Whatever only builds an expression is computed again, like an operation of a reference or a
// function of the stdlib that the client writes without a lambda. A function that loops over a
// lambda or a comparator keeps what it stored, and one that the server runs is a call.
context(provider: StdlibClientService.Provider)
fun BlockScope<Unit>.operations(input: IntReference) {
    var count by input
    var name by " a "
    val numbers by MutableListOf(Literal(1), Literal(2))

    val <!REEVALUATED_REFERENCE!>text<!> = count.ToString()
    val <!REEVALUATED_REFERENCE!>wide<!> = count.ToLong()
    val <!REEVALUATED_REFERENCE!>wrapped<!> = Optional(count)
    val <!REEVALUATED_REFERENCE!>mapped<!> = Optional(count).Let { it + Literal(1) }
    val <!REEVALUATED_REFERENCE!>first<!> = numbers.First()
    val <!REEVALUATED_REFERENCE!>empty<!> = numbers.IsEmpty()
    val large = numbers.Count { it GreaterThan Literal(1) }
    val largest = numbers.MaxWith(NaturalOrder())
    val trimmed = name.Trim()

    // A Let whose body calls a function runs once where it is written, like the call.
    val created = Optional(count).Let { MutableListOf(it).First() }

    count += Literal(1)
    name = Literal(" b ")
    Echo(text + wide.ToString() + wrapped.ToString() + mapped.ToString())
    Echo(first.ToString() + empty.ToString() + large.ToString() + trimmed + created.ToString())
    Echo(largest.ToString())
}
