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

    // The session the call ran in and its invocation there, the ids the observer of the server
    // sees. Null until the call reached the server.
    public val session: Long?
    public val invocation: Long?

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
