package shuttle.model

import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.AnyValue
import shuttle.annotation.FunctionInput

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class IntPairModel(
    public val value: Int,
    public val other: Int
)

@FunctionInput
public class IntBoundsModel(
    public val value: Int,
    public val minimumValue: Int,
    public val maximumValue: Int
)

@FunctionInput
public class IntUntilModel(
    public val from: Int,
    public val until: Int
)

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class LongPairModel(
    public val value: Long,
    public val other: Long
)

@FunctionInput
public class LongIntModel(
    public val value: Long,
    public val other: Int
)

@FunctionInput
public class LongBoundsModel(
    public val value: Long,
    public val minimumValue: Long,
    public val maximumValue: Long
)

@FunctionInput
public class LongUntilModel(
    public val from: Long,
    public val until: Long
)

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class FloatPairModel(
    public val value: Float,
    public val other: Float
)

@FunctionInput
public class FloatIntModel(
    public val value: Float,
    public val other: Int
)

@FunctionInput
public class FloatBoundsModel(
    public val value: Float,
    public val minimumValue: Float,
    public val maximumValue: Float
)

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class DoublePairModel(
    public val value: Double,
    public val other: Double
)

@FunctionInput
public class DoubleIntModel(
    public val value: Double,
    public val other: Int
)

@FunctionInput
public class DoubleBoundsModel(
    public val value: Double,
    public val minimumValue: Double,
    public val maximumValue: Double
)

@FunctionInput
public class DoubleUntilModel(
    public val from: Double,
    public val until: Double
)

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class CharIgnoreCaseModel(
    public val value: Char,
    public val other: Char,
    public val ignoreCase: Boolean
)

@FunctionInput
public class CharRadixModel(
    public val value: Char,
    public val radix: Int
)

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class StringPairModel(
    public val value: String,
    public val other: String
)

@FunctionInput
public class StringIntModel(
    public val value: String,
    public val other: Int
)

@FunctionInput
public class StringRangeModel(
    public val value: String,
    public val startIndex: Int,
    public val endIndex: Int
)

@FunctionInput
public class StringReplaceModel(
    public val value: String,
    public val oldValue: String,
    public val newValue: String
)

@FunctionInput
public class StringPadModel(
    public val value: String,
    public val length: Int,
    public val padChar: Char
)

// Kotlin's indexOf and lastIndexOf, their defaults applied when a program leaves them out.
@FunctionInput
public class StringIndexModel(
    public val value: String,
    public val string: String,
    public val startIndex: Int = 0,
    public val ignoreCase: Boolean = false
)

@FunctionInput
public class StringLastIndexModel(
    public val value: String,
    public val string: String,
    public val startIndex: Int = value.lastIndex,
    public val ignoreCase: Boolean = false
)

@FunctionInput
public class CharIndexModel(
    public val value: String,
    public val char: Char,
    public val startIndex: Int = 0,
    public val ignoreCase: Boolean = false
)

@FunctionInput
public class CharLastIndexModel(
    public val value: String,
    public val char: Char,
    public val startIndex: Int = value.lastIndex,
    public val ignoreCase: Boolean = false
)

@FunctionInput
public class StringIgnoreCaseModel(
    public val value: String,
    public val other: String,
    public val ignoreCase: Boolean
)

@FunctionInput
public class StringDelimiterModel(
    public val value: String,
    public val delimiter: String
)

@FunctionInput
public class StringCharReplaceModel(
    public val value: String,
    public val oldChar: Char,
    public val newChar: Char
)

@FunctionInput
public class StringRadixModel(
    public val value: String,
    public val radix: Int
)

@FunctionInput
public class StringEncodeModel(
    public val value: String,
    public val startIndex: Int,
    public val endIndex: Int,
    public val throwOnInvalidSequence: Boolean
)

@FunctionInput
public class StringSplitModel(
    public val value: String,
    public val delimiter: String,
    public val collector: FlowCollector<String>
)

@FunctionInput
public class StringLinesModel(
    public val value: String,
    public val collector: FlowCollector<String>
)

@FunctionInput
public class StringChunkModel(
    public val value: String,
    public val size: Int,
    public val collector: FlowCollector<String>
)

// A nullable value of any kind, like the input of requireNotNull. Never crosses the wire.
public class NullableValue(public val value: AnyValue?)

// The parameters of an indexed lambda, like forEachIndexed. Never crosses the wire.
public class IndexedCharModel(
    public val index: Int,
    public val value: Char
)

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

@FunctionInput
public class ByteArrayPairModel(
    public val value: ByteArray,
    public val other: ByteArray
)

@FunctionInput
public class ByteArrayRangeModel(
    public val value: ByteArray,
    public val fromIndex: Int,
    public val toIndex: Int
)

@FunctionInput
public class ByteArrayIntModel(
    public val value: ByteArray,
    public val newSize: Int
)

@FunctionInput
public class ByteArrayByteModel(
    public val value: ByteArray,
    public val element: Byte
)

@FunctionInput
public class ByteArrayDecodeModel(
    public val value: ByteArray,
    public val startIndex: Int,
    public val endIndex: Int,
    public val throwOnInvalidSequence: Boolean
)
