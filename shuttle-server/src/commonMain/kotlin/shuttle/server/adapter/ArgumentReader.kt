package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Reads the leaves of a function input, in the adapter order.
@ShuttleGeneratedApi
public interface ArgumentReader {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun readBoolean(): Boolean

    public fun readByte(): Byte

    public fun readShort(): Short

    public fun readInt(): Int

    public fun readLong(): Long

    public fun readFloat(): Float

    public fun readDouble(): Double

    public fun readChar(): Char

    public fun readString(): String

    public fun readByteArray(): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Nullable
    ///////////////////////////////////////////////////////////////////////////

    public fun readNullableBoolean(): Boolean?

    public fun readNullableByte(): Byte?

    public fun readNullableShort(): Short?

    public fun readNullableInt(): Int?

    public fun readNullableLong(): Long?

    public fun readNullableFloat(): Float?

    public fun readNullableDouble(): Double?

    public fun readNullableChar(): Char?

    public fun readNullableString(): String?

    public fun readNullableByteArray(): ByteArray?
}
