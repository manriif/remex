package shuttle.transport.memory

import shuttle.transport.Source
import kotlin.reflect.typeOf

internal class MemorySource(private val values: List<Any>) : Source {

    private var index = 0

    override fun exhausted(): Boolean = index == values.size

    private inline fun <reified T> read(): T {
        check(!exhausted()) { "The message has no more values" }

        val value = values[index++]

        check(value is T) {
            "Expected a ${typeOf<T>()} but read ${value::class.simpleName}"
        }

        return value
    }

    override fun readBoolean(): Boolean = read()

    override fun readByte(): Byte = read()

    override fun readShort(): Short = read()

    override fun readInt(): Int = read()

    override fun readLong(): Long = read()

    override fun readFloat(): Float = read()

    override fun readDouble(): Double = read()

    override fun readChar(): Char = read()

    override fun readString(): String = read()

    override fun readByteArray(): ByteArray = read()
}