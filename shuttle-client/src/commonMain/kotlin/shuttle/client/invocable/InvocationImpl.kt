package shuttle.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import shuttle.client.field.decode
import shuttle.client.invocable.InvocationState.Executed
import shuttle.client.invocable.InvocationState.Failed
import shuttle.client.invocable.InvocationState.Queued
import shuttle.client.invocable.InvocationState.Running
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.client.stream.InvocationStreams
import shuttle.codec.encode
import shuttle.session.MessageKind
import shuttle.session.MessageKind.Invoke
import shuttle.transport.Reader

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
    private val job = coroutineScope.launch(start = CoroutineStart.ATOMIC) {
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

        return session.exchange { id, inbox ->
            session.send {
                MessageKind.encode(Invoke)
                writeLong(id)
                writeShort(program.identifier)
            }

            val _ = state.compareAndSet(Queued, Running)

            InvocationStreams.create(program, input, session, id).use { streams ->
                receive(session, program, id, inbox, streams)
            }
        }
    }

    // The field is read now, so every read of the program sees its current value.
    private suspend fun import(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        id: Long,
        message: Reader
    ) {
        val request = message.readInt()
        val index = message.readShort()

        val encoder = checkNotNull(program.encoders[index]) {
            "Local $index is not an import"
        }

        session.reply(id, request) { encoder.encode(input, this) }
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
                MessageKind.Echo -> echoes.emit(message.readString())
                MessageKind.Executed -> return program.exportAdapter.decode(message)
                MessageKind.Failed -> throw session.fault(message)

                MessageKind.Aborted ->
                    error("Program ${program.name} aborted with exit code ${message.readInt()}")

                MessageKind.Crashed -> error(message.readString())
                MessageKind.StreamOpen -> streams.open(message)
                MessageKind.StreamNext -> streams.next(message)
                MessageKind.StreamClose -> streams.close(message)
                MessageKind.CollectorEmit -> streams.emit(message)
                MessageKind.ImportRequest -> import(session, program, id, message)

                else -> error("Unexpected ${incoming.kind} message from the server")
            }
        }
    }
}
