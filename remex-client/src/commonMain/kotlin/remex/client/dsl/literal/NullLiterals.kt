package remex.client.dsl.literal

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference
import remex.reference.SealedReference

// Null itself fits any nullable field, like Kotlin's null, a nullable sealed one too. Where no
// field gives it a shape, as for a var, a typed null like Null(Int) does.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface NullLiterals : OptionalReference<Nothing>, SealedReference<Nothing?>
