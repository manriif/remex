package shuttle.client.dsl.reference

public abstract class MutexReference internal constructor() : ReferenceInternal<MutexReference> {

    final override fun toString(): String = referenceToString()
}
