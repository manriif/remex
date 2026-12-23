package test

import remex.client.dsl.BlockScope
import remex.reference.BooleanReference
import remex.reference.IntReference
import remex.reference.OptionalReference

// The right side of And and Or moves into a lambda, which the scope runs where the program tests
// it.
fun BlockScope<Unit>.shortCircuit(left: BooleanReference, right: BooleanReference) {
    val both by left And right
    val either by left Or right
}

// The fallback of OrElse moves into a lambda, a nullable one into the lambda of OrElseOptional.
fun BlockScope<Unit>.fallback(
    value: OptionalReference<IntReference>,
    other: OptionalReference<IntReference>
) {
    val number by value OrElse Literal(0)
    val optional by value OrElse other
}

// So do the conditions of a While, of the While ending a Do, and of an ElseIf.
fun BlockScope<Unit>.conditions(count: IntReference) {
    While(count LessThan Literal(3)) { }
    Do { While(count LessThan Literal(3)) }
    If(count Equals Literal(0)) { }.ElseIf(count Equals Literal(1)) { }
}

// In a When scope, the lambda calls the members of BlockScope, the scope it gets.
fun BlockScope<Unit>.branches(count: IntReference) {
    When<Unit> {
        ((count GreaterThan Literal(0)) And (count LessThan Literal(9))) { }
    }
}

// So do the guard of a branch and the condition of an ElseIf of a When with a subject, which the
// program tests in their place among the branches.
fun BlockScope<Unit>.guards(count: IntReference) {
    When(count) {
        Equals(0).If(count LessThan Literal(3)) { }
        ElseIf(count GreaterThan Literal(9)) { }
    }
}
