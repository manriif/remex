/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.adapter

import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference
import remex.reference.StringReference

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanAdapter : BuiltinAdapter<Boolean, BooleanReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Boolean

    override val nullable: NullableBuiltinAdapter<Boolean, BooleanReference>
        get() = NullableBooleanAdapter

    override fun LeafReader.read(): Boolean = readBoolean()

    override fun LeafReader.readNullable(): Boolean? = readNullableBoolean()

    override fun LeafWriter.write(value: Boolean) {
        writeBoolean(value)
    }

    override fun LeafWriter.writeNullable(value: Boolean?) {
        writeNullableBoolean(value)
    }
}

internal object NullableBooleanAdapter : NullableBuiltinAdapter<Boolean, BooleanReference> {

    override val builtin: BuiltinAdapter<Boolean, BooleanReference>
        get() = BooleanAdapter

    override fun LeafReader.read(): Boolean? = readNullableBoolean()

    override fun LeafReader.readNullable(): Boolean? = readNullableBoolean()

    override fun LeafWriter.write(value: Boolean?) {
        writeNullableBoolean(value)
    }

    override fun LeafWriter.writeNullable(value: Boolean?) {
        writeNullableBoolean(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteAdapter : BuiltinAdapter<Byte, ByteReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Byte

    override val nullable: NullableBuiltinAdapter<Byte, ByteReference>
        get() = NullableByteAdapter

    override fun LeafReader.read(): Byte = readByte()

    override fun LeafReader.readNullable(): Byte? = readNullableByte()

    override fun LeafWriter.write(value: Byte) {
        writeByte(value)
    }

    override fun LeafWriter.writeNullable(value: Byte?) {
        writeNullableByte(value)
    }
}

internal object NullableByteAdapter : NullableBuiltinAdapter<Byte, ByteReference> {

    override val builtin: BuiltinAdapter<Byte, ByteReference>
        get() = ByteAdapter

    override fun LeafReader.read(): Byte? = readNullableByte()

    override fun LeafReader.readNullable(): Byte? = readNullableByte()

    override fun LeafWriter.write(value: Byte?) {
        writeNullableByte(value)
    }

    override fun LeafWriter.writeNullable(value: Byte?) {
        writeNullableByte(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortAdapter : BuiltinAdapter<Short, ShortReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Short

    override val nullable: NullableBuiltinAdapter<Short, ShortReference>
        get() = NullableShortAdapter

    override fun LeafReader.read(): Short = readShort()

    override fun LeafReader.readNullable(): Short? = readNullableShort()

    override fun LeafWriter.write(value: Short) {
        writeShort(value)
    }

    override fun LeafWriter.writeNullable(value: Short?) {
        writeNullableShort(value)
    }
}

internal object NullableShortAdapter : NullableBuiltinAdapter<Short, ShortReference> {

    override val builtin: BuiltinAdapter<Short, ShortReference>
        get() = ShortAdapter

    override fun LeafReader.read(): Short? = readNullableShort()

    override fun LeafReader.readNullable(): Short? = readNullableShort()

    override fun LeafWriter.write(value: Short?) {
        writeNullableShort(value)
    }

    override fun LeafWriter.writeNullable(value: Short?) {
        writeNullableShort(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntAdapter : BuiltinAdapter<Int, IntReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Int

    override val nullable: NullableBuiltinAdapter<Int, IntReference>
        get() = NullableIntAdapter

    override fun LeafReader.read(): Int = readInt()

    override fun LeafReader.readNullable(): Int? = readNullableInt()

    override fun LeafWriter.write(value: Int) {
        writeInt(value)
    }

    override fun LeafWriter.writeNullable(value: Int?) {
        writeNullableInt(value)
    }
}

internal object NullableIntAdapter : NullableBuiltinAdapter<Int, IntReference> {

    override val builtin: BuiltinAdapter<Int, IntReference>
        get() = IntAdapter

    override fun LeafReader.read(): Int? = readNullableInt()

    override fun LeafReader.readNullable(): Int? = readNullableInt()

    override fun LeafWriter.write(value: Int?) {
        writeNullableInt(value)
    }

    override fun LeafWriter.writeNullable(value: Int?) {
        writeNullableInt(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongAdapter : BuiltinAdapter<Long, LongReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Long

    override val nullable: NullableBuiltinAdapter<Long, LongReference>
        get() = NullableLongAdapter

    override fun LeafReader.read(): Long = readLong()

    override fun LeafReader.readNullable(): Long? = readNullableLong()

    override fun LeafWriter.write(value: Long) {
        writeLong(value)
    }

    override fun LeafWriter.writeNullable(value: Long?) {
        writeNullableLong(value)
    }
}

internal object NullableLongAdapter : NullableBuiltinAdapter<Long, LongReference> {

    override val builtin: BuiltinAdapter<Long, LongReference>
        get() = LongAdapter

    override fun LeafReader.read(): Long? = readNullableLong()

    override fun LeafReader.readNullable(): Long? = readNullableLong()

    override fun LeafWriter.write(value: Long?) {
        writeNullableLong(value)
    }

    override fun LeafWriter.writeNullable(value: Long?) {
        writeNullableLong(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatAdapter : BuiltinAdapter<Float, FloatReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Float

    override val nullable: NullableBuiltinAdapter<Float, FloatReference>
        get() = NullableFloatAdapter

    override fun LeafReader.read(): Float = readFloat()

    override fun LeafReader.readNullable(): Float? = readNullableFloat()

    override fun LeafWriter.write(value: Float) {
        writeFloat(value)
    }

    override fun LeafWriter.writeNullable(value: Float?) {
        writeNullableFloat(value)
    }
}

internal object NullableFloatAdapter : NullableBuiltinAdapter<Float, FloatReference> {

    override val builtin: BuiltinAdapter<Float, FloatReference>
        get() = FloatAdapter

    override fun LeafReader.read(): Float? = readNullableFloat()

    override fun LeafReader.readNullable(): Float? = readNullableFloat()

    override fun LeafWriter.write(value: Float?) {
        writeNullableFloat(value)
    }

    override fun LeafWriter.writeNullable(value: Float?) {
        writeNullableFloat(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleAdapter : BuiltinAdapter<Double, DoubleReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Double

    override val nullable: NullableBuiltinAdapter<Double, DoubleReference>
        get() = NullableDoubleAdapter

    override fun LeafReader.read(): Double = readDouble()

    override fun LeafReader.readNullable(): Double? = readNullableDouble()

    override fun LeafWriter.write(value: Double) {
        writeDouble(value)
    }

    override fun LeafWriter.writeNullable(value: Double?) {
        writeNullableDouble(value)
    }
}

internal object NullableDoubleAdapter : NullableBuiltinAdapter<Double, DoubleReference> {

    override val builtin: BuiltinAdapter<Double, DoubleReference>
        get() = DoubleAdapter

    override fun LeafReader.read(): Double? = readNullableDouble()

    override fun LeafReader.readNullable(): Double? = readNullableDouble()

    override fun LeafWriter.write(value: Double?) {
        writeNullableDouble(value)
    }

    override fun LeafWriter.writeNullable(value: Double?) {
        writeNullableDouble(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharAdapter : BuiltinAdapter<Char, CharReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.Char

    override val nullable: NullableBuiltinAdapter<Char, CharReference>
        get() = NullableCharAdapter

    override fun LeafReader.read(): Char = readChar()

    override fun LeafReader.readNullable(): Char? = readNullableChar()

    override fun LeafWriter.write(value: Char) {
        writeChar(value)
    }

    override fun LeafWriter.writeNullable(value: Char?) {
        writeNullableChar(value)
    }
}

internal object NullableCharAdapter : NullableBuiltinAdapter<Char, CharReference> {

    override val builtin: BuiltinAdapter<Char, CharReference>
        get() = CharAdapter

    override fun LeafReader.read(): Char? = readNullableChar()

    override fun LeafReader.readNullable(): Char? = readNullableChar()

    override fun LeafWriter.write(value: Char?) {
        writeNullableChar(value)
    }

    override fun LeafWriter.writeNullable(value: Char?) {
        writeNullableChar(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringAdapter : BuiltinAdapter<String, StringReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.String

    override val nullable: NullableBuiltinAdapter<String, StringReference>
        get() = NullableStringAdapter

    override fun LeafReader.read(): String = readString()

    override fun LeafReader.readNullable(): String? = readNullableString()

    override fun LeafWriter.write(value: String) {
        writeString(value)
    }

    override fun LeafWriter.writeNullable(value: String?) {
        writeNullableString(value)
    }
}

internal object NullableStringAdapter : NullableBuiltinAdapter<String, StringReference> {

    override val builtin: BuiltinAdapter<String, StringReference>
        get() = StringAdapter

    override fun LeafReader.read(): String? = readNullableString()

    override fun LeafReader.readNullable(): String? = readNullableString()

    override fun LeafWriter.write(value: String?) {
        writeNullableString(value)
    }

    override fun LeafWriter.writeNullable(value: String?) {
        writeNullableString(value)
    }
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayAdapter : BuiltinAdapter<ByteArray, ByteArrayReference> {

    override val kind: BuiltinKind
        get() = BuiltinKind.ByteArray

    override val nullable: NullableBuiltinAdapter<ByteArray, ByteArrayReference>
        get() = NullableByteArrayAdapter

    override fun LeafReader.read(): ByteArray = readByteArray()

    override fun LeafReader.readNullable(): ByteArray? = readNullableByteArray()

    override fun LeafWriter.write(value: ByteArray) {
        writeByteArray(value)
    }

    override fun LeafWriter.writeNullable(value: ByteArray?) {
        writeNullableByteArray(value)
    }
}

internal object NullableByteArrayAdapter : NullableBuiltinAdapter<ByteArray, ByteArrayReference> {

    override val builtin: BuiltinAdapter<ByteArray, ByteArrayReference>
        get() = ByteArrayAdapter

    override fun LeafReader.read(): ByteArray? = readNullableByteArray()

    override fun LeafReader.readNullable(): ByteArray? = readNullableByteArray()

    override fun LeafWriter.write(value: ByteArray?) {
        writeNullableByteArray(value)
    }

    override fun LeafWriter.writeNullable(value: ByteArray?) {
        writeNullableByteArray(value)
    }
}
