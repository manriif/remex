package remex.internal.session

import remex.internal.codec.Codec
import remex.transport.Reader
import remex.transport.Writer

// What follows the elements of a StreamElements message.
public enum class StreamStatus {

    // More elements may come
    Open,

    End,

    // Followed by the fault of the failure
    Failed;

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<StreamStatus> {

        override fun Writer.encode(value: StreamStatus): Unit =
            writeByte(value.ordinal.toByte())

        override fun Reader.decode(): StreamStatus = entries[readByte().toInt()]
    }
}
