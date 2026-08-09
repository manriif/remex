package shuttle.client.execution

import kotlinx.coroutines.flow.StateFlow

public interface Execution<T> {

    public val state: StateFlow<ExecutionState>

    public suspend fun await(): T

    public fun cancel()
}