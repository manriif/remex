// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.annotation.TaskBody
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.LongReference

// A task runs apart from the loop around it: it cannot leave the loop, nor read the current element
// of a flow, which moves on meanwhile. The element of a collection stays.
fun BlockScope<Unit>.tasks(numbers: FlowReference<IntReference>, list: ListReference<IntReference>) {
    For(numbers) { control, value ->
        Launch {
            <!LOOP_CONTROL_IN_TASK!>control<!>.Break()
            Echo(<!FLOW_ELEMENT_IN_TASK!>value<!>.ToString())
        }

        If(value GreaterThan Literal(0)) {
            control.Continue()
        }
    }

    For(list) { _, value ->
        Launch {
            Echo(value.ToString())
        }
    }
}

// Like a server lambda that is not suspend, as the plugin generates it.
@OptIn(ShuttleGeneratedApi::class)
fun BlockScope<*>.Each(@TaskBody(suspending = false) action: @BlockDsl BlockScope<Nothing>.() -> Unit) {
}

// Such a lambda never suspends, the tasks it launches may.
fun BlockScope<Unit>.lambdas(time: LongReference) {
    Each {
        <!SUSPENDING_CALL_IN_LAMBDA!>Delay<!>(time)

        Launch {
            Delay(time)
        }
    }
}
