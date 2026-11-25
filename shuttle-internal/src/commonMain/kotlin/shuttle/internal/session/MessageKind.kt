package shuttle.internal.session

import shuttle.internal.codec.Codec
import shuttle.transport.Reader
import shuttle.transport.Writer

// The first field of every message after the handshake.
public enum class MessageKind {

    // Client to server, a program by its hash, then its binary if the server misses it
    Install,
    Binary,
    Invoke,
    Collect,
    Cancel,
    Release,

    // Client to server, elements of a flow the server opened, then whether it ended
    StreamElements,

    // Client to server, elements a collector took, then whether the last one failed
    CollectorAck,

    // Client to server, the result of a call of a callback, or the fault it failed with
    CallbackReply,

    // Server to client
    Echo,
    Executed,
    Failed,
    Aborted,
    Crashed,

    // Server to client, the name of the limit of the session the invocation went over
    Limited,

    // Server to client, a program whose hash the server misses, so the client sends its binary.
    // Its id is the identifier of the program, not of an invocation.
    ProgramMissing,

    // Server to client, about the flows and collectors of the client
    StreamOpen,
    StreamRequest,
    StreamClose,
    CollectorEmit,

    // Server to client, a call of a callback of the client, with its values
    CallbackCall;

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<MessageKind> {

        override fun Writer.encode(value: MessageKind): Unit =
            writeByte(value.ordinal.toByte())

        override fun Reader.decode(): MessageKind = entries[readByte().toInt()]
    }
}
