@file:Suppress("FunctionName")

package shuttle.client.compiler.reference

import shuttle.client.compiler.character.CharacterInternal
import shuttle.client.compiler.comparison.Equatable
import shuttle.client.compiler.evaluation.BooleanInternal
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.number.Float32Internal
import shuttle.client.compiler.number.Float64Internal
import shuttle.client.compiler.number.Int16Internal
import shuttle.client.compiler.number.Int32Internal
import shuttle.client.compiler.number.Int64Internal
import shuttle.client.compiler.number.Int8
import shuttle.client.compiler.number.Int8Internal
import kotlin.reflect.KProperty

public sealed interface Reference<T> {

    public sealed interface Evaluated<T> : Reference<T>, Equatable<T>

    public sealed interface Argument<T> : Reference<T>

    public sealed interface Input<T> : Argument<T>

    public sealed interface Output<T> : Argument<T>, Evaluated<T>

    public sealed interface Primitive<T> : Argument<T>, Evaluated<T>
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

public sealed class BooleanReference : Reference.Primitive<Boolean>, BooleanInternal

public sealed class ByteReference : Reference.Primitive<Byte>, Int8Internal

public sealed class ShortReference : Reference.Primitive<Short>, Int16Internal

public sealed class IntReference : Reference.Primitive<Int>, Int32Internal

public sealed class LongReference : Reference.Primitive<Long>, Int64Internal

public sealed class FloatReference : Reference.Primitive<Float>, Float32Internal

public sealed class DoubleReference : Reference.Primitive<Double>, Float64Internal

public sealed class CharReference : Reference.Primitive<Char>, CharacterInternal

public sealed class StringReference : Reference.Primitive<String>

public sealed class NullableStringReference : Reference.Primitive<String?>

public sealed class ByteArrayReference : Reference.Primitive<ByteArray>