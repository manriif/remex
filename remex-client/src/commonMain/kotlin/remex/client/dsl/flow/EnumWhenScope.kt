@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.literal.NullLiterals
import remex.reference.CollectionReference
import remex.reference.EnumReference

/**
 * The branches of a `When` on an enum. A branch takes entries, like Kotlin's `A, B ->`, or the
 * collections that may hold the entry, like Kotlin's `in allowed ->`.
 *
 * The collections may come from a function, like one of a service, which runs only when the
 * program tests its branch, as in Kotlin.
 *
 * A branch written without a body takes a guard, like `Is(Level.High).If(busy) { ... }`, and
 * `ElseIf` tests a condition alone, as [GuardedWhenScope] tells.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param E the enum
 * @param T the type of the value of each branch
 */
public interface EnumWhenScope<R, E : Enum<E>, T> : GuardedWhenScope<R, T> {

    /**
     * Adds a branch that runs [body] when the subject is one of the entries.
     */
    public fun Is(first: E, vararg rest: E, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being one of the entries, which [WhenBranch.If] completes
     * with a guard and a body.
     */
    public fun Is(first: E, vararg rest: E): WhenBranch<R, T>

    /**
     * Adds a branch that runs [body] when one of the collections holds the subject.
     */
    public fun In(
        first: CollectionReference<EnumReference<E>>,
        vararg rest: CollectionReference<EnumReference<E>>,
        body: @BlockDsl BlockScope<R>.() -> T
    )

    /**
     * Starts a branch for one of the collections holding the subject, which [WhenBranch.If]
     * completes with a guard and a body.
     */
    public fun In(
        first: CollectionReference<EnumReference<E>>,
        vararg rest: CollectionReference<EnumReference<E>>
    ): WhenBranch<R, T>
}

/**
 * The branches of a `When` on an enum that may be null, like Kotlin's `when` on a `Level?`. A null
 * subject matches only a branch of `Is(Null)`, or goes to `Else`.
 */
public interface NullableEnumWhenScope<R, E : Enum<E>, T> : EnumWhenScope<R, E, T> {

    /**
     * Adds a branch that runs [body] when the subject is null, like Kotlin's `null ->`.
     */
    public fun Is(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being null, which [WhenBranch.If] completes with a guard and
     * a body.
     */
    public fun Is(value: NullLiterals): WhenBranch<R, T>
}
