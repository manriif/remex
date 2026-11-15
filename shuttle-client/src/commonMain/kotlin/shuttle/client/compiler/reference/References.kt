package shuttle.client.compiler.reference

internal const val NON_NULL_MESSAGE = "This reference is never null"

internal fun referenceToString(): Nothing =
    error("A reference cannot be turned into a Kotlin String. Use ToString() inside the program.")