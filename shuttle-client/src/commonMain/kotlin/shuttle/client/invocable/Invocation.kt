package shuttle.client.invocable

import kotlinx.coroutines.flow.StateFlow

public sealed interface Invocation<T> {

    public val state: StateFlow<InvocationState>

    public suspend fun await(): T

    public fun cancel()
}