package shuttle.message

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.transport.Sink
import shuttle.transport.Source

///////////////////////////////////////////////////////////////////////////
// Sink
///////////////////////////////////////////////////////////////////////////

// The codecs write and read through the transport primitives.
public fun Sink.asEncoderScope(): Encoder.Scope = SinkEncoderScope(this)

private class SinkEncoderScope(private val sink: Sink) : Encoder.Scope {

    override fun encodeBoolean(value: Boolean) = sink.writeBoolean(value)

    override fun encodeByte(value: Byte) = sink.writeByte(value)

    override fun encodeShort(value: Short) = sink.writeShort(value)

    override fun encodeInt(value: Int) = sink.writeInt(value)

    override fun encodeLong(value: Long) = sink.writeLong(value)

    override fun encodeFloat(value: Float) = sink.writeFloat(value)

    override fun encodeDouble(value: Double) = sink.writeDouble(value)

    override fun encodeChar(value: Char) = sink.writeChar(value)

    override fun encodeString(value: String) = sink.writeString(value)

    override fun encodeByteArray(value: ByteArray) = sink.writeByteArray(value)
}

///////////////////////////////////////////////////////////////////////////
// Source
///////////////////////////////////////////////////////////////////////////

public fun Source.asDecoderScope(): Decoder.Scope = SourceDecoderScope(this)

private class SourceDecoderScope(private val source: Source) : Decoder.Scope {

    override fun decodeBoolean(): Boolean = source.readBoolean()

    override fun decodeByte(): Byte = source.readByte()

    override fun decodeShort(): Short = source.readShort()

    override fun decodeInt(): Int = source.readInt()

    override fun decodeLong(): Long = source.readLong()

    override fun decodeFloat(): Float = source.readFloat()

    override fun decodeDouble(): Double = source.readDouble()

    override fun decodeChar(): Char = source.readChar()

    override fun decodeString(): String = source.readString()

    override fun decodeByteArray(): ByteArray = source.readByteArray()
}