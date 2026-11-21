package shuttle.client.invocable

import kotlinx.coroutines.channels.ReceiveChannel
import shuttle.LimitExceededException
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.ExecutionStreams
import shuttle.internal.codec.decodeList
import shuttle.internal.codec.encode
import shuttle.internal.session.MessageKind
import shuttle.transport.Reader
import shuttle.transport.Writer

// Runs a program once on the server, in the calling coroutine. Leaving it early, by cancellation
// or by a failing collector, cancels the execution on the server.
internal sealed class ProgramExecution<P : CompiledProgram<*, *, *>, R>(
    protected val lazyProgram: Lazy<P>,
    protected val sessions: SessionManager
) {

    // The message starting the execution.
    protected abstract val kind: MessageKind

    suspend fun run(): R = sessions.use(::execute)

    private suspend fun execute(session: ClientSession): R {
        val program = lazyProgram.value
        session.install(program)

        return session.exchange { id, inbox ->
            session.send {
                MessageKind.encode(kind)
                writeLong(id)
                writeShort(program.identifier)
                request(program, session)
            }

            receive(session, program, id, inbox)
        }
    }

    // What the execution needs, after the program identifier.
    protected abstract fun Writer.request(program: P, session: ClientSession)

    protected abstract suspend fun receive(
        session: ClientSession,
        program: P,
        id: Long,
        inbox: ReceiveChannel<ClientSession.Incoming>
    ): R

    protected open suspend fun echo(message: String) = Unit

    // Serves the messages of the execution until its end.
    // TODO: create specific exceptions for some message kinds
    protected suspend fun read(
        session: ClientSession,
        program: P,
        inbox: ReceiveChannel<ClientSession.Incoming>,
        streams: ExecutionStreams,
        executed: (Reader) -> R
    ): R {
        while (true) {
            val incoming = inbox.receive()
            val message = incoming.message

            when (incoming.kind) {
                Echo -> echo(message.readString())
                MessageKind.Executed -> return executed(message)
                MessageKind.Failed -> throw session.fault(message, program)

                Aborted ->
                    error("Program ${program.name} aborted with exit code ${message.readInt()}")

                Crashed -> throw crash(message, program)
                Limited -> throw LimitExceededException(message.readString())
                StreamOpen -> streams.open(message)
                StreamRequest -> streams.request(message)
                StreamClose -> streams.close(message)
                CollectorEmit -> streams.emit(message)
                CallbackCall -> streams.call(message)
                else -> error("Unexpected ${incoming.kind} message from the server")
            }
        }
    }

    // The server failed running the program, with the source line it stopped at when it knows it.
    private fun crash(message: Reader, program: P): Throwable {
        val crash = IllegalStateException(message.readString())

        program.stackTrace(message.decodeList { readInt() })?.let(crash::addSuppressed)
        return crash
    }
}
