package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput

@FunctionInput
class Model(
    val boolean: Boolean,
    val byte: Byte,
    val short: Short,
    val int: Int,
    val long: Long,
    val float: Float,
    val double: Double,
    val char: Char,
    val string: String,
    val byteArray: ByteArray,
    val nullableBoolean: Boolean?,
    val nullableByte: Byte?,
    val nullableShort: Short?,
    val nullableInt: Int?,
    val nullableLong: Long?,
    val nullableFloat: Float?,
    val nullableDouble: Double?,
    val nullableChar: Char?,
    val nullableString: String?,
    val nullableByteArray: ByteArray?,
    val nested: Nested,
    val flow: Flow<Boolean>,
    val nullableFlow: Flow<Boolean?>,
    val nestedFlow: Flow<Nested>,
    val flowCollector: FlowCollector<Boolean>,
    val nullableFlowCollector: FlowCollector<Boolean?>,
    val nestedFlowCollector: FlowCollector<Collected>,
)

@FunctionInput
class Nested(val value: Int)

@FunctionOutput
class Collected(val value: Int)
