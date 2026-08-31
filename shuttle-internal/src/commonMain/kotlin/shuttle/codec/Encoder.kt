package shuttle.codec

/**
 * Encodes a [T].
 */
public fun interface Encoder<T> {

    /**
     * Encodes the given [value].
     */
    public fun Scope.encode(value: T)

    /**
     * Scope for encoding.
     */
    public interface Scope {

        /**
         * Encodes the given [Boolean].
         */
        public fun encodeBoolean(value: Boolean)

        /**
         * Encodes the given [Byte].
         */
        public fun encodeByte(value: Byte)

        /**
         * Encodes the given [Short].
         */
        public fun encodeShort(value: Short)

        /**
         * Encodes the given [Int].
         */
        public fun encodeInt(value: Int)

        /**
         * Encodes the given [Long].
         */
        public fun encodeLong(value: Long)

        /**
         * Encodes the given [Float].
         */
        public fun encodeFloat(value: Float)

        /**
         * Encodes the given [Double].
         */
        public fun encodeDouble(value: Double)

        /**
         * Encodes the given [Char].
         */
        public fun encodeChar(value: Char)

        /**
         * Encodes the given [String].
         */
        public fun encodeString(value: String?)

        /**
         * Encodes the given [ByteArray].
         */
        public fun encodeByteArray(value: ByteArray)
    }
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

context(scope: Encoder.Scope)
public fun <T> Encoder<T>.encode(value: T): Unit = scope.encode(value)

public fun <T> Encoder<T>.encode(scope: Encoder.Scope, value: T): Unit = scope.encode(value)