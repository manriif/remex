package shuttle.client.invocable

import kotlinx.coroutines.channels.ReceiveChannel
import shuttle.client.field.decode
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.InvocationStreams
import shuttle.codec.encodeCollection
import shuttle.session.MessageKind
import shuttle.transport.Writer

// Invokes a program with its input. A flow of its output collects through the same program.
internal class InvokeExecution<Input, Export, Output>(
    lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
    sessions: SessionManager,
    private val input: Input,
    private val onSent: () -> Unit = {},
    private val onEcho: suspend (String) -> Unit = {}
) : ProgramExecution<CompiledProgram<Input, Export, Output>, Output>(lazyProgram, sessions) {

    override val kind: MessageKind
        get() = Invoke

    // The inputs are read once, now, and sent with the invocation.
    override fun Writer.request(
        program: CompiledProgram<Input, Export, Output>,
        session: ClientSession
    ) {
        encodeCollection(program.encoders.entries) { (index, encoder) ->
            writeShort(index)
            encoder.encode(input, this, session)
        }
    }

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        id: Long,
        inbox: ReceiveChannel<ClientSession.Incoming>
    ): Output {
        onSent()

        val flows = ProgramFlows(lazyProgram, sessions, input)

        return InvocationStreams.create(program, input, session, id, flows).use { streams ->
            read(session, program, inbox, streams) { message ->
                program.exportAdapter.decode(message, session, flows)
            }
        }
    }

    override suspend fun echo(message: String) = onEcho(message)
}
