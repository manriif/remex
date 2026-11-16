// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.client.dsl.BlockScope
import shuttle.reference.BooleanReference

// A nested block writes through its own scope, never through the one of an outer block.
fun BlockScope<Unit>.outer(condition: BooleanReference) {
    If(condition) {
        <!OUTER_SCOPE!>this@outer<!>.Echo(Literal("outer"))
        this@If.Echo(Literal("inner"))
        Echo(Literal("inner"))
    }

    this@outer.Echo(Literal("outer"))
}
