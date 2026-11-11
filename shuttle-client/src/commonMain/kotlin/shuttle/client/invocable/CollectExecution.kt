package shuttle.client.invocable

import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.client.field.decodeElement
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.ExecutionStreams
import shuttle.client.stream.InvocationStreams
import shuttle.session.FlowClosure
import shuttle.session.MessageKind
import shuttle.session.encodeClosure
import shuttle.transport.Reader
import shuttle.transport.Writer

// Collects a flow a program returned. The server runs its producer again from the closure, and
// each element goes to the collector. The flows and collectors of the input serve it too.
internal class CollectExecution<Input, E, T>(
    lazyProgram: Lazy<CompiledProgram<Input, *, *>>,
    sessions: SessionManager,
    private val input: Input,
    private val closure: FlowClosure,
    private val element: ExportAdapter<E, T>,
    private val collector: FlowCollector<T>
) : ProgramExecution<CompiledProgram<Input, *, *>, Unit>(lazyProgram, sessions) {

    override val kind: MessageKind
        get() = Collect

    override fun Writer.request(program: CompiledProgram<Input, *, *>, session: ClientSession) =
        encodeClosure(closure)

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, *, *>,
        id: Long,
        inbox: ReceiveChannel<ClientSession.Incoming>
    ) {
        val flows = ProgramFlows(lazyProgram, sessions, input)

        InvocationStreams.create(program, input, session, id, flows).use { streams ->
            read(session, program, inbox, Streams(session, id, flows, streams)) {}
        }
    }

    // The flow emits to its own collector, apart from those of the input.
    private inner class Streams(
        private val session: ClientSession,
        private val id: Long,
        private val flows: ReturnedFlows,
        private val streams: InvocationStreams<Input>
    ) : ExecutionStreams by streams {

        // A failure downstream leaves the execution, which cancels it on the server.
        override suspend fun emit(message: Reader) {
            val request = message.readInt()
            val index = message.readShort()

            if (index != FlowClosure.COLLECTOR) {
                return streams.emit(request, index, message)
            }

            collector.emit(element.decodeElement(message, session, flows))
            session.reply(id, request) { writeBoolean(false) }
        }
    }
}
