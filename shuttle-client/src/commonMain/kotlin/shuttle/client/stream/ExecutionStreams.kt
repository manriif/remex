package shuttle.client.stream

import shuttle.transport.Reader

// Answers what the server asks about the flows and collectors of an execution.
internal interface ExecutionStreams {

    suspend fun open(message: Reader)

    suspend fun next(message: Reader)

    suspend fun close(message: Reader)

    suspend fun emit(message: Reader)
}
