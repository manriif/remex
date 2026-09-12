package shuttle.client.compiler.primitives

import shuttle.client.compiler.evaluation.BooleanEvaluation
import shuttle.client.compiler.evaluation.PrimitiveEvaluation
import shuttle.client.compiler.numbers.Float32Number
import shuttle.client.compiler.numbers.Float32NumberImpl
import shuttle.client.compiler.numbers.Float64Number
import shuttle.client.compiler.numbers.Float64NumberImpl
import shuttle.client.compiler.numbers.Int16Number
import shuttle.client.compiler.numbers.Int16NumberImpl
import shuttle.client.compiler.numbers.Int32Number
import shuttle.client.compiler.numbers.Int32NumberImpl
import shuttle.client.compiler.numbers.Int64Number
import shuttle.client.compiler.numbers.Int64NumberImpl
import shuttle.client.compiler.numbers.Int8Number
import shuttle.client.compiler.numbers.Int8NumberImpl
import shuttle.client.compiler.references.PrimitiveReference
import shuttle.client.compiler.references.ReadableVariable

public sealed class Primitive<T>(variable: ReadableVariable<T>) : PrimitiveReference<T>(variable)

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

public class BooleanPrimitive internal constructor(variable: ReadableVariable<Boolean>) :
    Primitive<Boolean>(variable),
    PrimitiveEvaluation by BooleanEvaluation(variable)

///////////////////////////////////////////////////////////////////////////
// Numbers
///////////////////////////////////////////////////////////////////////////

public class BytePrimitive internal constructor(variable: ReadableVariable<Byte>) :
    Primitive<Byte>(variable),
    Int8Number by Int8NumberImpl(variable)

public class ShortPrimitive internal constructor(variable: ReadableVariable<Short>) :
    Primitive<Short>(variable),
    Int16Number by Int16NumberImpl(variable)

public class IntPrimitive internal constructor(variable: ReadableVariable<Int>) :
    Primitive<Int>(variable),
    Int32Number by Int32NumberImpl(variable)

public class LongPrimitive internal constructor(variable: ReadableVariable<Long>) :
    Primitive<Long>(variable),
    Int64Number by Int64NumberImpl(variable)

public class FloatPrimitive internal constructor(variable: ReadableVariable<Float>) :
    Primitive<Float>(variable),
    Float32Number by Float32NumberImpl(variable)

public class DoublePrimitive internal constructor(variable: ReadableVariable<Double>) :
    Primitive<Double>(variable),
    Float64Number by Float64NumberImpl(variable)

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

