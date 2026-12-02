@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.ExpressionScope
import remex.reference.CollectionReference
import remex.reference.Reference

/**
 * The branches of a `When` on a sealed hierarchy of objects, like result codes.
 *
 * `Is` takes what each object stands for, like Kotlin's `is`. A plain object stands for itself,
 * and the companion of a class for every object of that class. `Equals` takes the objects
 * themselves, like the value branches of Kotlin. `In` takes the collections that may hold the
 * subject.
 *
 * The collections may come from a function, like one of a service, which runs only when the
 * program tests its branch, as in Kotlin.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param M the root of the hierarchy
 * @param V the type of the subject
 * @param T the type of the value of each branch
 */
public interface SealedObjectWhenScope<R, M : Any, V : Reference, T> : ExpressionScope<R> {

    /**
     * Adds a branch that runs [body] when the subject is one of the objects, or an object of the
     * class of one of the companions.
     */
    public fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Adds a branch that runs [body] when the subject is one of the objects.
     */
    public fun Equals(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Adds a branch that runs [body] when one of the collections holds the subject.
     */
    public fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
