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
