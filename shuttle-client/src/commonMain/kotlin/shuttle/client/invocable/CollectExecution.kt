package shuttle.client.invocable

import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.client.field.LayoutBuilder
import shuttle.client.field.Shapes
import shuttle.client.field.decode
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.ExecutionStreams
import shuttle.client.stream.InvocationStreams
import shuttle.client.stream.encodeCollectors
import shuttle.internal.codec.encode
import shuttle.internal.session.FlowClosure
import shuttle.internal.session.LayoutTable
import shuttle.internal.session.MessageKind
import shuttle.internal.session.crossingCapacity
import shuttle.internal.session.encodeClosure
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.utils.concurrent.SingleConsumerQueue

// Collects a flow a program returned. The server runs its producer again from the closure, and
// each element goes to the collector. The flows and collectors of the input serve it too.
internal class CollectExecution<Input, E, T>(
    lazyProgram: Lazy<CompiledProgram<Input, *, *>>,
    sessions: SessionManager,
    private val input: Input,
    private val closure: FlowClosure,
    private val returnedThrough: ClientSession,
    private val element: ExportAdapter<E, T>,
    private val collector: FlowCollector<T>
) : ProgramExecution<CompiledProgram<Input, *, *>, Unit>(lazyProgram, sessions) {

    override val kind: MessageKind
        get() = Collect

    // The program never laid out the elements of a flow it returned, so their layouts come with
    // the closure.
    private val layouts = LayoutBuilder()
    private val laidOut = layouts.exported(element)
    private val table = layouts.table()
    private val shapes = Shapes()

    // The server runs the flow ahead of its collector like a flow crossing, by what this side
    // sends, so both sides count the same credit.
    private fun capacity(session: ClientSession): Int =
        crossingCapacity(closure.capacity, session.flowWindow)

    // A resource the closure holds resolves only in the session that returned the flow.
    override fun Writer.request(program: CompiledProgram<Input, *, *>, session: ClientSession) {
        check(session === returnedThrough || !closure.holdsResource()) {
            "A returned flow holding a resource collects only through its own connection"
        }

        encodeClosure(closure)
        LayoutTable.encode(this, table)
        writeShort(laidOut)
        writeInt(capacity(session))
        encodeCollectors(program, input, session.flowWindow)
    }

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, *, *>,
        id: Long,
        inbox: SingleConsumerQueue<ClientSession.Incoming>
    ) {
        val flows = ProgramFlows(lazyProgram, sessions, input, session)

        InvocationStreams.create(program, input, session, id, flows).use { streams ->
            read(session, program, inbox, Streams(session, flows, streams)) {}
        }
    }

    // The flow emits to its own collector, apart from those of the input.
    private inner class Streams(
        private val session: ClientSession,
        private val flows: ReturnedFlows,
        private val streams: InvocationStreams<Input>
    ) : ExecutionStreams by streams {

        // A failure downstream leaves the execution, which cancels it on the server.
        override suspend fun emit(message: Reader) {
            val index = message.readShort()

            if (index != FlowClosure.COLLECTOR) {
                return streams.emit(index, message)
            }

            val capacity = capacity(session)

            repeat(message.readInt()) {
                val leaves = table.decodeElement(message, laidOut)
                collector.emit(element.decode(leaves.iterator(), session, flows, shapes))
                streams.took(index, capacity)
            }
        }
    }
}
