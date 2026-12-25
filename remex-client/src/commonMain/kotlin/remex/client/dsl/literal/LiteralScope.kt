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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.literal

import remex.adapter.Adapter
import remex.adapter.Mapper
import remex.adapter.Twin
import remex.annotation.RemexGeneratedApi
import remex.client.compiler.literal.Literals
import remex.client.compiler.literal.NullLiteralsImpl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.compareTo
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.textOf
import remex.client.dsl.BlockDsl
import remex.client.dsl.reference.ArrayOperations
import remex.client.dsl.reference.BooleanOperations
import remex.client.dsl.reference.ByteArrayOperations
import remex.client.dsl.reference.ByteOperations
import remex.client.dsl.reference.CharOperations
import remex.client.dsl.reference.CollectionOperations
import remex.client.dsl.reference.CompositeOperations
import remex.client.dsl.reference.DoubleOperations
import remex.client.dsl.reference.EnumOperations
import remex.client.dsl.reference.FloatOperations
import remex.client.dsl.reference.IntOperations
import remex.client.dsl.reference.ListOperations
import remex.client.dsl.reference.LongOperations
import remex.client.dsl.reference.MapOperations
import remex.client.dsl.reference.NumberOperations
import remex.client.dsl.reference.OptionalOperations
import remex.client.dsl.reference.SealedOperations
import remex.client.dsl.reference.SetOperations
import remex.client.dsl.reference.ShortOperations
import remex.client.dsl.reference.StringOperations
import remex.client.dsl.reference.TupleOperations
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.OptionalReference
import remex.reference.ShortReference
import remex.reference.StringReference
import remex.reference.TypedReference
import kotlin.reflect.KClass

/**
 * The literals of a program and the operations of its references, like the operators and the
 * functions of the Kotlin types.
 *
 * Every scope of a program offers it. [Literal] turns a Kotlin value into a reference. The
 * operations of a reference keep their Kotlin names, capitalized, like `Trim()` or `Size`. A
 * comparison is an infix function, like `GreaterThan` or `Equals`, since the comparison operators
 * of Kotlin return a `Boolean` that only the client could compute.
 *
 * ```kotlin
 * val name by order.Customer.Trim().Lowercase()
 * val large by total GreaterThan Literal(500)
 * ```
 */
