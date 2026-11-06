package shuttle.model

import shuttle.annotation.FunctionTransfer
import kotlin.jvm.JvmInline

///////////////////////////////////////////////////////////////////////////
// Nullable
///////////////////////////////////////////////////////////////////////////

@FunctionTransfer
@JvmInline
public value class NullableBooleanModel(public val value: Boolean?)

@FunctionTransfer
@JvmInline
public value class NullableByteModel(public val value: Byte?)

@FunctionTransfer
@JvmInline
public value class NullableShortModel(public val value: Short?)

@FunctionTransfer
@JvmInline
public value class NullableIntModel(public val value: Int?)

@FunctionTransfer
@JvmInline
public value class NullableLongModel(public val value: Long?)

@FunctionTransfer
@JvmInline
public value class NullableFloatModel(public val value: Float?)

@FunctionTransfer
@JvmInline
public value class NullableDoubleModel(public val value: Double?)

@FunctionTransfer
@JvmInline
public value class NullableCharModel(public val value: Char?)

@FunctionTransfer
@JvmInline
public value class NullableStringModel(public val value: String?)

@FunctionTransfer
@JvmInline
@Suppress("ArrayInDataClass")
public value class NullableByteArrayModel(public val value: ByteArray?)