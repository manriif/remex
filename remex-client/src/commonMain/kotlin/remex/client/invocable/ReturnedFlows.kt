package remex.client.invocable

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import remex.adapter.ExportAdapter
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.internal.session.FlowClosure

/**
 * Builds the flows a decoded output holds.
 */
internal interface ReturnedFlows {

    fun <T, O> flow(closure: FlowClosure, element: ExportAdapter<T, O>): Flow<O>
}

/**
 * The flows a program returned through a session. They are cold: each collection runs the closure
 * on the server. The flows and collectors of the input serve every collection, like in the
 * invocation.
 */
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
