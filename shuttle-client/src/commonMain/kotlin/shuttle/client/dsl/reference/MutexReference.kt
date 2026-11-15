package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.ReferenceInternal
import shuttle.client.compiler.reference.referenceToString

public abstract class MutexReference internal constructor() : ReferenceInternal<MutexReference> {

    final override fun toString(): String = referenceToString()
}
