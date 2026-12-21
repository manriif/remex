@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.adapter.SealedCaseType
import remex.adapter.SealedType
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.literal.NullLiterals
import remex.reference.CollectionReference
import remex.reference.SealedReference

/**
 * The branches of a `When` on a sealed value. A branch takes a case, a sealed class below the root,
 * or the collections that may hold the value.
 *
 * The collections may come from a function, like one of a service, which runs only when the
 * program tests its branch, as in Kotlin.
 *
 * A branch written without a body takes a guard, which reads the value as the case of the branch
 * as [WhenCaseBranch] tells. `ElseIf` tests a condition alone, as [GuardedWhenScope] tells.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param M the root of the sealed model
 * @param T the type of the value of each branch
 */
public interface SealedWhenScope<R, M : Any, T> : GuardedWhenScope<R, T> {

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
     * Starts a branch for the value being of [case], which [WhenCaseBranch.If] completes with a
     * guard and a body.
     *
     * ```kotlin
     * Is(Shape.Circle).If({ circle -> circle.Radius GreaterThan Literal(9) }) { circle ->
     *     Echo("large circle")
     * }
     * ```
     */
    public fun <C : M, V> Is(case: SealedCaseType<C, V>): WhenCaseBranch<R, V, T>

    /**
     * Adds a branch that runs [body] when the value is of a case below the sealed class [type],
     * like Kotlin's `is` on a sealed class. [body] gets the value as that class.
     */
    public fun <S : M> In(
        type: SealedType<S>,
        body: @BlockDsl BlockScope<R>.(value: SealedReference<S>) -> T
    )

    /**
     * Starts a branch for the value being of a case below the sealed class [type], which
     * [WhenCaseBranch.If] completes with a guard and a body.
     */
    public fun <S : M> In(type: SealedType<S>): WhenCaseBranch<R, SealedReference<S>, T>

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

    /**
     * Starts a branch for one of the collections holding the value, which [WhenBranch.If]
     * completes with a guard and a body.
     */
    public fun In(
        first: CollectionReference<SealedReference<M>>,
        vararg rest: CollectionReference<SealedReference<M>>
    ): WhenBranch<R, T>
}

/**
 * The branches of a `When` on a sealed value that may be null, like Kotlin's `when` on a `Shape?`.
 * A null value matches only a branch of `Is(Null)`, or goes to `Else`.
 */
public interface NullableSealedWhenScope<R, M : Any, T> : SealedWhenScope<R, M, T> {

    /**
     * Adds a branch that runs [body] when the value is null, like Kotlin's `null ->`.
     */
    public fun Is(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the value being null, which [WhenBranch.If] completes with a guard and a
     * body.
     */
    public fun Is(value: NullLiterals): WhenBranch<R, T>
}
