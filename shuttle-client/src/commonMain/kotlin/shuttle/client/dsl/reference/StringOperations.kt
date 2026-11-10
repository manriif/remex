@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.reference.ListReference
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.chars
import shuttle.client.compiler.reference.lines
import shuttle.client.compiler.reference.split
import shuttle.client.compiler.reference.impl
import shuttle.reference.BooleanReference
import shuttle.reference.CharReference
import shuttle.reference.IntReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference

public interface StringOperations {

    public val StringReference.Length: IntReference
        get() = impl.Length

    public fun StringReference.Get(index: IntReference): CharReference = impl.Get(index)

    public operator fun StringReference.get(index: IntReference): CharReference = Get(index)

    public fun StringReference.Get(index: Int): CharReference = impl.Get(index)

    public operator fun StringReference.get(index: Int): CharReference = Get(index)

    public fun StringReference.IsEmpty(): BooleanReference = impl.IsEmpty()

    public fun StringReference.IsNotEmpty(): BooleanReference = impl.IsNotEmpty()

    public fun StringReference.Contains(
        other: StringReference,
        ignoreCase: Boolean = false
    ): BooleanReference = impl.Contains(other, ignoreCase)

    public fun StringReference.Contains(
        other: String,
        ignoreCase: Boolean = false
    ): BooleanReference = impl.Contains(other, ignoreCase)

    public fun StringReference.StartsWith(
        other: StringReference,
        ignoreCase: Boolean = false
    ): BooleanReference = impl.StartsWith(other, ignoreCase)

    public fun StringReference.StartsWith(
        other: String,
        ignoreCase: Boolean = false
    ): BooleanReference = impl.StartsWith(other, ignoreCase)

    public fun StringReference.EndsWith(
        other: StringReference,
        ignoreCase: Boolean = false
    ): BooleanReference = impl.EndsWith(other, ignoreCase)

    public fun StringReference.EndsWith(
        other: String,
        ignoreCase: Boolean = false
    ): BooleanReference = impl.EndsWith(other, ignoreCase)

    public fun StringReference.Plus(other: OptionalReference<*>): StringReference = impl.Plus(other)

    public operator fun StringReference.plus(other: OptionalReference<*>): StringReference =
        Plus(other)

    public fun StringReference.Plus(other: String): StringReference = impl.Plus(other)

    public operator fun StringReference.plus(other: String): StringReference = Plus(other)

    public infix fun StringReference.LessThan(other: StringReference): BooleanReference =
        impl.LessThan(other)

    public infix fun StringReference.LessThanOrEqual(other: StringReference): BooleanReference =
        impl.LessThanOrEqual(other)

    public infix fun StringReference.GreaterThan(other: StringReference): BooleanReference =
        impl.GreaterThan(other)

    public infix fun StringReference.GreaterThanOrEqual(other: StringReference): BooleanReference =
        impl.GreaterThanOrEqual(other)

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's split. A limit of 0 splits at every delimiter.
    public fun StringReference.Split(
        delimiter: StringReference,
        ignoreCase: BooleanReference = LiteralScopeImpl.Literal(false),
        limit: IntReference = LiteralScopeImpl.Literal(0)
    ): ListReference<StringReference> = split(delimiter, ignoreCase, limit)

    public fun StringReference.Lines(): ListReference<StringReference> = lines()

    public fun StringReference.ToList(): ListReference<CharReference> = chars()
}
