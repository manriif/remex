package shuttle.primitive

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter

// Adapts a builtin value to function inputs and outputs, on both the client and the server.
public interface BuiltinAdapter<Value : Any, Primitive : BuiltinPrimitive> :
    ImportAdapter<Value, Primitive>,
    Descriptor<Primitive>,
    ExportAdapter<Primitive, Value>

public object BuiltinAdapters {

    public val Boolean: BuiltinAdapter<Boolean, BooleanPrimitive>
        get() = BooleanAdapter

    public val Byte: BuiltinAdapter<Byte, BytePrimitive>
        get() = ByteAdapter

    public val Short: BuiltinAdapter<Short, ShortPrimitive>
        get() = ShortAdapter

    public val Int: BuiltinAdapter<Int, IntPrimitive>
        get() = IntAdapter

    public val Long: BuiltinAdapter<Long, LongPrimitive>
        get() = LongAdapter

    public val Float: BuiltinAdapter<Float, FloatPrimitive>
        get() = FloatAdapter

    public val Double: BuiltinAdapter<Double, DoublePrimitive>
        get() = DoubleAdapter

    public val Char: BuiltinAdapter<Char, CharPrimitive>
        get() = CharAdapter

    public val String: BuiltinAdapter<String, StringPrimitive>
        get() = StringAdapter

    public val ByteArray: BuiltinAdapter<ByteArray, ByteArrayPrimitive>
        get() = ByteArrayAdapter
}