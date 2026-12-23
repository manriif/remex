// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.client.dsl.BlockScope
import remex.reference.IntReference

// A reference has no Kotlin text while the program is built, ToString() gives it in the program.
fun BlockScope<Unit>.texts(value: IntReference): List<Any> = listOf(
    <!REFERENCE_TO_STRING!>value<!>.toString(),
    "value: ${<!REFERENCE_TO_STRING!>value<!>}",
    "value: $<!REFERENCE_TO_STRING!>value<!>",
    "value: " + <!REFERENCE_TO_STRING!>value<!>,
    value.ToString()
)

// A function that takes Any turns a reference into text too. A type argument of Any holds it.
fun BlockScope<Unit>.prints(value: IntReference, values: MutableList<Any>): String {
    println(<!REFERENCE_TO_STRING!>value<!>)
    values.add(value)
    Echo(value.ToString())

    return buildString { append(<!REFERENCE_TO_STRING!>value<!>) }
}
