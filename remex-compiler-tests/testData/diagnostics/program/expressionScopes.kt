// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.client.dsl.BlockScope
import remex.client.dsl.ExpressionScope
import remex.client.invocable.Invocable
import remex.reference.IntReference

// A property that a scope sets, like the var property of a service.
context(scope: ExpressionScope<*>)
var IntReference.Doubled: IntReference
    get() = this
    set(value) {}

// The branches of a When hold expressions only, like Kotlin's when, so a program value is set
// before the When or inside a branch, where a program giving nothing is called too.
fun BlockScope<Unit>.branches(input: IntReference, report: Invocable<Unit, Unit, Unit, Unit>) {
    var count by input

    count = Literal(1)
    input.Doubled = Literal(2)

    When<Unit> {
        <!ASSIGNMENT_IN_EXPRESSION!>count = Literal(3)<!>
        <!ASSIGNMENT_IN_EXPRESSION!>count<!> += Literal(4)
        <!ASSIGNMENT_IN_EXPRESSION!>count<!>++
        <!ASSIGNMENT_IN_EXPRESSION!>input.Doubled = Literal(5)<!>
        <!ASSIGNMENT_IN_EXPRESSION!>input.Doubled<!> += Literal(6)
        <!DSL_SCOPE_VIOLATION!>report<!>()

        (count GreaterThan input.Doubled) {
            count = Literal(7)
            count += Literal(8)
            report()
        }
    }
}
