package shuttle.session

import shuttle.codec.Codec
import shuttle.transport.Reader
import shuttle.transport.Writer

// The first field of every message after the handshake.
public enum class MessageKind {

    // Client to server
    Install,
    Invoke,
    Collect,
    Cancel,
    Release,

    // Client to server, answers a server request by its id
    Reply,

    // Server to client
    Echo,
    Executed,
    Failed,
    Aborted,
    Crashed,

    // Server to client, requests the client answers with a Reply
    StreamNext,
    CollectorEmit,

    // Server to client, without answer
    StreamOpen,
    StreamClose;

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<MessageKind> {

        override fun Writer.encode(value: MessageKind): Unit =
            writeByte(value.ordinal.toByte())

        override fun Reader.decode(): MessageKind = entries[readByte().toInt()]
    }
}
