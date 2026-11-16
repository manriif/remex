package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.reference.CollectionReference
import shuttle.reference.Reference

// The branches of a when on a sealed hierarchy of objects. Is takes what each value stands for,
// like Kotlin's is: an object itself, or the whole class of a companion. Equals takes the values
// themselves, like Kotlin's value branches. In takes the collections holding the subject, like
// Kotlin's in allowed ->.
public interface SealedObjectWhenScope<R, M : Any, V : Reference, T> {

    public fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T)

    public fun Equals(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T)

    public fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
