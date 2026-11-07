package shuttle.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import shuttle.client.field.decode
import shuttle.client.invocable.InvocationState.Executed
import shuttle.client.invocable.InvocationState.Failed
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.InvocationStreams
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.session.MessageKind

internal class InvocationImpl<Input, Export, Output>(
    private val lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
    private val input: Input,
    sessions: SessionManager,
    coroutineScope: CoroutineScope
) : Invocation<Output> {

    override val state = MutableStateFlow<InvocationState<Output>>(Queued)
    override val echoes = MutableSharedFlow<String>()

    @Suppress("UnnecessaryOptInAnnotation")
    @OptIn(DelicateCoroutinesApi::class)
    private val job = coroutineScope.launch(start = ATOMIC) {
        state.value = try {
            Executed(sessions.use(::execute))
        } catch (cause: Throwable) {
            Failed(cause)
        }
    }

    override fun cancel(cause: CancellationException?) {
        job.cancel(cause ?: CancellationException("Invocation was cancelled"))
    }

    private suspend fun execute(session: ClientSession): Output {
        val program = lazyProgram.value
        session.install(program)

        // The inputs are read once, now, and sent with the invocation.
        return session.exchange { id, inbox ->
            session.send {
                MessageKind.encode(Invoke)
                writeLong(id)
                writeShort(program.identifier)

                encodeCollection(program.encoders.entries) { (index, encoder) ->
                    writeShort(index)
                    encoder.encode(input, this, session)
                }
            }

            val _ = state.compareAndSet(Queued, Running)

            InvocationStreams.create(program, input, session, id).use { streams ->
                receive(session, program, id, inbox, streams)
            }
        }
    }

    // TODO: create specific exceptions for some message kinds
    private suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        id: Long,
        inbox: ReceiveChannel<ClientSession.Incoming>,
        streams: InvocationStreams<Input>
    ): Output {
        while (true) {
            val incoming = inbox.receive()
            val message = incoming.message

            when (incoming.kind) {
                Echo -> echoes.emit(message.readString())
                MessageKind.Executed -> return program.exportAdapter.decode(message, session)
                MessageKind.Failed -> throw session.fault(message)

                Aborted ->
                    error("Program ${program.name} aborted with exit code ${message.readInt()}")

                Crashed -> error(message.readString())
                StreamOpen -> streams.open(message)
                StreamNext -> streams.next(message)
                StreamClose -> streams.close(message)
                CollectorEmit -> streams.emit(message)

                else -> error("Unexpected ${incoming.kind} message from the server")
            }
        }
    }
}
