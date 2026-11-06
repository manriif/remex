package shuttle.model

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
public class StringCharModel(
    public val value: String,
    public val other: Char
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
