package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope

// The branches of a when on an enum, each taking its entries, like Kotlin's A, B ->.
public interface EnumWhenScope<R, E : Enum<E>, T> {

    public fun Is(vararg entries: E, body: @BlockDsl BlockScope<R>.() -> T)
}
