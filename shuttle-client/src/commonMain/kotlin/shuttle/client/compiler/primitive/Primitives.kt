package shuttle.client.compiler.primitive

import shuttle.client.compiler.evaluation.RootEvaluation
import shuttle.client.compiler.evaluation.PrimitiveEvaluation
import shuttle.client.compiler.numeric.Float32Internal
import shuttle.client.compiler.numeric.Float32InternalImpl
import shuttle.client.compiler.numeric.Float64Internal
import shuttle.client.compiler.numeric.Float64InternalImpl
import shuttle.client.compiler.numeric.Int16Internal
import shuttle.client.compiler.numeric.Int16InternalImpl
import shuttle.client.compiler.numeric.Int32Internal
import shuttle.client.compiler.numeric.Int32InternalImpl
import shuttle.client.compiler.numeric.Int64Internal
import shuttle.client.compiler.numeric.Int64InternalImpl
import shuttle.client.compiler.numeric.Int8Internal
import shuttle.client.compiler.numeric.Int8InternalImpl
import shuttle.client.compiler.reference.PrimitiveInternal
import shuttle.client.compiler.reference.PrimitiveInternalImpl
import shuttle.client.compiler.reference.ReadableVariable

public sealed class Primitive<T>(internal val variable: ReadableVariable<T>) :
    PrimitiveInternal<T> by PrimitiveInternalImpl(variable)

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

public class BooleanPrimitive internal constructor(variable: ReadableVariable<Boolean>) :
    Primitive<Boolean>(variable),
    PrimitiveEvaluation by RootEvaluation(variable)

///////////////////////////////////////////////////////////////////////////
// Numbers
///////////////////////////////////////////////////////////////////////////

public class BytePrimitive internal constructor(variable: ReadableVariable<Byte>) :
    Primitive<Byte>(variable),
    Int8Internal by Int8InternalImpl(variable)

public class ShortPrimitive internal constructor(variable: ReadableVariable<Short>) :
    Primitive<Short>(variable),
    Int16Internal by Int16InternalImpl(variable)

public class IntPrimitive internal constructor(variable: ReadableVariable<Int>) :
    Primitive<Int>(variable),
    Int32Internal by Int32InternalImpl(variable)

public class LongPrimitive internal constructor(variable: ReadableVariable<Long>) :
    Primitive<Long>(variable),
    Int64Internal by Int64InternalImpl(variable)

public class FloatPrimitive internal constructor(variable: ReadableVariable<Float>) :
    Primitive<Float>(variable),
    Float32Internal by Float32InternalImpl(variable)

public class DoublePrimitive internal constructor(variable: ReadableVariable<Double>) :
    Primitive<Double>(variable),
    Float64Internal by Float64InternalImpl(variable)

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

public class CharPrimitive internal constructor(variable: ReadableVariable<Char>) :
    Primitive<Char>(variable)

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

public class StringPrimitive internal constructor(variable: ReadableVariable<String>) :
    Primitive<String>(variable)

public class NullableStringPrimitive internal constructor(variable: ReadableVariable<String?>) :
    Primitive<String?>(variable)

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

public class ByteArrayPrimitive internal constructor(variable: ReadableVariable<ByteArray>) :
    Primitive<ByteArray>(variable)

