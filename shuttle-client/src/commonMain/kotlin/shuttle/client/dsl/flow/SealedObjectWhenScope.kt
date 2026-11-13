package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope

// The branches of a when on a sealed hierarchy of objects. Is takes what each value stands for,
// like Kotlin's is: an object itself, or the whole class of a companion. Equals takes the values
// themselves, like Kotlin's value branches.
public interface SealedObjectWhenScope<R, M : Any, T> {

    public fun Is(vararg values: M, body: @BlockDsl BlockScope<R>.() -> T)

    public fun Equals(vararg values: M, body: @BlockDsl BlockScope<R>.() -> T)
}
