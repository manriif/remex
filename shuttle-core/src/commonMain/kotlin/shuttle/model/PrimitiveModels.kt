package shuttle.model

import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline

///////////////////////////////////////////////////////////////////////////
// Nullable
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableBooleanModel(public val value: Boolean?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableByteModel(public val value: Byte?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableShortModel(public val value: Short?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableIntModel(public val value: Int?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableLongModel(public val value: Long?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableFloatModel(public val value: Float?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableDoubleModel(public val value: Double?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableCharModel(public val value: Char?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
public value class NullableStringModel(public val value: String?)

@FunctionInput
@FunctionOutput
@Receiver
@JvmInline
@Suppress("ArrayInDataClass")
public value class NullableByteArrayModel(public val value: ByteArray?)