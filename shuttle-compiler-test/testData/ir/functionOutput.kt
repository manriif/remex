package test

import shuttle.annotation.FunctionOutput

@FunctionOutput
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
)

@FunctionOutput
class Nested(val value: Int)
