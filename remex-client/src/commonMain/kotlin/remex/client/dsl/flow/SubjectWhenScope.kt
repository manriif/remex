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
 * The branches of a `When` with a subject. Each branch takes the values that the subject may
 * equal, or the collections that may hold it, and the first branch that matches runs.
 *
 * The subject is read once, before the branches. The values of a branch may come from a function,
 * like one of a service, which runs only when the program tests its branch, as in Kotlin.
 *
 * A branch written without a body takes a guard, like `Equals(0).If(strict) { ... }`, and `ElseIf`
 * tests a condition alone, as [GuardedWhenScope] tells.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param V the type of the subject
 * @param T the type of the value of each branch
 */
public interface ReferenceWhenScope<R, V : Reference, T> : GuardedWhenScope<R, T> {

    /**
     * Adds a branch that runs [body] when the subject equals one of the values, like Kotlin's
     * `a, b ->`.
     */
    public fun Equals(first: V, vararg rest: V, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being equal to one of the values, which [WhenBranch.If]
     * completes with a guard and a body.
     */
    public fun Equals(first: V, vararg rest: V): WhenBranch<R, T>

    /**
     * Adds a branch that runs [body] when one of the collections holds the subject, like Kotlin's
     * `in a, in b ->`.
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

// The subject is a reference, so the two Equals erase differently, which Wasm needs to tell them
// apart.

/**
 * The branches of a `When` whose subject has a Kotlin type, like a `StringReference`. A branch
 * also takes Kotlin values, as in `Equals("draft", "new") { ... }`.
 *
 * @param K the Kotlin type of the subject, like `String`
 */
public interface SubjectWhenScope<R, V : Reference, K, T> : ReferenceWhenScope<R, V, T> {

    /**
     * Adds a branch that runs [body] when the subject equals one of the Kotlin values, like
     * Kotlin's `a, b ->`.
     */
    public fun Equals(first: K, vararg rest: K, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being equal to one of the Kotlin values, which
     * [WhenBranch.If] completes with a guard and a body.
     */
    public fun Equals(first: K, vararg rest: K): WhenBranch<R, T>
}

/**
 * The branches of a `When` whose subject has an order, like a number or a text. A branch also
 * takes Kotlin ranges, as in `In(1..9) { ... }`.
 */
public interface RangeWhenScope<R, V : Reference, K : Comparable<K>, T> :
    SubjectWhenScope<R, V, K, T> {

    /**
     * Adds a branch that runs [body] when one of the Kotlin ranges holds the subject, like Kotlin's
     * `in a..b ->`.
     */
    public fun In(
        first: ClosedRange<K>,
        vararg rest: ClosedRange<K>,
        body: @BlockDsl BlockScope<R>.() -> T
    )

    /**
     * Starts a branch for one of the Kotlin ranges holding the subject, which [WhenBranch.If]
     * completes with a guard and a body.
     */
    public fun In(first: ClosedRange<K>, vararg rest: ClosedRange<K>): WhenBranch<R, T>
}

/**
 * The branches of a `When` whose subject is a builtin that may be null, like Kotlin's `when` on an
 * `Int?`. A null subject matches only a branch of `Equals(Null)`, or goes to `Else`, so no range
 * holds it.
 */
public interface NullableWhenScope<R, V : Reference, K : Comparable<K>, T> :
    RangeWhenScope<R, V, K, T> {

    /**
     * Adds a branch that runs [body] when the subject is null, like Kotlin's `null ->`.
     */
    public fun Equals(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Starts a branch for the subject being null, which [WhenBranch.If] completes with a guard and
     * a body.
     */
    public fun Equals(value: NullLiterals): WhenBranch<R, T>
}
