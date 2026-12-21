package remex.utils.flow

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector

/**
 * A cold flow that runs [collect] at each collection, like the `flow` builder, without what the
 * builder checks at each element: that it is emitted from the coroutine that collects, and that
 * this coroutine is still active. A flow of many small elements pays for both.
 *
 * The caller keeps both rules itself.
 */
public inline fun <T> uncheckedFlow(
    crossinline collect: suspend (collector: FlowCollector<T>) -> Unit
): Flow<T> = object : Flow<T> {

    override suspend fun collect(collector: FlowCollector<T>) = collect(collector)
}
