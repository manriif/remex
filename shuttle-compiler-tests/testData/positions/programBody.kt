package test

import shuttle.client.dsl.BlockScope
import shuttle.reference.IntReference

// A function writing statements is a frame of its own, entered first and exited however it ends.
// Each statement tells its line first, in the call it is written in, as do those of a nested body.
fun BlockScope<Unit>.body(value: IntReference) {
    Echo("first")

    If(value GreaterThan Literal(0)) {
        Echo("nested")
    }
}

// The Kotlin code of a body tells its lines too, in the call of the body.
fun BlockScope<Unit>.kotlinCode(values: List<Int>) {
    values.forEach { value ->
        if (value > 0) {
            Echo("positive")
        }
    }
}

// A lambda running as a task of its own is a frame named after the call it is written in.
fun BlockScope<Unit>.task() {
    val job = Launch {
        Echo("task")
    }

    job.Join()
}

// A property is a frame of its own, named like a Kotlin getter.
val BlockScope<Unit>.property: IntReference
    get() {
        Echo("property")
        return Literal(1)
    }

// A function taking the scope as a context is a frame of its own too.
context(scope: BlockScope<Unit>)
fun contextBody() {
    scope.Echo("context")
}

// A lambda an inline function runs writes in the call it is written in.
fun BlockScope<Unit>.inPlace() {
    with(this) {
        Echo("in place")
    }
}

// Code without a BlockScope tells no line.
fun outside(scope: BlockScope<Unit>) {
    scope.Echo("outside")
}
