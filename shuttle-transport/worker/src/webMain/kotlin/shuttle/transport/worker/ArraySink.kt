package shuttle.transport.worker

import shuttle.transport.Sink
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
