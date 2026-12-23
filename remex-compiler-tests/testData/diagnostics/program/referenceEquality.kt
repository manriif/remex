// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.client.dsl.BlockScope
import remex.reference.IntReference

// A reference has no Kotlin value while the program is built, Equals compares it in the program.
// A reference of a nullable Kotlin type may be compared with null, which checks the Kotlin value.
fun BlockScope<Unit>.comparisons(
    value: IntReference,
    other: IntReference,
    given: IntReference?
): List<Any> {
    val same by value Equals other
    Echo(same.ToString())

    return listOf(
        <!REFERENCE_EQUALITY!>value == other<!>,
        <!REFERENCE_EQUALITY!>value != other<!>,
        <!REFERENCE_EQUALITY!>value === other<!>,
        <!REFERENCE_EQUALITY!>value.equals(other)<!>,
        <!REFERENCE_EQUALITY, SENSELESS_COMPARISON!>value == null<!>,
        given == null,
        when (value) {
            <!REFERENCE_EQUALITY!>other<!> -> 1
            else -> 2
        }
    )
}
