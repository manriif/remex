package remex.client.invocable

import remex.client.field.Shapes
import remex.client.field.decode
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.client.stream.InvocationStreams
import remex.client.stream.NoStreams
import remex.client.stream.encodeCollectors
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

    // The collectors, then the inputs, read once, now, and sent in the order of the program.
    override fun Writer.request(
        program: CompiledProgram<Input, Export, Output>,
        session: ClientSession
    ) {
        encodeCollectors(program, input, session.flowWindow)
        program.encoders.forEach { encoder -> encoder.write(this, input, session) }
    }

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        id: Long,
        inbox: SingleConsumerQueue<ClientSession.Incoming>
    ): Output {
        onSent(session.resourceSession, id)

        val flows = ProgramFlows(lazyProgram, sessions, input, session)

        // A program without flows, collectors or callbacks of its input needs no streams, since the
        // server never asks about one.
        val streams = if (
            program.streams.isEmpty() &&
            program.collectors.isEmpty() &&
            program.callbacks.isEmpty()
        ) {
            null
        } else {
            InvocationStreams.create(program, input, session, id, flows)
        }

        return streams.use {
            read(session, program, inbox, streams ?: NoStreams) { message ->
                val table = program.binary.layouts.table
                val leaves = table.decodeLeaves(message, program.outputs)

                program.exportAdapter.decode(leaves.iterator(), session, flows, Shapes())
            }
        }
    }

    override suspend fun echo(message: String) = onEcho(message)
}
