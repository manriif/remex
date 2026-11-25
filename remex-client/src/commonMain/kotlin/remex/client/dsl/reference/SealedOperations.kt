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

// A value of a sealed hierarchy, tested and narrowed by the companion of a class of it, or by the
// object of a case: SqlValue.Text, SqlValue.Null.
public interface SealedOperations {

    // Like Kotlin's is: whether the value is of the case, or of a case below the sealed class.
    // Null is of none.
    public fun <M : Any, S : M> SealedReference<M?>.Is(type: SealedType<S>): BooleanReference =
        isOf(type)

    // Like Kotlin's as: the value read as the case. It fails with a NullPointerException when
    // null, with a ClassCastException when of another case.
    public fun <M : Any, C : M, T> SealedReference<M?>.As(case: SealedCaseType<C, T>): T =
        asCase(case)

    // Like Kotlin's as?: absent when null or of another case.
    public fun <M : Any, C : M, T> SealedReference<M?>.AsOrNull(
        case: SealedCaseType<C, T>
    ): OptionalReference<T> = asCaseOrNull(case)

    // Like as and as? with a sealed class, the value narrowed to it.
    public fun <M : Any, S : M> SealedReference<M?>.As(type: SealedType<S>): SealedReference<S> =
        asType(type)

    public fun <M : Any, S : M> SealedReference<M?>.AsOrNull(
        type: SealedType<S>
    ): SealedReference<S?> = asTypeOrNull(type)

    // A null value of the sealed class, like a variable starting null: var found by Null(Shape).
    public fun <M : Any> Null(type: SealedType<M>): SealedReference<M?> = sealedNull(type)

    public fun <M : Any> SealedReference<M?>.IsNull(): BooleanReference = isNull()

    public fun <M : Any> SealedReference<M?>.IsNotNull(): BooleanReference = isNotNull()

    // Like Kotlin's !!, a null value fails with a NullPointerException.
    public fun <M : Any> SealedReference<M?>.OrThrow(): SealedReference<M> = orThrow()

    // Like the toString of a data class, the text of its case, or "null".
    public fun SealedReference<*>.ToString(): StringReference = textOf(sealed())

    // Equal when of the same case with equal fields, like data classes, or both null.
    public infix fun <M : Any> SealedReference<M?>.Equals(
        other: SealedReference<M?>
    ): BooleanReference = equalsOf(sealed(), other.sealed())

    public infix fun <M : Any> SealedReference<M?>.NotEquals(
        other: SealedReference<M?>
    ): BooleanReference = Equals(other).impl.Not()

    ///////////////////////////////////////////////////////////////////////////
    // Cases
    ///////////////////////////////////////////////////////////////////////////

    // The twin of a case is a model and a sealed value at once, so these take it before the
    // operations of either.

    public fun SealedTwin<*, *>.ToString(): StringReference = textOf(this)

    public fun SealedTwin<*, *>.IsNull(): BooleanReference = isNull()

    public fun SealedTwin<*, *>.IsNotNull(): BooleanReference = isNotNull()

    public infix fun SealedTwin<*, *>.Equals(other: SealedReference<*>): BooleanReference =
        equalsOf(sealed(), other.sealed())

    public infix fun SealedTwin<*, *>.NotEquals(other: SealedReference<*>): BooleanReference =
        Equals(other).impl.Not()
}
