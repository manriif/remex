package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Writes the leaves of a function output or of a fault, in the adapter order.
@ShuttleGeneratedApi
public interface ResultWriter {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun writeBoolean(value: Boolean)

    public fun writeByte(value: Byte)

    public fun writeShort(value: Short)

    public fun writeInt(value: Int)

    public fun writeLong(value: Long)

    public fun writeFloat(value: Float)

    public fun writeDouble(value: Double)

    public fun writeChar(value: Char)

    public fun writeString(value: String)

    public fun writeByteArray(value: ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Nullable
    ///////////////////////////////////////////////////////////////////////////

    public fun writeNullableBoolean(value: Boolean?)

    public fun writeNullableByte(value: Byte?)

    public fun writeNullableShort(value: Short?)

    public fun writeNullableInt(value: Int?)

    public fun writeNullableLong(value: Long?)

    public fun writeNullableFloat(value: Float?)

    public fun writeNullableDouble(value: Double?)

    public fun writeNullableChar(value: Char?)

    public fun writeNullableString(value: String?)

    public fun writeNullableByteArray(value: ByteArray?)
}
