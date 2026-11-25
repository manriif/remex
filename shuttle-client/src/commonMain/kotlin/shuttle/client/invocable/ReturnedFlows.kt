package shuttle.client.invocable

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import shuttle.adapter.ExportAdapter
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.internal.session.FlowClosure

// Builds the flows a decoded output holds.
internal interface ReturnedFlows {

    fun <T, O> flow(closure: FlowClosure, element: ExportAdapter<T, O>): Flow<O>
}

// The flows a program returned through a session. They are cold: each collection runs the closure
// on the server. The flows and collectors of the input serve every collection, like in the
// invocation.
internal class ProgramFlows<Input>(
    private val lazyProgram: Lazy<CompiledProgram<Input, *, *>>,
    private val sessions: SessionManager,
    private val input: Input,
    private val session: ClientSession
) : ReturnedFlows {

    override fun <T, O> flow(closure: FlowClosure, element: ExportAdapter<T, O>): Flow<O> = flow {
        CollectExecution(lazyProgram, sessions, input, closure, session, element, this).run()
    }
}
