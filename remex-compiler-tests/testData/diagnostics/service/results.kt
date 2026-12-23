// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.Model
import remex.annotation.Service
import remex.handle.ServerHandle

interface Volume

@Model
class Step(val index: Int)

@Model
class Flows(val flow: Flow<Int>, val maybe: Flow<Int>?, val steps: Flow<Step>)

@Model
class Wrapped(val flows: Flows)

@Model
class Sink(val sizes: FlowCollector<Step>)

@Model
class Listener(val report: suspend (Int) -> Unit)

@Model
class Found(val volume: ServerHandle<Volume>)

// One model fits every place, so a function is checked by what it returns. It gives a flow as its
// own result, and only takes what a program emits into or calls back. A handle stays on the
// server, so a result holds one.
@Service(id = "test.ResultService", handles = [Volume::class])
interface ResultService {

    fun steps(): Flow<Step>

    fun find(name: String): Found

    suspend fun collect(flows: Flows, sink: Sink): Int

    <!UNSUPPORTED_RESULT!>fun flows(): Flows<!>

    <!UNSUPPORTED_RESULT!>fun wrapped(): Wrapped<!>

    <!UNSUPPORTED_RESULT!>fun sink(): Sink<!>

    <!UNSUPPORTED_RESULT!>fun listener(): Listener<!>

    <!UNSUPPORTED_RESULT!>fun listed(): List<Flows><!>

    // The elements of a flow and the values of a lambda leave the function like a result.
    <!INVALID_FLOW!>fun flowing(): Flow<Flows><!>

    <!UNSUPPORTED_LAMBDA!>fun each(block: (Flows) -> Unit)<!>
}
