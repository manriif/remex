package shuttle.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import shuttle.client.adapter.decode
import shuttle.client.invocable.InvocationState.Executed
import shuttle.client.invocable.InvocationState.Failed
import shuttle.client.invocable.InvocationState.Queued
import shuttle.client.invocable.InvocationState.Running
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.client.session.SessionManager
import shuttle.codec.Encoder
import shuttle.codec.StringCodec
import shuttle.codec.decode
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.message.MessageKind

internal class InvocationImpl<Input, Export, Output>(
    private val program: Lazy<CompiledProgram<Input, Export, Output>>,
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
        val program = program.value

        // The server pulls flows and emits into collectors, which has no message yet.
        check(program.streams.isEmpty() && program.collectors.isEmpty()) {
            "Invocations with flows are not supported yet"
        }

        session.install(program)

        return session.exchange { id, inbox ->
            session.send {
                MessageKind.encode(MessageKind.Invoke)
                encodeInt(id)
                encodeShort(program.identifier)
                encodeInputs(program)
            }

            val _ = state.compareAndSet(Queued, Running)
            receive(session, program, inbox)
        }
    }

    // Each import is sent with the index of the local the server pulls it into.
    private fun Encoder.Scope.encodeInputs(program: CompiledProgram<Input, Export, Output>) {
        encodeCollection(program.encoders.entries) { (index, encoder) ->
            encodeShort(index)
            encoder.encode(input, this)
        }
    }

    private suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, Export, Output>,
        inbox: ReceiveChannel<ClientSession.Incoming>
    ): Output {
        while (true) {
            val incoming = inbox.receive()
            val message = incoming.message

            when (incoming.kind) {
                MessageKind.Echo -> echoes.emit(StringCodec.decode(message))
                MessageKind.Executed -> return program.exportAdapter.decode(message)
                MessageKind.Failed -> throw session.fault(message)

                MessageKind.Aborted -> throw IllegalStateException(
                    "Program ${program.name} aborted with exit code ${message.decodeInt()}"
                )

                MessageKind.Crashed -> throw IllegalStateException(StringCodec.decode(message))

                MessageKind.Install,
                MessageKind.Invoke,
                MessageKind.Cancel -> error("Unexpected ${incoming.kind} message from the server")
            }
        }
    }
}