@BlockDsl
public interface LiteralScope :
    BooleanOperations,
    NumberOperations,
    ByteOperations,
    ShortOperations,
    IntOperations,
    LongOperations,
    FloatOperations,
    DoubleOperations,
    CharOperations,
    StringOperations,
    ByteArrayOperations,
    OptionalOperations,
    SealedOperations,
    CompositeOperations,
    EnumOperations,
    CollectionOperations,
    ListOperations,
    SetOperations,
    MapOperations,
    ArrayOperations,
    TupleOperations {

    ///////////////////////////////////////////////////////////////////////////
    // Null
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The `null` of a program, like Kotlin's `null`, which takes the type of the value that it is
     * compared with or of the place that it fills.
     *
     * It fits a nullable field of a model, as in `Summary(title = Null)`, and a `var` of a nullable
     * type, as in `var count: OptionalReference<IntReference> by Null`. Where nothing gives it a
     * type, like a `var` declared without one, a typed `null` such as `Null(Int)` takes its place.
     */
    public val Null: NullLiterals
        get() = NullLiteralsImpl

    /**
     * Returns an absent model, typed by the companion of the model, like `Null(Span)`.
     *
     * A `var` that starts with it can later hold a model, as in `var later by Null(Span)`.
     */
    public fun <M : Twin<M>> Null(adapter: Adapter<*, M>): OptionalReference<M> =
        Literals.Null(adapter)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Boolean.Companion): OptionalReference<BooleanReference> =
        NullLiteralsImpl.of(BuiltinType.Boolean)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Byte.Companion): OptionalReference<ByteReference> =
        NullLiteralsImpl.of(BuiltinType.Byte)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Short.Companion): OptionalReference<ShortReference> =
        NullLiteralsImpl.of(BuiltinType.Short)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Int.Companion): OptionalReference<IntReference> =
        NullLiteralsImpl.of(BuiltinType.Int)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Long.Companion): OptionalReference<LongReference> =
        NullLiteralsImpl.of(BuiltinType.Long)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Float.Companion): OptionalReference<FloatReference> =
        NullLiteralsImpl.of(BuiltinType.Float)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Double.Companion): OptionalReference<DoubleReference> =
        NullLiteralsImpl.of(BuiltinType.Double)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: Char.Companion): OptionalReference<CharReference> =
        NullLiteralsImpl.of(BuiltinType.Char)

    /**
     * Returns a typed `null`, called with the companion of the type, like `Null(Int)`, for a place
     * that gives `null` no type, like a `var` that later holds a value.
     */
    public fun Null(type: String.Companion): OptionalReference<StringReference> =
        NullLiteralsImpl.of(BuiltinType.String)

    /**
     * Returns a typed `null` for a byte array, as in `Null(ByteArray::class)`, since `ByteArray`
     * has no companion.
     */
    public fun Null(type: KClass<ByteArray>): OptionalReference<ByteArrayReference> =
        NullLiteralsImpl.of(BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program, like
     * `Literal(true)`.
     */
    public fun Literal(value: Boolean): BooleanReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Byte): ByteReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Short): ShortReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Int): IntReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Long): LongReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Float): FloatReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Double): DoubleReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: Char): CharReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     */
    public fun Literal(value: String): StringReference = Literals.Literal(value)

    /**
     * Turns the Kotlin [value] into a reference, as a constant of the program.
     *
     * The program holds a copy, so later changes to the array do not reach it.
     */
    public fun Literal(value: ByteArray): ByteArrayReference = Literals.Literal(value)

    ///////////////////////////////////////////////////////////////////////////
    // Optional builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Boolean?): OptionalReference<BooleanReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Byte?): OptionalReference<ByteReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Short?): OptionalReference<ShortReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Int?): OptionalReference<IntReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Long?): OptionalReference<LongReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Float?): OptionalReference<FloatReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Double?): OptionalReference<DoubleReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: Char?): OptionalReference<CharReference> =
        Literals.Literal(value)

    /**
     * Turns the nullable Kotlin [value] into a reference, as a constant of the program, absent
     * when it is null.
     */
    public fun Literal(value: String?): OptionalReference<StringReference> =
        Literals.Literal(value)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Turns [value] into a reference of its composite, through [mapper] and [transfer]. The
     * generated `Literal` of each composite calls it, as in `Literal(5.seconds)`.
     */
    @RemexGeneratedApi
    public fun <T, M : Mapper<*, *>, X, P> CompositeLiteral(
        value: T,
        mapper: Mapper<T, X>,
        transfer: Adapter<X, P>
    ): CompositeReference<T, M> = Literals.CompositeLiteral(value, mapper, transfer)

    /**
     * Turns the nullable [value] into a reference of its composite, absent when it is null. The
     * generated `Literal` of each composite calls it.
     */
    @RemexGeneratedApi
    public fun <T, M : Mapper<*, *>, X, P> OptionalCompositeLiteral(
        value: T?,
        mapper: Mapper<T, X>,
        transfer: Adapter<X, P>
    ): OptionalReference<CompositeReference<T, M>> =
        Literals.OptionalCompositeLiteral(value, mapper, transfer)

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Gives the text of this model, like the `toString` of a data class, as in
     * `Range(start=1, end=null)`.
     */
    public fun Twin<*>.ToString(): StringReference = textOf(this)

    /**
     * Tells whether this model equals [other], field by field, like data classes.
     */
    public infix fun <T : Twin<T>> T.Equals(other: T): BooleanReference = equalsOf(this, other)

    /**
     * Tells whether this model differs from [other] in a field, like data classes.
     */
    public infix fun <T : Twin<T>> T.NotEquals(other: T): BooleanReference =
        equalsOf(this, other).impl.Not()

    /**
     * Compares this model with [other], like Kotlin's `compareTo`, and gives a negative number,
     * zero or a positive number. The model implements `Comparable`, and the server rebuilds both
     * values to compare them.
     *
     * ```
     * @Model
     * class Version(val major: Int, val minor: Int) : Comparable<Version> {
     *
     *     override fun compareTo(other: Version): Int =
     *         compareValuesBy(this, other, Version::major, Version::minor)
     * }
     *
     * // In a program, with two versions.
     * val outdated by installed LessThan required
     * ```
     */
    public fun <M : Comparable<M>, T> T.CompareTo(
        other: T
    ): IntReference where T : Twin<T>, T : TypedReference<M> = compareTo(other)

    /**
     * Tells whether this model comes before [other], like Kotlin's `<`.
     */
    public infix fun <M : Comparable<M>, T> T.LessThan(
        other: T
    ): BooleanReference where T : Twin<T>, T : TypedReference<M> =
        compareTo(other).impl.LessThan(Zero)

    /**
     * Tells whether this model comes before [other] or equals it, like Kotlin's `<=`.
     */
    public infix fun <M : Comparable<M>, T> T.LessThanOrEqual(
        other: T
    ): BooleanReference where T : Twin<T>, T : TypedReference<M> =
        compareTo(other).impl.LessThanOrEqual(Zero)

    /**
     * Tells whether this model comes after [other], like Kotlin's `>`.
     */
    public infix fun <M : Comparable<M>, T> T.GreaterThan(
        other: T
    ): BooleanReference where T : Twin<T>, T : TypedReference<M> =
        compareTo(other).impl.GreaterThan(Zero)

    /**
     * Tells whether this model comes after [other] or equals it, like Kotlin's `>=`.
     */
    public infix fun <M : Comparable<M>, T> T.GreaterThanOrEqual(
        other: T
    ): BooleanReference where T : Twin<T>, T : TypedReference<M> =
        compareTo(other).impl.GreaterThanOrEqual(Zero)
}

private val Zero: IntReference
    get() = Literals.Literal(0)
