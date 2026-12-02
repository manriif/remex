package remex.client.dsl

import remex.annotation.RemexGeneratedApi

/**
 * A frame of the program source, which the compiler plugin enters for each function that writes
 * statements. A failure then tells the line of each frame, like a Kotlin stack trace.
 */
@RemexGeneratedApi
public class SourceCall internal constructor(
    internal val function: String,
    internal val task: Boolean
)
