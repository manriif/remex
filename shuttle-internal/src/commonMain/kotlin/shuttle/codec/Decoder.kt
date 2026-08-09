package shuttle.codec

/**
 * Decodes a [Decodable].
 */
public fun interface Decoder<Decodable> {

    /**
     * Constructs and returns a new [Decodable].
     */
    public fun Scope.decode(): Decodable

    /**
     * Scope for decoding.
     */
    public interface Scope {

        /**
         * Reads a [Boolean] from the remote.
         */
        public fun decodeBoolean(): Boolean

        /**
         * Reads a [Byte] from the remote.
         */
        public fun decodeByte(): Byte

        /**
         * Reads a [Short] from the remote.
         */
        public fun decodeShort(): Short

        /**
         * Reads an [Int] from the remote.
         */
        public fun decodeInt(): Int

        /**
         * Reads a [Long] from the remote.
         */
        public fun decodeLong(): Long

        /**
         * Reads a [Float] from the remote.
         */
        public fun decodeFloat(): Float

        /**
         * Reads a [Double] from the remote.
         */
        public fun decodeDouble(): Double

        /**
         * Reads a [ByteArray] from the remote.
         */
        public fun decodeByteArray(): ByteArray

        /**
         * Reads a [String] from the remote.
         */
        public fun decodeString(): String?
    }
}