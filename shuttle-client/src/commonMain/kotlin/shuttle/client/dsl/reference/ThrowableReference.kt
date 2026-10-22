package shuttle.client.dsl.reference

public abstract class ThrowableReference<T> internal constructor() :
    ReferenceInternal<ThrowableReference<T>> {

    final override fun toString(): String = referenceToString()
}
