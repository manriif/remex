package shuttle.client.adapter

import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.codec.Decoder
import shuttle.value.Value

internal class ExportDecoder<T>(val reference: PrimitiveReferenceInternal<T, *>) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = reference.type.valueType.decodeValue(this)
}