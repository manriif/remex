@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.buffer.memory

import shuttle.buffer.ShuttleSource
import shuttle.buffer.ShuttleReader
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import shuttle.buffer.memory.MemoryElement as Element

/**
 * Implementation of [ShuttleReader], reading from [buffer].
 */
internal class MemoryShuttleSource(private val buffer: MemoryShuttleBuffer) :
    ShuttleSource {

    override suspend fun readBoolean(): Boolean = buffer.read<Boolean, Element.OfBoolean>()

    override suspend fun readByte(): Byte = buffer.read<Byte, Element.OfByte>()

    override suspend fun readShort(): Short = buffer.read<Short, Element.OfShort>()

    override suspend fun readInt(): Int = buffer.read<Int, Element.OfInt>()

    override suspend fun readLong(): Long = buffer.read<Long, Element.OfLong>()

    override suspend fun readFloat(): Float = buffer.read<Float, Element.OfFloat>()

    override suspend fun readDouble(): Double = buffer.read<Double, Element.OfDouble>()

    override suspend fun readByteArray(): ByteArray = buffer.read<ByteArray, Element.OfBytes>()

    override suspend fun readString(): String = buffer.read<String, Element.OfString>()
}