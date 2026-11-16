package shuttle.client.dsl.literal

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.reference.OptionalReference
import shuttle.reference.SealedReference

// Null itself fits any nullable field, like Kotlin's null, a nullable sealed one too. Where no
// field gives it a shape, as for a var, a typed null like Null(Int) does.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface NullLiterals : OptionalReference<Nothing>, SealedReference<Nothing?>
