package shuttle.client.stream

import kotlinx.coroutines.flow.Flow

// What a stream reads: a flow, collected in its own coroutine, or a collection, read in place.
internal sealed interface StreamSource<out T> {

    class OfFlow<T>(val flow: Flow<T>) : StreamSource<T>

    class OfIterator<T>(val iterator: Iterator<T>) : StreamSource<T>
}
