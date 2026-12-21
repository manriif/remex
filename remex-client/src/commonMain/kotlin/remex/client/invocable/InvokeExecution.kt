package remex.client.invocable

import remex.client.field.decode
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.client.stream.GivenStreams
import remex.client.stream.InvocationStreams
import remex.client.stream.NoStreams
import remex.client.stream.encodeCollectors
import remex.internal.codec.ValueBuffer
import remex.internal.session.MessageKind
import remex.transport.Writer
import remex.utils.concurrent.SingleConsumerQueue

/**
 * Invokes a program with its input. A flow of its output collects through the same program.
 * Once sent, the invocation is named by its session and its id there.
 */
internal class InvokeExecution<Input, Export, Output>(
    lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
    sessions: SessionManager,
    private val input: Input,
    private val onSent: (session: Long, invocation: Long) -> Unit = { _, _ -> },
    private val onEcho: suspend (String) -> Unit = {}
) : ProgramExecution<CompiledProgram<Input, Export, Output>, Output>(lazyProgram, sessions) {

    override val kind: MessageKind
        get() = Invoke

    // What the input gave the server by its place when it was last sent.
    private lateinit var given: GivenStreams

    // The input is written once, now, straight to the message. Its collectors go first, and
    // only writing the input finds them, so the input of a program that has collectors is
    // written apart, then sent after them.
    override fun Writer.request(
        program: CompiledProgram<Input, Export, Output>,
        session: ClientSession
    ) {
        val streams = GivenStreams()
        val apart = if (program.binary.layouts.collectors.isEmpty()) null else ValueBuffer()

        program.write(apart ?: this, input, session, streams)

        given = streams
        encodeCollectors(program, streams, session.flowWindow)
        apart?.writeTo(this)
    }

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        id: Long,
        inbox: SingleConsumerQueue<ClientSession.Incoming>
    ): Output {
        onSent(session.resourceSession, id)

        val flows = ProgramFlows(lazyProgram, sessions, input, session)

        // An input without flows, collectors or callbacks needs no streams, since the server
        // never asks about one.
        val streams = if (given.isEmpty) {
            null
        } else {
            InvocationStreams.create(program.binary.layouts, given, session, id, flows)
        }

        return streams.use {
            read(session, program, inbox, streams ?: NoStreams) { message ->
                val table = program.binary.layouts.table
                program.exportAdapter.decode(message, program.outputs, table, session, flows)
            }
        }
    }

    override suspend fun echo(message: String) = onEcho(message)
}
