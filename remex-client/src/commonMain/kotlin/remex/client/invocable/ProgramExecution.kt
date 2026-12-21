package remex.client.invocable

import remex.LimitExceededException
import remex.ProgramAbortedException
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.client.stream.ExecutionStreams
import remex.internal.codec.decodeList
import remex.internal.codec.encode
import remex.internal.session.MessageKind
import remex.transport.Reader
import remex.transport.Writer
import remex.utils.concurrent.SingleConsumerQueue

/**
 * Runs a program once on the server, in the calling coroutine. Leaving it early, by cancellation
 * or by a failing collector, cancels the execution on the server.
 */
internal sealed class ProgramExecution<P : CompiledProgram<*, *, *>, R>(
    protected val lazyProgram: Lazy<P>,
    protected val sessions: SessionManager
) {

    /**
     * The message starting the execution.
     */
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

    /**
     * What the execution needs, after the program identifier.
     */
    protected abstract fun Writer.request(program: P, session: ClientSession)

    protected abstract suspend fun receive(
        session: ClientSession,
        program: P,
        id: Long,
        inbox: SingleConsumerQueue<ClientSession.Incoming>
    ): R

    protected open suspend fun echo(message: String) = Unit

    /**
     * Serves the messages of the execution until its end.
     */
    protected suspend fun read(
        session: ClientSession,
        program: P,
        inbox: SingleConsumerQueue<ClientSession.Incoming>,
        streams: ExecutionStreams,
        executed: (Reader) -> R
    ): R {
        while (true) {
            val incoming = checkNotNull(inbox.take()) { "The session closed its inbox" }
            val message = incoming.message

            when (incoming.kind) {
                Echo -> echo(message.readString())
                Executed -> return executed(message)
                Failed -> throw session.fault(message, program::stackTrace)
                Aborted -> throw ProgramAbortedException(message.readInt())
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
