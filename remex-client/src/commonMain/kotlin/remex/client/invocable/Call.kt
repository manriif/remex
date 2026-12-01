package remex.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import remex.client.invocable.CallState.Completed

/**
 * A call of a program or of a service function that runs in its own coroutine, which it follows.
 *
 * @param T the type of its output
 */
public sealed interface Call<T> {

    /**
     * The state of the call, from queued to completed.
     */
    public val state: StateFlow<CallState<T>>

    /**
     * The messages that the program sends with `Echo`, as they arrive.
     */
    public val echoes: Flow<String>

    /**
     * The session the call ran in and its invocation there, the ids the observer of the server
     * sees. Null until the call reached the server.
     */
    public val session: Long?

    /**
     * The id of the invocation of the call in its session, or `null` until the call reached the
     * server.
     */
    public val invocation: Long?

    /**
     * Cancels the call and its invocation on the server.
     */
    public fun cancel(cause: CancellationException? = null)
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Suspends until the call completes, and returns its value or throws its failure.
 */
public suspend fun <T> Call<T>.await(): T {
    return when (val state = state.filterIsInstance<Completed<T>>().first()) {
        is Failed -> throw state.cause
        is Executed -> state.value
    }
}
