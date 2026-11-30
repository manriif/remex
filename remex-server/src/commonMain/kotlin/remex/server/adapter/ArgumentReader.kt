package remex.server.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Reads the leaves of a function input, in the order of its adapter. Each kind of leaf has its
 * own function.
 */
@RemexGeneratedApi
public interface ArgumentReader {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a `Boolean`.
     */
    public fun readBoolean(): Boolean

    /**
     * Reads a `Byte`.
     */
    public fun readByte(): Byte

    /**
     * Reads a `Short`.
     */
    public fun readShort(): Short

    /**
     * Reads an `Int`.
     */
    public fun readInt(): Int

    /**
     * Reads a `Long`.
     */
    public fun readLong(): Long

    /**
     * Reads a `Float`.
     */
    public fun readFloat(): Float

    /**
     * Reads a `Double`.
     */
    public fun readDouble(): Double

    /**
     * Reads a `Char`.
     */
    public fun readChar(): Char

    /**
     * Reads a `String`.
     */
    public fun readString(): String

    /**
     * Reads a `ByteArray`.
     */
    public fun readByteArray(): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Nullable builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads a nullable `Boolean`.
     */
    public fun readNullableBoolean(): Boolean?

    /**
     * Reads a nullable `Byte`.
     */
    public fun readNullableByte(): Byte?

    /**
     * Reads a nullable `Short`.
     */
    public fun readNullableShort(): Short?

    /**
     * Reads a nullable `Int`.
     */
    public fun readNullableInt(): Int?

    /**
     * Reads a nullable `Long`.
     */
    public fun readNullableLong(): Long?

    /**
     * Reads a nullable `Float`.
     */
    public fun readNullableFloat(): Float?

    /**
     * Reads a nullable `Double`.
     */
    public fun readNullableDouble(): Double?

    /**
     * Reads a nullable `Char`.
     */
    public fun readNullableChar(): Char?

    /**
     * Reads a nullable `String`.
     */
    public fun readNullableString(): String?

    /**
     * Reads a nullable `ByteArray`.
     */
    public fun readNullableByteArray(): ByteArray?

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Reads the position of an entry of an enum or of an object of a sealed hierarchy, as the
     * server numbers the cases of the hierarchy of [key].
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    public fun readCase(key: Long): Int

    /**
     * Reads a nullable position, like [readCase].
     */
    public fun readNullableCase(key: Long): Int?

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Which fields of the model of [key] the client knows, by the position of the server. A field
     * that it does not know has no leaves.
     */
    public fun knownFields(key: Long): BooleanArray

    /**
     * Fails the read of the field at [position] of the model of [key], which the client does not
     * know and which has no default.
     *
     * @throws IllegalArgumentException always
     */
    public fun missingField(key: Long, position: Int): Nothing

    /**
     * The reader of a field that the client does not know, whose leaves never came: every nullable
     * read gives `null`.
     */
    public fun absent(): ArgumentReader
}
