// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.client.dsl.BlockScope
import shuttle.reference.IntReference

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

    count += Literal(1)
    Echo(size.ToString() + current.ToString() + next.ToString() + sum.ToString())
    Echo(list.Size.ToString() + first.ToString() + live.ToString())
}
