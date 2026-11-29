package remex.transport.worker

import remex.transport.Source

private const val LOW_BITS = 0xFFFFFFFFL

/**
 * Reads the values of a received message, each checked against the type that it is read as.
 */
internal class ArraySource(private val values: JsArray<JsAny?>) : Source {

    private var index = 0

    override fun exhausted(): Boolean = index == values.length

    private fun next(type: String, matches: (JsAny?) -> Boolean): JsAny {
        check(!exhausted()) { "The message has no more values" }

        val value = values[index++]
        check(value != null && matches(value)) { "Expected a $type value" }

        return value
    }

    private fun number(): Double = numberOf(next("number", ::isNumber))

    override fun readBoolean(): Boolean = booleanOf(next("boolean", ::isBoolean))

    override fun readByte(): Byte = number().toInt().toByte()

    override fun readShort(): Short = number().toInt().toShort()

    override fun readInt(): Int = number().toInt()

    override fun readLong(): Long {
        val high = number().toInt().toLong()
        val low = number().toInt().toLong() and LOW_BITS

        return (high shl Int.SIZE_BITS) or low
    }

    override fun readFloat(): Float = number().toFloat()

    override fun readDouble(): Double = number()

    override fun readChar(): Char = number().toInt().toChar()

    override fun readString(): String = stringOf(next("string", ::isString))

    override fun readByteArray(): ByteArray = next("byte array", ::isInt8Array).toByteArray()
}
