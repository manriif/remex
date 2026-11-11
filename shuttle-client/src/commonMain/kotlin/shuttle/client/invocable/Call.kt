package shuttle.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import shuttle.client.invocable.CallState.Completed

public sealed interface Call<T> {

    public val state: StateFlow<CallState<T>>

    public val echoes: Flow<String>

    public fun cancel(cause: CancellationException? = null)
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public suspend fun <T> Call<T>.await(): T {
    return when (val state = state.filterIsInstance<Completed<T>>().first()) {
        is Failed -> throw state.cause
        is Executed -> state.value
    }
}
