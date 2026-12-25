/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import remex.client.invocable.CallState.Executed
import remex.client.invocable.CallState.Failed
import remex.client.program.CompiledProgram
import remex.client.session.SessionManager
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

    // Set before the state says that the call runs, so it shows with that state.
    @Volatile
    override var id: CallId? = null
        private set

    private val execution = InvokeExecution(
        lazyProgram = lazyProgram,
        sessions = sessions,
        input = input,
        onSent = { session, invocation ->
            id = CallId(session, invocation)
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
