package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.reference.CollectionReference
import shuttle.reference.EnumReference

// The branches of a when on an enum, each taking its entries, like Kotlin's A, B ->, or the
// collections holding the subject, like Kotlin's in allowed ->.
public interface EnumWhenScope<R, E : Enum<E>, T> {

    public fun Is(first: E, vararg rest: E, body: @BlockDsl BlockScope<R>.() -> T)

    public fun In(
        first: CollectionReference<EnumReference<E>>,
        vararg rest: CollectionReference<EnumReference<E>>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
