// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.Model
import remex.client.adapter.flow
import remex.client.program.ProgramFactory
import remex.handle.ServerHandle

interface Volume

@Model
class Step(val index: Int)

@Model
class Flows(val flow: Flow<Int>, val maybe: Flow<Int>?, val steps: Flow<Step>)

@Model
class Found(val volume: ServerHandle<Volume>, val volumes: List<ServerHandle<Volume>?>)

@Model
class Wrapped(val found: Found?)

@Model
class Sink(val sizes: FlowCollector<Step>)

@Model
class Listener(val report: suspend (Int) -> Unit)

// One model fits every place, so the adapters given to the program factory tell what crosses.
class Programs(programs: ProgramFactory<Unit>) {

    // A program takes flows from the client and returns flows to it.
    val flows by programs.creating(Flows, Flows) { it }
    val steps by programs.creating(Step.flow, Step.flow) { it }

    // A server handle never leaves the server, so the client neither gives one nor gets one, at
    // any depth.
    val handles by programs.creating(
        <!UNSUPPORTED_PROGRAM_INPUT!>Found<!>,
        <!UNSUPPORTED_PROGRAM_OUTPUT!>Found<!>
    ) { it }

    val nested by programs.creating(
        <!UNSUPPORTED_PROGRAM_INPUT!>Wrapped<!>,
        <!UNSUPPORTED_PROGRAM_OUTPUT!>Wrapped<!>
    ) { it }

    val streamed by programs.creating(
        <!UNSUPPORTED_PROGRAM_INPUT!>Found.flow<!>,
        <!UNSUPPORTED_PROGRAM_OUTPUT!>Found.flow<!>
    ) { it }

    val taken by programs.creating(<!UNSUPPORTED_PROGRAM_INPUT!>Found<!>) { _ -> }

    // Only an input gives a collector or a callback.
    val sinks by programs.creating(Sink, <!UNSUPPORTED_PROGRAM_OUTPUT!>Sink<!>) { it }
    val listeners by programs.creating(Listener, <!UNSUPPORTED_PROGRAM_OUTPUT!>Listener<!>) { it }
}
