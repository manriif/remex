package shuttle.model

import shuttle.annotation.FunctionInput

// The operands of the unsigned operators, which the server runs.

@FunctionInput
public class UBytePairModel(
    public val value: UByte,
    public val other: UByte
)

@FunctionInput
public class UShortPairModel(
    public val value: UShort,
    public val other: UShort
)

@FunctionInput
public class UIntPairModel(
    public val value: UInt,
    public val other: UInt
)

@FunctionInput
public class ULongPairModel(
    public val value: ULong,
    public val other: ULong
)

@FunctionInput
public class UIntShiftModel(
    public val value: UInt,
    public val bitCount: Int
)

@FunctionInput
public class ULongShiftModel(
    public val value: ULong,
    public val bitCount: Int
)
