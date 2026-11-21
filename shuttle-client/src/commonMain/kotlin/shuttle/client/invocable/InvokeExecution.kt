package shuttle.client.invocable

import kotlinx.coroutines.channels.ReceiveChannel
import shuttle.client.field.decode
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.InvocationStreams
import shuttle.client.stream.encodeCollectors
import shuttle.internal.codec.encodeCollection
import shuttle.internal.session.MessageKind
import shuttle.transport.Writer

// Invokes a program with its input. A flow of its output collects through the same program.
// Once sent, the invocation is named by its session and its id there.
internal class InvokeExecution<Input, Export, Output>(
    lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
    sessions: SessionManager,
    private val input: Input,
    private val onSent: (session: Long, invocation: Long) -> Unit = { _, _ -> },
    private val onEcho: suspend (String) -> Unit = {}
) : ProgramExecution<CompiledProgram<Input, Export, Output>, Output>(lazyProgram, sessions) {

    override val kind: MessageKind
        get() = Invoke

    // The inputs are read once, now, and sent with the invocation, then the collectors.
    override fun Writer.request(
        program: CompiledProgram<Input, Export, Output>,
        session: ClientSession
    ) {
        val layouts = program.binary.layouts

        encodeCollection(program.encoders.entries) { (index, encoder) ->
            writeShort(index)
            layouts.table.encode(this, encoder.leaf(input, session), layouts.locals.getValue(index))
        }

        encodeCollectors(program, input, session.flowWindow)
    }

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        id: Long,
        inbox: ReceiveChannel<ClientSession.Incoming>
    ): Output {
        onSent(session.resourceSession, id)

        val flows = ProgramFlows(lazyProgram, sessions, input)

        return InvocationStreams.create(program, input, session, id, flows).use { streams ->
            read(session, program, inbox, streams) { message ->
                val table = program.binary.layouts.table
                val leaves = program.outputs.map { table.decode(message, it) }

                program.exportAdapter.decode(leaves.iterator(), session, flows)
            }
        }
    }

    override suspend fun echo(message: String) = onEcho(message)
}
