package remex.server.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Writes the leaves of a function output or of a fault, in the order of its adapter. Each kind of
 * leaf has its own function.
 */
@RemexGeneratedApi
public interface ResultWriter {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a `Boolean`.
     */
    public fun writeBoolean(value: Boolean)

    /**
     * Writes a `Byte`.
     */
    public fun writeByte(value: Byte)

    /**
     * Writes a `Short`.
     */
    public fun writeShort(value: Short)

    /**
     * Writes an `Int`.
     */
    public fun writeInt(value: Int)

    /**
     * Writes a `Long`.
     */
    public fun writeLong(value: Long)

    /**
     * Writes a `Float`.
     */
    public fun writeFloat(value: Float)

    /**
     * Writes a `Double`.
     */
    public fun writeDouble(value: Double)

    /**
     * Writes a `Char`.
     */
    public fun writeChar(value: Char)

    /**
     * Writes a `String`.
     */
    public fun writeString(value: String)

    /**
     * Writes a `ByteArray`.
     */
    public fun writeByteArray(value: ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Nullable builtin
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes a nullable `Boolean`.
     */
    public fun writeNullableBoolean(value: Boolean?)

    /**
     * Writes a nullable `Byte`.
     */
    public fun writeNullableByte(value: Byte?)

    /**
     * Writes a nullable `Short`.
     */
    public fun writeNullableShort(value: Short?)

    /**
     * Writes a nullable `Int`.
     */
    public fun writeNullableInt(value: Int?)

    /**
     * Writes a nullable `Long`.
     */
    public fun writeNullableLong(value: Long?)

    /**
     * Writes a nullable `Float`.
     */
    public fun writeNullableFloat(value: Float?)

    /**
     * Writes a nullable `Double`.
     */
    public fun writeNullableDouble(value: Double?)

    /**
     * Writes a nullable `Char`.
     */
    public fun writeNullableChar(value: Char?)

    /**
     * Writes a nullable `String`.
     */
    public fun writeNullableString(value: String?)

    /**
     * Writes a nullable `ByteArray`.
     */
    public fun writeNullableByteArray(value: ByteArray?)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Writes the position of an entry of an enum or of an object of a sealed hierarchy, given as
     * the server numbers the cases of the hierarchy of [key], as the client numbers them.
     *
     * @throws IllegalStateException if the client does not know the case
     */
    public fun writeCase(key: Long, case: Int)

    /**
     * Writes a nullable position, like [writeCase].
     */
    public fun writeNullableCase(key: Long, case: Int?)

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Which fields of the model of [key] the client knows, by the position of the server. A field
     * that it does not know is not written.
     */
    public fun knownFields(key: Long): BooleanArray
}
