package shuttle.client.dsl.reference

internal const val NonNullMessage = "This reference is never null"

internal fun referenceToString(): Nothing =
    error("A reference cannot be turned into a Kotlin String. Use ToString() inside the program.")