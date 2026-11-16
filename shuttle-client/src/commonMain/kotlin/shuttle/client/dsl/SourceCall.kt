package shuttle.client.dsl

import shuttle.annotation.ShuttleGeneratedApi

// A call of a function writing program statements. Its statements and the lambdas written in it
// name it, so a lambda another function runs is a frame of its own, like in a Kotlin stack trace.
// A task is a lambda running as a task of its own.
@ShuttleGeneratedApi
public class SourceCall internal constructor(
    internal val function: String,
    internal val task: Boolean
)
