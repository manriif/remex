package shuttle.buffer.memory

import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleWriter

/**
 * Implementation of [ShuttleWriter], writing to [buffer].
 */
internal class MemoryShuttleSink(private val buffer: MemoryShuttleBuffer) :
    ShuttleSink {

    override suspend fun writeBoolean(value: Boolean) = buffer.write(MemoryElement.OfBoolean(value))

    override suspend fun writeByte(value: Byte) = buffer.write(MemoryElement.OfByte(value))

    override suspend fun writeShort(value: Short) = buffer.write(MemoryElement.OfShort(value))

    override suspend fun writeInt(value: Int) = buffer.write(MemoryElement.OfInt(value))

    override suspend fun writeLong(value: Long) = buffer.write(MemoryElement.OfLong(value))

    override suspend fun writeFloat(value: Float) = buffer.write(MemoryElement.OfFloat(value))

    override suspend fun writeDouble(value: Double) = buffer.write(MemoryElement.OfDouble(value))

    override suspend fun writeChar(value: Char) = buffer.write(MemoryElement.OfChar(value))

    override suspend fun writeString(value: String) = buffer.write(MemoryElement.OfString(value))

    override suspend fun writeByteArray(value: ByteArray) =
        buffer.write(MemoryElement.OfByteArray(value))

    override suspend fun flush() = Unit
}