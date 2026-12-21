package remex.client.invocable

import kotlinx.coroutines.flow.Flow
import remex.adapter.LeafReader
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.internal.session.FlowClosure
import remex.internal.session.LayoutTable
import remex.utils.flow.uncheckedFlow

/**
 * Builds the flows a decoded output holds.
 */
internal interface ReturnedFlows {

    /**
     * The flow of a [closure], whose elements, laid out at the place [element] of the [table],
     * are read with [read].
     */
    fun <T> flow(
        closure: FlowClosure,
        table: LayoutTable,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Flow<T>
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

    override fun <T> flow(
        closure: FlowClosure,
        table: LayoutTable,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Flow<T> = uncheckedFlow { collector ->
        CollectExecution(
            lazyProgram = lazyProgram,
            sessions = sessions,
            input = input,
            closure = closure,
            returnedThrough = session,
            table = table,
            laidOut = element,
            read = read,
            collector = collector
        ).run()
    }
}
