package shuttle.transport.worker

import shuttle.transport.Sink
import shuttle.transport.Source
import shuttle.utils.closeable.UnsafeCloseableScope

// The values of a message as a JS array, each a value a message carries as it is: a number, a
// string, a boolean or a byte array. A long is two numbers, its high half then its low one, a char
// its code. Closed once the message is sent.
internal class ArraySink :
    Sink,
    UnsafeCloseableScope() {

    val values: JsArray<JsAny?> = JsArray()
    private var size = 0

    private fun write(value: JsAny) {
        ensureNotClosed { "The message was already sent" }
        values[size++] = value
    }

    override fun writeBoolean(value: Boolean) = write(value.toJsBoolean())

    override fun writeByte(value: Byte) = write(value.toInt().toJsNumber())

    override fun writeShort(value: Short) = write(value.toInt().toJsNumber())

    override fun writeInt(value: Int) = write(value.toJsNumber())

    override fun writeLong(value: Long) {
        write((value ushr Int.SIZE_BITS).toInt().toJsNumber())
        write(value.toInt().toJsNumber())
    }

    override fun writeFloat(value: Float) = write(value.toDouble().toJsNumber())

    override fun writeDouble(value: Double) = write(value.toJsNumber())

    override fun writeChar(value: Char) = write(value.code.toJsNumber())

    override fun writeString(value: String) = write(value.toJsString())

    override fun writeByteArray(value: ByteArray) = write(value.toInt8Array())
}

// The values of a received message, each checked against the type it is read as.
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

private const val LOW_BITS = 0xFFFFFFFFL

// A copy of the bytes as a JS Int8Array, which the message clones.
internal expect fun ByteArray.toInt8Array(): JsAny

// A copy of the bytes of a received Int8Array.
internal expect fun JsAny.toByteArray(): ByteArray
