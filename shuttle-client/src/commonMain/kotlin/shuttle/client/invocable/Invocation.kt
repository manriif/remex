package shuttle.client.invocable

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import shuttle.client.invocable.InvocationState.Completed
import shuttle.client.invocable.InvocationState.Executed
import shuttle.client.invocable.InvocationState.Failed
import kotlin.coroutines.cancellation.CancellationException

public sealed interface Invocation<T> {

    public val state: StateFlow<InvocationState<T>>

    public val echoes: Flow<String>

    public fun cancel(cause: CancellationException? = null)
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public suspend fun <T> Invocation<T>.await(): T {
    return when (val state = state.filterIsInstance<Completed<T>>().first()) {
        is Failed -> throw state.cause
        is Executed -> state.value
    }
}
