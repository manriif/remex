package shuttle.buffer

/**
 * Carries the data transmitted between a proxy client and a proxy server in either direction.
 *
 * The implementation must:
 *
 * - Be thread safe.
 * - Track the kind of input passed to [ShuttleWriter.write] so that it can throw when the wrong
 * data type is requested from [ShuttleReader]
 * - Track the size of the [ByteArray] passed to [ShuttleWriter.write] so that
 * [ShuttleReader.readByteArray] returns the original [ByteArray] content
 * - Track the size of the [String] passed to [ShuttleWriter.write] so that
 * [ShuttleReader.readString] returns the original [String] content
 */
public interface ShuttleBuffer : AutoCloseable {

    /**
     * Reader for reading this buffer data.
     */
    public val source: ShuttleSource

    /**
     * Writer for writing data to this buffer.
     */
    public val sink: ShuttleSink

    /**
     * Convenience for implementors.
     */
    public companion object
}