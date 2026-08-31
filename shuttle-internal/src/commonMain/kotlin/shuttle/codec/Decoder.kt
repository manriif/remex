package shuttle.codec

/**
 * Decodes a [T].
 */
public fun interface Decoder<T> {

    /**
     * Constructs and returns a new [T].
     */
    public fun Scope.decode(): T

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
         * Reads a [Char] from the remote.
         */
        public fun decodeChar(): Char

        /**
         * Reads a [String] from the remote.
         */
        public fun decodeString(): String?

        /**
         * Reads a [ByteArray] from the remote.
         */
        public fun decodeByteArray(): ByteArray
    }
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

context(scope: Decoder.Scope)
public fun <T> Decoder<T>.decode(): T = scope.decode()

public fun <T> Decoder<T>.decode(scope: Decoder.Scope): T = scope.decode()