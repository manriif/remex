package shuttle.model

import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class BooleanModel(public val value: Boolean)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class ByteModel(public val value: Byte)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class ShortModel(public val value: Short)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class IntModel(public val value: Int)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class LongModel(public val value: Long)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class FloatModel(public val value: Float)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class DoubleModel(public val value: Double)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class CharModel(public val value: Char)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class StringModel(public val value: String)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
@Suppress("ArrayInDataClass")
public value class ByteArrayModel(public val value: ByteArray)

///////////////////////////////////////////////////////////////////////////
// Nullable
///////////////////////////////////////////////////////////////////////////

@FunctionOutput
@JvmInline
public value class NullableIntModel(public val value: Int?)

@FunctionOutput
@JvmInline
public value class NullableLongModel(public val value: Long?)

@FunctionOutput
@JvmInline
public value class NullableDoubleModel(public val value: Double?)

@FunctionOutput
@JvmInline
public value class NullableCharModel(public val value: Char?)
