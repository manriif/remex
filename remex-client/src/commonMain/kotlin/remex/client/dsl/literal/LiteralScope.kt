@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.literal

import remex.adapter.ExportAdapter
import remex.adapter.TransferAdapter
import remex.adapter.Twin
import remex.annotation.RemexGeneratedApi
import remex.client.dsl.BlockDsl
import remex.client.dsl.reference.BooleanOperations
import remex.client.dsl.reference.NumberOperations
import remex.client.dsl.reference.ByteOperations
import remex.client.dsl.reference.ShortOperations
import remex.client.dsl.reference.IntOperations
import remex.client.dsl.reference.LongOperations
import remex.client.dsl.reference.FloatOperations
import remex.client.dsl.reference.DoubleOperations
import remex.client.dsl.reference.CharOperations
import remex.client.dsl.reference.StringOperations
import remex.client.dsl.reference.ByteArrayOperations
import remex.client.dsl.reference.OptionalOperations
import remex.client.dsl.reference.SealedOperations
import remex.client.dsl.reference.CompositeOperations
import remex.client.dsl.reference.EnumOperations
import remex.client.dsl.reference.ArrayOperations
import remex.client.dsl.reference.CollectionOperations
import remex.client.dsl.reference.ListOperations
import remex.client.dsl.reference.SetOperations
import remex.client.dsl.reference.MapOperations
import remex.client.dsl.reference.PairOperations
import kotlin.reflect.KClass
import remex.adapter.Mapper
import remex.reference.OptionalReference
import remex.reference.BooleanReference
import remex.reference.ByteReference
import remex.reference.ShortReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.FloatReference
import remex.reference.DoubleReference
import remex.reference.CharReference
import remex.reference.StringReference
import remex.reference.ByteArrayReference
import remex.reference.CompositeReference

// Programs reach the operations of their references through it, like the operators of Kotlin.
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
    PairOperations {

    public val Null: NullLiterals

    // An absent model with the shape of its twin, so a var holding it can later hold a model.
    // Called with the model's companion, like Null(Span).
    public fun <M : Twin<M>> Null(adapter: ExportAdapter<M, *>): OptionalReference<M>

    // A typed null, called with the builtin's companion, like Null(Int).
    public fun Null(type: Boolean.Companion): OptionalReference<BooleanReference>

    public fun Null(type: Byte.Companion): OptionalReference<ByteReference>

    public fun Null(type: Short.Companion): OptionalReference<ShortReference>

    public fun Null(type: Int.Companion): OptionalReference<IntReference>

    public fun Null(type: Long.Companion): OptionalReference<LongReference>

    public fun Null(type: Float.Companion): OptionalReference<FloatReference>

    public fun Null(type: Double.Companion): OptionalReference<DoubleReference>

    public fun Null(type: Char.Companion): OptionalReference<CharReference>

    public fun Null(type: String.Companion): OptionalReference<StringReference>

    // ByteArray has no companion, so its class stands for it, like for any such type.
    public fun Null(type: KClass<ByteArray>): OptionalReference<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun Literal(value: Boolean): BooleanReference

    public fun Literal(value: Byte): ByteReference

    public fun Literal(value: Short): ShortReference

    public fun Literal(value: Int): IntReference

    public fun Literal(value: Long): LongReference

    public fun Literal(value: Float): FloatReference

    public fun Literal(value: Double): DoubleReference

    public fun Literal(value: Char): CharReference

    public fun Literal(value: String): StringReference

    // The program holds a copy, so later changes to the array do not reach it.
    public fun Literal(value: ByteArray): ByteArrayReference

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public fun Literal(value: Boolean?): OptionalReference<BooleanReference>

    public fun Literal(value: Byte?): OptionalReference<ByteReference>

    public fun Literal(value: Short?): OptionalReference<ShortReference>

    public fun Literal(value: Int?): OptionalReference<IntReference>

    public fun Literal(value: Long?): OptionalReference<LongReference>

    public fun Literal(value: Float?): OptionalReference<FloatReference>

    public fun Literal(value: Double?): OptionalReference<DoubleReference>

    public fun Literal(value: Char?): OptionalReference<CharReference>

    public fun Literal(value: String?): OptionalReference<StringReference>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The literal of a composite, built by the Literal function its service generates.
    @RemexGeneratedApi
    public fun <T, M : Mapper<*, *>, X, P> CompositeLiteral(
        value: T,
        mapper: Mapper<T, X>,
        transfer: TransferAdapter<X, P>
    ): CompositeReference<T, M>

    // The literal of a nullable composite, absent with the shape of its transfer.
    @RemexGeneratedApi
    public fun <T, M : Mapper<*, *>, X, P> OptionalCompositeLiteral(
        value: T?,
        mapper: Mapper<T, X>,
        transfer: TransferAdapter<X, P>
    ): OptionalReference<CompositeReference<T, M>>

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    // Like a data class: Range(start=1, end=null).
    public fun Twin<*>.ToString(): StringReference

    // Equal when every field is.
    public infix fun <T : Twin<T>> T.Equals(other: T): BooleanReference

    public infix fun <T : Twin<T>> T.NotEquals(other: T): BooleanReference
}
