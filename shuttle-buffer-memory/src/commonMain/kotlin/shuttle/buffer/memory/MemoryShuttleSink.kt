package shuttle.buffer.memory

import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleWriter

/**
 * Implementation of [ShuttleWriter], writing to [buffer].
 */
internal class MemoryShuttleSink(private val buffer: MemoryShuttleBuffer) :
    ShuttleSink {

    override suspend fun write(value: Boolean) = buffer.write(MemoryElement.OfBoolean(value))

    override suspend fun write(value: Byte) = buffer.write(MemoryElement.OfByte(value))

    override suspend fun write(value: Short) = buffer.write(MemoryElement.OfShort(value))

    override suspend fun write(value: Int) = buffer.write(MemoryElement.OfInt(value))

    override suspend fun write(value: Long) = buffer.write(MemoryElement.OfLong(value))

    override suspend fun write(value: Float) = buffer.write(MemoryElement.OfFloat(value))

    override suspend fun write(value: Double) = buffer.write(MemoryElement.OfDouble(value))

    override suspend fun write(value: ByteArray) = buffer.write(MemoryElement.OfBytes(value))

    override suspend fun write(value: String) = buffer.write(MemoryElement.OfString(value))

    override suspend fun flush() = Unit
}