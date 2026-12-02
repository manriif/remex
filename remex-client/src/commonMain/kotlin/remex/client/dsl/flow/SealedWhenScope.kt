@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.adapter.SealedCaseType
import remex.adapter.SealedType
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.ExpressionScope
import remex.reference.CollectionReference
import remex.reference.SealedReference

/**
 * The branches of a `When` on a sealed value. A branch takes a case, a sealed class below the root,
 * or the collections that may hold the value.
 *
 * The collections may come from a function, like one of a service, which runs only when the
 * program tests its branch, as in Kotlin.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param M the root of the sealed model
 * @param T the type of the value of each branch
 */
public interface SealedWhenScope<R, M : Any, T> : ExpressionScope<R> {

    /**
     * Adds a branch that runs [body] when the value is of [case], like Kotlin's `is`. [body] gets
     * the value as that case, to read its fields.
     *
     * ```kotlin
     * Is(Shape.Circle) { circle -> Echo(circle.Radius.ToString()) }
     * ```
     */
    public fun <C : M, V> Is(
        case: SealedCaseType<C, V>,
        body: @BlockDsl BlockScope<R>.(value: V) -> T
    )

    /**
     * Adds a branch that runs [body] when the value is of a case below the sealed class [type],
     * like Kotlin's `is` on a sealed class. [body] gets the value as that class.
     */
    public fun <S : M> In(
        type: SealedType<S>,
        body: @BlockDsl BlockScope<R>.(value: SealedReference<S>) -> T
    )

    /**
     * Adds a branch that runs [body] when one of the collections holds the value, like Kotlin's
     * `in allowed ->`. Two values are equal when their cases and their fields are, like data
     * classes.
     */
    public fun In(
        first: CollectionReference<SealedReference<M>>,
        vararg rest: CollectionReference<SealedReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
