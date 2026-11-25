package shuttle.adapter

import shuttle.reference.HandleReference
import shuttle.handle.ServerHandle
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.reference.BooleanReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.CompositeReference
import shuttle.reference.DoubleReference
import kotlinx.coroutines.flow.Flow
import shuttle.reference.FloatReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.ArrayReference
import shuttle.reference.SetReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.PairReference
import shuttle.reference.TripleReference
import shuttle.reference.ResourceReference
import shuttle.reference.SealedReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.resource.ResourceHandle

@ShuttleGeneratedApi
public interface Converter {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O

    // The value of a type parameter, converted by the adapter of its type argument.
    public fun <T, O> T.genericValue(adapter: ExportAdapter<T, O>): O

    public fun <T, O> OptionalReference<T>.optionalModelValue(adapter: ExportAdapter<T, O>): O?

    public fun <T, O> ListReference<T>.listValue(adapter: ExportAdapter<T, O>): List<O>

    public fun <T, O> SetReference<T>.setValue(adapter: ExportAdapter<T, O>): Set<O>

    public fun <K, V, KO, VO> MapReference<K, V>.mapValue(
        key: ExportAdapter<K, KO>,
        value: ExportAdapter<V, VO>
    ): Map<KO, VO>

    // The elements in order, which the caller turns into an array of their type.
    public fun <T, O> ArrayReference<T>.arrayValue(adapter: ExportAdapter<T, O>): List<O>

    public fun <A, B, AO, BO> PairReference<A, B>.pairValue(
        first: ExportAdapter<A, AO>,
        second: ExportAdapter<B, BO>
    ): Pair<AO, BO>

    // A cold flow. Each collection runs it again on the server.
    public fun <T, O> FlowReference<T>.flowValue(adapter: ExportAdapter<T, O>): Flow<O>

    public fun <A, B, C, AO, BO, CO> TripleReference<A, B, C>.tripleValue(
        first: ExportAdapter<A, AO>,
        second: ExportAdapter<B, BO>,
        third: ExportAdapter<C, CO>
    ): Triple<AO, BO, CO>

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
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    public val <T> ResourceReference<T>.resourceValue: ResourceHandle<T>

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    // Only the server converts a handle, the client never receives one.
    public val <T> HandleReference<T>.handleValue: ServerHandle<T>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The case of the value, converted by its adapter.
    public fun <M> SealedReference<M>.sealedValue(type: SealedType<M>): M

    public fun <M> SealedReference<M?>.optionalSealedValue(type: SealedType<M>): M?

    // The transfer is converted, then unmapped.
    public fun <T, M : Mapper<*, *>, X, P> CompositeReference<T, M>.compositeValue(
        mapper: Mapper<T, X>,
        transfer: TransferAdapter<X, P>
    ): T
}
