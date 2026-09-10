package shuttle.client.primitives

import shuttle.client.compiler.evaluation.BooleanEvaluation
import shuttle.client.compiler.evaluation.Evaluatable
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.references.PrimitiveArgument
import shuttle.client.compiler.references.ReadableVariable

public sealed class Primitive<T>(internal val variable: ReadableVariable<T>): PrimitiveArgument<T>()

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

public class BooleanPrimitive internal constructor(variable: ReadableVariable<Boolean>) :
    Primitive<Boolean>(variable),
    Evaluatable {

    override fun evaluate(): Evaluation = BooleanEvaluation(variable, false)
}

///////////////////////////////////////////////////////////////////////////
// Numbers
///////////////////////////////////////////////////////////////////////////

public sealed class NumberPrimitive<T : Number>(variable: ReadableVariable<T>) :
    Primitive<T>(variable)

///////////////////////////////////////////////////////////////////////////
// Integers
///////////////////////////////////////////////////////////////////////////

public sealed class IntegerPrimitive<T : Number>(variable: ReadableVariable<T>) :
    NumberPrimitive<T>(variable)

public class BytePrimitive internal constructor(variable: ReadableVariable<Byte>) :
    IntegerPrimitive<Byte>(variable)

public class ShortPrimitive internal constructor(variable: ReadableVariable<Short>) :
    IntegerPrimitive<Short>(variable)

public class IntPrimitive internal constructor(variable: ReadableVariable<Int>) :
    IntegerPrimitive<Int>(variable)

public class LongPrimitive internal constructor(variable: ReadableVariable<Long>) :
    IntegerPrimitive<Long>(variable)

///////////////////////////////////////////////////////////////////////////
// Floating
///////////////////////////////////////////////////////////////////////////

public sealed class FloatingPrimitive<T : Number>(variable: ReadableVariable<T>) :
    NumberPrimitive<T>(variable)

public class DoublePrimitive internal constructor(variable: ReadableVariable<Double>) :
    FloatingPrimitive<Double>(variable)

public class FloatPrimitive internal constructor(variable: ReadableVariable<Float>) :
    FloatingPrimitive<Float>(variable)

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

