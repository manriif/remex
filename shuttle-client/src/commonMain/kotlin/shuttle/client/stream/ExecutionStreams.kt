package shuttle.client.stream

import shuttle.transport.Reader

// Answers what the server asks about the flows, collectors and callbacks of an execution.
internal interface ExecutionStreams {

    suspend fun open(message: Reader)

    suspend fun request(message: Reader)

    suspend fun close(message: Reader)

    suspend fun emit(message: Reader)

    suspend fun call(message: Reader)
}

// The streams of a program whose input has no flow, collector or callback, which the server never
// asks about.
internal object NoStreams : ExecutionStreams {

    override suspend fun open(message: Reader) = unexpected()

    override suspend fun request(message: Reader) = unexpected()

    override suspend fun close(message: Reader) = unexpected()

    override suspend fun emit(message: Reader) = unexpected()

    override suspend fun call(message: Reader) = unexpected()

    private fun unexpected(): Nothing = error("The server asked about a stream the program lacks")
}
