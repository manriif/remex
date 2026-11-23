// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.client.dsl.BlockScope
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.StringReference

// Values of different kinds have different leaves, so they cannot be compared or combined.
fun BlockScope<Unit>.values(number: IntReference, wide: LongReference, text: StringReference) {
    val same by number Equals Literal(2)
    val mixed by <!TYPE_MISMATCH, UPPER_BOUND_VIOLATED_DEPRECATION_WARNING!>number <!INCOMPATIBLE_VALUES!>Equals<!> text<!>
    val widened by <!TYPE_MISMATCH, UPPER_BOUND_VIOLATED_DEPRECATION_WARNING!>number <!INCOMPATIBLE_VALUES!>Equals<!> wide<!>
    val optional by number Equals Null
    val branches by If(same) { number }.Else { <!RETURN_TYPE_MISMATCH!>text<!> }
    var shapeless by <!SHAPELESS_NULL!>Null<!>
    val nullText by <!SHAPELESS_NULL!>Null<!>.ToString()

    Echo(mixed.ToString() + widened.ToString() + optional.ToString() + branches.ToString())
    Echo(<!SHAPELESS_NULL!>shapeless<!>.ToString() + nullText)
}
