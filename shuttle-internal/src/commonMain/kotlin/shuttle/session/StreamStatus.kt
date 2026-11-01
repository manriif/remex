package shuttle.session

import shuttle.codec.Codec
import shuttle.transport.Reader
import shuttle.transport.Writer

// The first field of the reply to a StreamNext request.
public enum class StreamStatus {

    // Followed by the leaves of the element, with their types
    Element,

    End,

    // Followed by the failure message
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
