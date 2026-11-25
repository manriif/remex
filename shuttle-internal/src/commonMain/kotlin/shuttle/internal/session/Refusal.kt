package shuttle.internal.session

import shuttle.internal.codec.Decoder
import shuttle.internal.codec.Encoder
import shuttle.transport.Reader
import shuttle.transport.Writer

// Why a server refused a client at the handshake. The client sends no names, so an entry of the
// client is told by its place in the lists it sent, and the client names it.
public sealed class Refusal {

    // A reason the server words itself, about what it knows: the protocol or the services.
    public class Reason(public val text: String) : Refusal()

    // A function the server offers with no such receiver, name and wire types.
    public class Function(public val service: Short, public val function: Int) : Refusal()

    // A fault the server lacks at its place, or offers with another name or other fields.
    public class Fault(
        public val service: Short,
        public val fault: Int,
        public val offered: Boolean
    ) : Refusal()

    // A known ancestor of a fault, which the server lacks or moved after another one.
    public class Ancestor(
        public val service: Short,
        public val fault: Int,
        public val ancestorService: Short,
        public val ancestor: Short
    ) : Refusal()

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object Codec : Encoder<Refusal>, Decoder<Refusal> {

        private const val REASON: Byte = 0
        private const val FUNCTION: Byte = 1
        private const val FAULT: Byte = 2
        private const val ANCESTOR: Byte = 3

        override fun Writer.encode(value: Refusal) {
            when (value) {
                is Reason -> {
                    writeByte(REASON)
                    writeString(value.text)
                }

                is Function -> {
                    writeByte(FUNCTION)
                    writeShort(value.service)
                    writeInt(value.function)
                }

                is Fault -> {
                    writeByte(FAULT)
                    writeShort(value.service)
                    writeInt(value.fault)
                    writeBoolean(value.offered)
                }

                is Ancestor -> {
                    writeByte(ANCESTOR)
                    writeShort(value.service)
                    writeInt(value.fault)
                    writeShort(value.ancestorService)
                    writeShort(value.ancestor)
                }
            }
        }

        override fun Reader.decode(): Refusal = when (val kind = readByte()) {
            REASON -> Reason(readString())
            FUNCTION -> Function(readShort(), readInt())
            FAULT -> Fault(readShort(), readInt(), readBoolean())
            ANCESTOR -> Ancestor(readShort(), readInt(), readShort(), readShort())
            else -> error("Unknown refusal $kind")
        }
    }
}
