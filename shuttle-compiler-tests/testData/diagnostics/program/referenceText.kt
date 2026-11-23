// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.client.dsl.BlockScope
import shuttle.reference.IntReference

// A reference has no Kotlin text while the program is built, ToString() gives it in the program.
fun BlockScope<Unit>.texts(value: IntReference): List<Any> = listOf(
    <!REFERENCE_TO_STRING!>value<!>.toString(),
    "value: ${<!REFERENCE_TO_STRING!>value<!>}",
    "value: $<!REFERENCE_TO_STRING!>value<!>",
    "value: " + <!REFERENCE_TO_STRING!>value<!>,
    value.ToString()
)
