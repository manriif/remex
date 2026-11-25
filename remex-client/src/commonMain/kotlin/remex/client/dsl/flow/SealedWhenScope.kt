@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.adapter.SealedCaseType
import remex.adapter.SealedType
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.reference.CollectionReference
import remex.reference.SealedReference

// The branches of a when on a sealed value, each taking a case, the cases below a sealed class
// like the range they form, or the collections holding the value, like Kotlin's in allowed ->.
public interface SealedWhenScope<R, M : Any, T> {

    // Like is, the value read as the case.
    public fun <C : M, V> Is(
        case: SealedCaseType<C, V>,
        body: @BlockDsl BlockScope<R>.(value: V) -> T
    )

    // Like in, the value narrowed to the sealed class.
    public fun <S : M> In(
        type: SealedType<S>,
        body: @BlockDsl BlockScope<R>.(value: SealedReference<S>) -> T
    )

    // Like in on a collection, values equal when their case and fields are, like data classes.
    public fun In(
        first: CollectionReference<SealedReference<M>>,
        vararg rest: CollectionReference<SealedReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
