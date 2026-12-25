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

package remex.client.dsl.reference

import remex.adapter.SealedCaseType
import remex.adapter.SealedTwin
import remex.adapter.SealedType
import remex.client.compiler.reference.asCase
import remex.client.compiler.reference.asCaseOrNull
import remex.client.compiler.reference.asType
import remex.client.compiler.reference.asTypeOrNull
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.isNotNull
import remex.client.compiler.reference.isNull
import remex.client.compiler.reference.isOf
import remex.client.compiler.reference.orThrow
import remex.client.compiler.reference.sealed
import remex.client.compiler.reference.sealedNull
import remex.client.compiler.reference.textOf
import remex.reference.BooleanReference
import remex.reference.OptionalReference
import remex.reference.SealedReference
import remex.reference.StringReference

/**
 * The operations of the values of a sealed model, like Kotlin's `is`, `as` and `as?`.
 *
 * A case is named by the companion of its class, or by its object for an object case, like
 * `Shape.Circle` or `Shape.Empty`. A sealed class below the root is named the same way.
 *
 * ```kotlin
 * If(shape.Is(Shape.Circle)) {
 *     val circle by shape.As(Shape.Circle)
 *     Echo(circle.Radius.ToString())
 * }
 * ```
 */
public interface SealedOperations {

    /**
     * Tells whether this value is of [type], a case or a sealed class below the root, like Kotlin's
     * `is`. A `null` value is of none.
     */
    public fun <M : Any, S : M> SealedReference<M?>.Is(type: SealedType<S>): BooleanReference =
        isOf(type)

    /**
     * Returns this value as [case], to read its fields, like Kotlin's `as`. It throws a
     * `NullPointerException` when the value is `null`, and a `ClassCastException` when it is
     * another case.
     */
    public fun <M : Any, C : M, T> SealedReference<M?>.As(case: SealedCaseType<C, T>): T =
        asCase(case)

    /**
     * Returns this value as [case], or `null` when it is another case or `null`, like Kotlin's
     * `as?`.
     */
    public fun <M : Any, C : M, T> SealedReference<M?>.AsOrNull(
        case: SealedCaseType<C, T>
    ): OptionalReference<T> = asCaseOrNull(case)

    /**
     * Returns this value as the sealed class [type], like Kotlin's `as`. It throws a
     * `NullPointerException` when the value is `null`, and a `ClassCastException` when its case is
     * not below [type].
     */
    public fun <M : Any, S : M> SealedReference<M?>.As(type: SealedType<S>): SealedReference<S> =
        asType(type)

    /**
     * Returns this value as the sealed class [type], or `null` when its case is not below [type] or
     * it is `null`, like Kotlin's `as?`.
     */
    public fun <M : Any, S : M> SealedReference<M?>.AsOrNull(
        type: SealedType<S>
    ): SealedReference<S?> = asTypeOrNull(type)

    /**
     * Returns a typed `null` of the sealed class [type], for a variable that starts `null`, as in
     * `var found by Null(Shape)`.
     */
    public fun <M : Any> Null(type: SealedType<M>): SealedReference<M?> = sealedNull(type)

    /**
     * Tells whether this value is `null`, like Kotlin's `== null`.
     */
    public fun <M : Any> SealedReference<M?>.IsNull(): BooleanReference = isNull()

    /**
     * Tells whether this value is not `null`, like Kotlin's `!= null`.
     */
    public fun <M : Any> SealedReference<M?>.IsNotNull(): BooleanReference = isNotNull()

    /**
     * Returns this value, or throws a `NullPointerException` when it is `null`, like Kotlin's `!!`.
     */
    public fun <M : Any> SealedReference<M?>.OrThrow(): SealedReference<M> = orThrow()

    /**
     * Returns the text of this value, like the `toString` of a data class, or `null` when it is
     * absent.
     */
    public fun SealedReference<*>.ToString(): StringReference = textOf(sealed())

    /**
     * Tells whether this value equals [other], like data classes. Two values are equal when they
     * have the same case and equal fields, or are both `null`.
     */
    public infix fun <M : Any> SealedReference<M?>.Equals(
        other: SealedReference<M?>
    ): BooleanReference = equalsOf(sealed(), other.sealed())

    /**
     * Tells whether this value differs from [other], like data classes.
     */
    public infix fun <M : Any> SealedReference<M?>.NotEquals(
        other: SealedReference<M?>
    ): BooleanReference = Equals(other).impl.Not()

    ///////////////////////////////////////////////////////////////////////////
    // Cases
    ///////////////////////////////////////////////////////////////////////////

    // The twin of a case is a model and a sealed value at once, so these take it before the
    // operations of either.

    /**
     * Returns the text of this value, like the `toString` of a data class.
     */
    public fun SealedTwin<*, *>.ToString(): StringReference = textOf(this)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    public fun SealedTwin<*, *>.IsNull(): BooleanReference = isNull()

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    public fun SealedTwin<*, *>.IsNotNull(): BooleanReference = isNotNull()

    /**
     * Tells whether this value equals [other], like data classes.
     */
    public infix fun SealedTwin<*, *>.Equals(other: SealedReference<*>): BooleanReference =
        equalsOf(sealed(), other.sealed())

    /**
     * Tells whether this value differs from [other], like data classes.
     */
    public infix fun SealedTwin<*, *>.NotEquals(other: SealedReference<*>): BooleanReference =
        Equals(other).impl.Not()
}
