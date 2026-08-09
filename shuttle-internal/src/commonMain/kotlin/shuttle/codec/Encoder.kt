package shuttle.codec

/**
 * Encodes a [Encodable].
 */
public fun interface Encoder<Encodable> {

    /**
     * Encodes the given [value].
     */
    public fun Scope.encode(value: Encodable)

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
         * Encodes the given [ByteArray].
         */
        public fun encodeByteArray(value: ByteArray)

        /**
         * Encodes the given [String].
         */
        public fun encodeString(value: String?)
    }
}