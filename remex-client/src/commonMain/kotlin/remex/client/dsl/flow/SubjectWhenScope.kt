package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.literal.LiteralScope
import remex.reference.CollectionReference
import remex.reference.Reference

// The branches of a when with a subject, which is read once. A branch takes the references it
// equals, like Kotlin's a, b ->, or the collections holding it, like in a, in b ->.
public interface ReferenceWhenScope<R, V : Reference, T> : LiteralScope {

    public fun Equals(first: V, vararg rest: V, body: @BlockDsl BlockScope<R>.() -> T)

    public fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}

// A subject with Kotlin values, which a branch also takes as they are. A subject is a reference,
// so both Equals erase differently, which Wasm needs to tell them apart.
public interface SubjectWhenScope<R, V : Reference, K, T> : ReferenceWhenScope<R, V, T> {

    public fun Equals(first: K, vararg rest: K, body: @BlockDsl BlockScope<R>.() -> T)
}

// A subject compared by order. A branch also takes ranges, like Kotlin's in a..b, in c..d ->.
public interface RangeWhenScope<R, V : Reference, K : Comparable<K>, T> :
    SubjectWhenScope<R, V, K, T> {

    public fun In(
        first: ClosedRange<K>,
        vararg rest: ClosedRange<K>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
