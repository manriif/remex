package shuttle.model

import shuttle.annotation.FunctionTransfer
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline

///////////////////////////////////////////////////////////////////////////
// Nullable
///////////////////////////////////////////////////////////////////////////

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableBooleanModel(public val value: Boolean?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableByteModel(public val value: Byte?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableShortModel(public val value: Short?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableIntModel(public val value: Int?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableLongModel(public val value: Long?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableFloatModel(public val value: Float?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableDoubleModel(public val value: Double?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableCharModel(public val value: Char?)

@FunctionTransfer
@Receiver
@JvmInline
public value class NullableStringModel(public val value: String?)

@FunctionTransfer
@Receiver
@JvmInline
@Suppress("ArrayInDataClass")
public value class NullableByteArrayModel(public val value: ByteArray?)