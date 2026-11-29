package remex.adapter

import kotlinx.coroutines.flow.Flow
import remex.annotation.RemexGeneratedApi
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.FlowReference
import remex.reference.HandleReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.LongReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.ResourceReference
import remex.reference.SealedReference
import remex.reference.SetReference
import remex.reference.ShortReference
import remex.reference.StringReference
import remex.reference.TripleReference

/**
 * Converts the leaves of a received export to Kotlin values, for [ExportAdapter.convert]. Each
 * kind of leaf has its own function.
 */
@RemexGeneratedApi
public interface Converter {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    public val BooleanReference.booleanValue: Boolean

    public val ByteReference.byteValue: Byte

    public val ShortReference.shortValue: Short

    public val IntReference.intValue: Int

    public val LongReference.longValue: Long

    public val FloatReference.floatValue: Float

    public val DoubleReference.doubleValue: Double

    public val CharReference.charValue: Char

    public val StringReference.stringValue: String

    public val ByteArrayReference.byteArrayValue: ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public val OptionalReference<BooleanReference>.optionalBooleanValue: Boolean?

    public val OptionalReference<ByteReference>.optionalByteValue: Byte?

    public val OptionalReference<ShortReference>.optionalShortValue: Short?

    public val OptionalReference<IntReference>.optionalIntValue: Int?

    public val OptionalReference<LongReference>.optionalLongValue: Long?

    public val OptionalReference<FloatReference>.optionalFloatValue: Float?

    public val OptionalReference<DoubleReference>.optionalDoubleValue: Double?

    public val OptionalReference<CharReference>.optionalCharValue: Char?

    public val OptionalReference<StringReference>.optionalStringValue: String?

    public val OptionalReference<ByteArrayReference>.optionalByteArrayValue: ByteArray?

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Converts a handle. Only the server converts one, since the client never receives it.
     */
    public val <T> HandleReference<T>.handleValue: ServerHandle<T>

    public val <T> ResourceReference<T>.resourceValue: ResourceHandle<T>

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O

    public fun <T, O> OptionalReference<T>.optionalModelValue(adapter: ExportAdapter<T, O>): O?

    /**
     * Converts a value of a type parameter with the adapter of its type argument.
     */
    public fun <T, O> T.genericValue(adapter: ExportAdapter<T, O>): O

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Converts a flow to a cold flow. Each collection runs it again on the server.
     */
    public fun <T, O> FlowReference<T>.flowValue(adapter: ExportAdapter<T, O>): Flow<O>

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, O> ListReference<T>.listValue(adapter: ExportAdapter<T, O>): List<O>

    public fun <T, O> SetReference<T>.setValue(adapter: ExportAdapter<T, O>): Set<O>

    public fun <K, V, KO, VO> MapReference<K, V>.mapValue(
        key: ExportAdapter<K, KO>,
        value: ExportAdapter<V, VO>
    ): Map<KO, VO>

    /**
     * Converts an array to its elements in order, which the caller turns into an array of their
     * type.
     */
    public fun <T, O> ArrayReference<T>.arrayValue(adapter: ExportAdapter<T, O>): List<O>

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    public fun <A, B, AO, BO> PairReference<A, B>.pairValue(
        first: ExportAdapter<A, AO>,
        second: ExportAdapter<B, BO>
    ): Pair<AO, BO>

    public fun <A, B, C, AO, BO, CO> TripleReference<A, B, C>.tripleValue(
        first: ExportAdapter<A, AO>,
        second: ExportAdapter<B, BO>,
        third: ExportAdapter<C, CO>
    ): Triple<AO, BO, CO>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Converts a sealed value with the adapter of its case.
     */
    public fun <M> SealedReference<M>.sealedValue(type: SealedType<M>): M

    public fun <M> SealedReference<M?>.optionalSealedValue(type: SealedType<M>): M?

    /**
     * Converts a composite: its transfer is converted, then unmapped.
     */
    public fun <T, M : Mapper<*, *>, X, P> CompositeReference<T, M>.compositeValue(
        mapper: Mapper<T, X>,
        transfer: InOutAdapter<X, P>
    ): T
}
