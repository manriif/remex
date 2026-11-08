package shuttle.client.dsl.literal

import shuttle.reference.OptionalReference

// Null itself fits any nullable field, like Kotlin's null. Where no field gives it a shape, as
// for a var, a typed null like Null(Int) does.
public interface NullLiterals : OptionalReference<Nothing>
