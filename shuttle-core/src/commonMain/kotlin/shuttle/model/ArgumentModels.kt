package shuttle.model

import shuttle.annotation.FunctionInput
import shuttle.annotation.Receiver

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@Receiver
public class IntPairModel(
    public val value: Int,
    public val other: Int
)

@FunctionInput
@Receiver
public class IntBoundsModel(
    public val value: Int,
    public val minimumValue: Int,
    public val maximumValue: Int
)

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@Receiver
public class LongPairModel(
    public val value: Long,
    public val other: Long
)

@FunctionInput
@Receiver
public class LongIntModel(
    public val value: Long,
    public val other: Int
)

@FunctionInput
@Receiver
public class LongBoundsModel(
    public val value: Long,
    public val minimumValue: Long,
    public val maximumValue: Long
)

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@Receiver
public class FloatPairModel(
    public val value: Float,
    public val other: Float
)

@FunctionInput
@Receiver
public class FloatIntModel(
    public val value: Float,
    public val other: Int
)

@FunctionInput
@Receiver
public class FloatBoundsModel(
    public val value: Float,
    public val minimumValue: Float,
    public val maximumValue: Float
)

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@Receiver
public class DoublePairModel(
    public val value: Double,
    public val other: Double
)

@FunctionInput
@Receiver
public class DoubleIntModel(
    public val value: Double,
    public val other: Int
)

@FunctionInput
@Receiver
public class DoubleBoundsModel(
    public val value: Double,
    public val minimumValue: Double,
    public val maximumValue: Double
)

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@Receiver
public class StringPairModel(
    public val value: String,
    public val other: String
)

@FunctionInput
@Receiver
public class StringIntModel(
    public val value: String,
    public val other: Int
)

@FunctionInput
@Receiver
public class StringCharModel(
    public val value: String,
    public val other: Char
)

@FunctionInput
@Receiver
public class StringRangeModel(
    public val value: String,
    public val startIndex: Int,
    public val endIndex: Int
)

@FunctionInput
@Receiver
public class StringReplaceModel(
    public val value: String,
    public val oldValue: String,
    public val newValue: String
)

@FunctionInput
@Receiver
public class StringPadModel(
    public val value: String,
    public val length: Int,
    public val padChar: Char
)

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

@FunctionInput
@Receiver
public class ByteArrayPairModel(
    public val value: ByteArray,
    public val other: ByteArray
)

@FunctionInput
@Receiver
public class ByteArrayIntModel(
    public val value: ByteArray,
    public val other: Int
)

@FunctionInput
@Receiver
public class ByteArrayRangeModel(
    public val value: ByteArray,
    public val fromIndex: Int,
    public val toIndex: Int
)
