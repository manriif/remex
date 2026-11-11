package shuttle.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import shuttle.client.invocable.CallState.Executed
import shuttle.client.invocable.CallState.Failed
import shuttle.client.program.CompiledProgram
import shuttle.client.session.SessionManager

internal class CallImpl<Input, Export, Output>(
    lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
    input: Input,
    sessions: SessionManager,
    coroutineScope: CoroutineScope
) : Call<Output> {

    override val state = MutableStateFlow<CallState<Output>>(Queued)
    override val echoes = MutableSharedFlow<String>()

    private val execution = InvokeExecution(
        lazyProgram = lazyProgram,
        sessions = sessions,
        input = input,
        onSent = { val _ = state.compareAndSet(Queued, Running) },
        onEcho = echoes::emit
    )

    @Suppress("UnnecessaryOptInAnnotation")
    @OptIn(DelicateCoroutinesApi::class)
    private val job = coroutineScope.launch(start = ATOMIC) {
        state.value = try {
            Executed(execution.run())
        } catch (cause: Throwable) {
            Failed(cause)
        }
    }

    override fun cancel(cause: CancellationException?) {
        job.cancel(cause ?: CancellationException("Call was cancelled"))
    }
}
