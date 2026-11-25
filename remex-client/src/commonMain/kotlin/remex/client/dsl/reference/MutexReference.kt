package remex.client.dsl.reference

import remex.client.compiler.reference.ReferenceInternal
import remex.client.compiler.reference.referenceToString

public abstract class MutexReference internal constructor() : ReferenceInternal<MutexReference> {

    final override fun toString(): String = referenceToString()
}
