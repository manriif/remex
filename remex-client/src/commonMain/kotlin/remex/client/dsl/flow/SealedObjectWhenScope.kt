/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.literal.NullLiterals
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
 * A branch written without a body takes a guard, like `Is(Signal.Stop).If(busy) { ... }`, and
 * `ElseIf` tests a condition alone, as [GuardedWhenScope] tells.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param M the root of the hierarchy
 * @param V the type of the subject
 * @param T the type of the value of each branch
 */
public interface SealedObjectWhenScope<R, M : Any, V : Reference, T> : GuardedWhenScope<R, T> {

    /**
     * Adds a branch that runs [body] when the subject is one of the objects, or an object of the
     * class of one of the companions.
     */
    public fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being one of the objects, or an object of the class of one
     * of the companions, which [WhenBranch.If] completes with a guard and a body.
     */
    public fun Is(first: M, vararg rest: M): WhenBranch<R, T>

    /**
     * Adds a branch that runs [body] when the subject is one of the objects.
     */
    public fun Equals(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being one of the objects, which [WhenBranch.If] completes
     * with a guard and a body.
     */
    public fun Equals(first: M, vararg rest: M): WhenBranch<R, T>

    /**
     * Adds a branch that runs [body] when one of the collections holds the subject.
     */
    public fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    )

    /**
     * Starts a branch for one of the collections holding the subject, which [WhenBranch.If]
     * completes with a guard and a body.
     */
    public fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>
    ): WhenBranch<R, T>
}

/**
 * The branches of a `When` on an object of a sealed hierarchy that may be null. A null subject
 * matches only a branch of `Is(Null)`, or goes to `Else`.
 */
public interface NullableSealedObjectWhenScope<R, M : Any, V : Reference, T> :
    SealedObjectWhenScope<R, M, V, T> {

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
