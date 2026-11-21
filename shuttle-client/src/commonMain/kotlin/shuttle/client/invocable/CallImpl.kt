package shuttle.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import shuttle.client.invocable.CallState.Executed
import shuttle.client.invocable.CallState.Failed
import shuttle.client.program.CompiledProgram
import shuttle.client.session.SessionManager
import kotlin.concurrent.Volatile

internal class CallImpl<Input, Export, Output>(
    lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
    input: Input,
    sessions: SessionManager,
    coroutineScope: CoroutineScope
) : Call<Output> {

    override val state = MutableStateFlow<CallState<Output>>(Queued)

    // An echo waits for a collector, so collecting after the call started misses none. Each echo
    // goes to one collector, and the flow completes when the call ends.
    private val echoChannel = Channel<String>(Channel.UNLIMITED)
    override val echoes = echoChannel.receiveAsFlow()

    // Set before the call runs, so they show with its state.
    @Volatile
    override var session: Long? = null
        private set

    @Volatile
    override var invocation: Long? = null
        private set

    private val execution = InvokeExecution(
        lazyProgram = lazyProgram,
        sessions = sessions,
        input = input,
        onSent = { session, invocation ->
            this.session = session
            this.invocation = invocation

            val _ = state.compareAndSet(Queued, Running)
        },
        onEcho = echoChannel::send
    )

    @Suppress("UnnecessaryOptInAnnotation")
    @OptIn(DelicateCoroutinesApi::class)
    private val job = coroutineScope.launch(start = ATOMIC) {
        state.value = try {
            Executed(execution.run())
        } catch (cause: Throwable) {
            Failed(cause)
        } finally {
            echoChannel.close()
        }
    }

    override fun cancel(cause: CancellationException?) {
        job.cancel(cause ?: CancellationException("Call was cancelled"))
    }
}
