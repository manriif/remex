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
@file:Suppress("FunctionName", "DeprecatedCallableAddReplaceWith")

package remex.client.dsl.reference

import remex.adapter.Mapper
import remex.adapter.Twin
import remex.client.compiler.reference.NON_NULL_MESSAGE
import remex.client.compiler.reference.optional
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.CompositeReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.HandleReference
import remex.reference.OptionalReference
import remex.reference.ResourceReference
import remex.reference.StringReference

/**
 * The operations of nullable values, like Kotlin's `?.`, `?:` and `!!`.
 *
 * A nullable value is an `OptionalReference`, like a nullable field, or the result of a function
 * that may give `null`. A non-null value is also an optional of itself, so it passes where a
 * nullable one is expected. Two values of different kinds never compare or mix, and a check that a
 * non-null value is `null` does not compile.
 *
 * ```kotlin
 * val title by note.Subtitle OrElse Literal("untitled")
 * ```
 *
 * `Let`, whose transform may call functions, is a member of `ExpressionScope`.
 */
public interface OptionalOperations {

    /**
     * Tells whether this value is `null`, like Kotlin's `== null`.
     */
    public fun <T> OptionalReference<T>.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Tells whether this value is not `null`, like Kotlin's `!= null`.
     */
    public fun <T> OptionalReference<T>.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Returns the text of this value, like Kotlin's `toString`. A model reads like a data class,
     * and an absent value reads `null`.
     */
    public fun <T> OptionalReference<T>.ToString(): StringReference = optional.ToString()

    /**
     * Tells whether this value equals [other], like Kotlin's `==`. [other] may be a non-null value,
     * an optional or `Null`, of the same kind.
     */
    public infix fun <T : OptionalReference<T>> OptionalReference<T>.Equals(
        other: OptionalReference<T>
    ): BooleanReference = optional.Equals(other)

    /**
     * Tells whether this value differs from [other], like Kotlin's `!=`. [other] may be a non-null
     * value, an optional or `Null`, of the same kind.
     */
    public infix fun <T : OptionalReference<T>> OptionalReference<T>.NotEquals(
        other: OptionalReference<T>
    ): BooleanReference = optional.NotEquals(other)

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. With a nullable
     * [fallback], the result stays nullable. [fallback] runs only when this value is `null`, so
     * the functions it calls do too.
     */
    public infix fun <T : OptionalReference<T>> OptionalReference<T>.OrElse(
        fallback: OptionalReference<T>
    ): OptionalReference<T> = optional.OrElse(fallback)

    /**
     * Returns this value, or fails the program with a `NullPointerException` when it is `null`,
     * like Kotlin's `!!`.
     */
    public fun <T> OptionalReference<T>.OrThrow(): T = optional.OrThrow()

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <B : BuiltinReference<B>> OptionalReference<B>.OrElse(fallback: B): B =
        optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>> B.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>> B.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <B : BuiltinReference<B>> B.OrElse(fallback: B): B = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <B : BuiltinReference<B>> B.OrElse(
        fallback: OptionalReference<B>
    ): OptionalReference<B> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>> B.OrThrow(): B = optional.OrThrow()

    ///////////////////////////////////////////////////////////////////////////
    // Twin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <T : Twin<T>> OptionalReference<T>.OrElse(fallback: T): T =
        optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>> T.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>> T.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T : Twin<T>> T.OrElse(fallback: T): T = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T : Twin<T>> T.OrElse(
        fallback: OptionalReference<T>
    ): OptionalReference<T> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>> T.OrThrow(): T = optional.OrThrow()

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <T, M : Mapper<*, *>> OptionalReference<CompositeReference<T, M>>.OrElse(
        fallback: CompositeReference<T, M>
    ): CompositeReference<T, M> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.IsNull(): BooleanReference =
        optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.IsNotNull(): BooleanReference =
        optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.OrElse(
        fallback: CompositeReference<T, M>
    ): CompositeReference<T, M> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.OrElse(
        fallback: OptionalReference<CompositeReference<T, M>>
    ): OptionalReference<CompositeReference<T, M>> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.OrThrow(): CompositeReference<T, M> =
        optional.OrThrow()

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <T> OptionalReference<ResourceReference<T>>.OrElse(
        fallback: ResourceReference<T>
    ): ResourceReference<T> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> ResourceReference<T>.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> ResourceReference<T>.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> ResourceReference<T>.OrElse(
        fallback: ResourceReference<T>
    ): ResourceReference<T> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> ResourceReference<T>.OrElse(
        fallback: OptionalReference<ResourceReference<T>>
    ): OptionalReference<ResourceReference<T>> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> ResourceReference<T>.OrThrow(): ResourceReference<T> = optional.OrThrow()

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <T> OptionalReference<HandleReference<T>>.OrElse(
        fallback: HandleReference<T>
    ): HandleReference<T> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> HandleReference<T>.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> HandleReference<T>.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> HandleReference<T>.OrElse(
        fallback: HandleReference<T>
    ): HandleReference<T> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> HandleReference<T>.OrElse(
        fallback: OptionalReference<HandleReference<T>>
    ): OptionalReference<HandleReference<T>> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> HandleReference<T>.OrThrow(): HandleReference<T> = optional.OrThrow()

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <E> OptionalReference<FlowReference<E>>.OrElse(
        fallback: FlowReference<E>
    ): FlowReference<E> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowReference<E>.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowReference<E>.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowReference<E>.OrElse(
        fallback: FlowReference<E>
    ): FlowReference<E> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowReference<E>.OrElse(
        fallback: OptionalReference<FlowReference<E>>
    ): OptionalReference<FlowReference<E>> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowReference<E>.OrThrow(): FlowReference<E> = optional.OrThrow()

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns this value, or [fallback] when it is `null`, like Kotlin's `?:`. [fallback] runs only
     * when this value is `null`, so the functions it calls do too.
     */
    public infix fun <E> OptionalReference<FlowCollectorReference<E>>.OrElse(
        fallback: FlowCollectorReference<E>
    ): FlowCollectorReference<E> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowCollectorReference<E>.IsNull(): BooleanReference = optional.IsNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowCollectorReference<E>.IsNotNull(): BooleanReference = optional.IsNotNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowCollectorReference<E>.OrElse(
        fallback: FlowCollectorReference<E>
    ): FlowCollectorReference<E> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowCollectorReference<E>.OrElse(
        fallback: OptionalReference<FlowCollectorReference<E>>
    ): OptionalReference<FlowCollectorReference<E>> = optional.OrElse(fallback)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowCollectorReference<E>.OrThrow(): FlowCollectorReference<E> =
        optional.OrThrow()
}
