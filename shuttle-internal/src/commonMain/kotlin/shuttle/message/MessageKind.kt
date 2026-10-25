package shuttle.message

import shuttle.codec.Codec
import shuttle.codec.Decoder
import shuttle.codec.Encoder

// The first field of every message after the handshake.
// Entries are only appended, so the ids stay stable.
public enum class MessageKind {

    // Client to server
    Install,
    Invoke,
    Cancel,

    // Server to client
    Echo,
    Executed,
    Failed,
    Aborted,
    Crashed;

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<MessageKind> {

        override fun Encoder.Scope.encode(value: MessageKind): Unit =
            encodeByte(value.ordinal.toByte())

        override fun Decoder.Scope.decode(): MessageKind = entries[decodeByte().toInt()]
    }
}
