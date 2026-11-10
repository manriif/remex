package shuttle.service

import shuttle.annotation.AnyValue
import shuttle.annotation.Composite
import shuttle.annotation.Function
import shuttle.annotation.Inline
import shuttle.annotation.Lambda
import shuttle.annotation.Property
import shuttle.annotation.Service
import shuttle.fault.ArithmeticException
import shuttle.fault.AssertionError
import shuttle.fault.CharacterCodingException
import shuttle.fault.ClassCastException
import shuttle.fault.ConcurrentModificationException
import shuttle.fault.Error
import shuttle.fault.Exception
import shuttle.fault.IllegalArgumentException
import shuttle.fault.IllegalStateException
import shuttle.fault.IndexOutOfBoundsException
import shuttle.fault.NoSuchElementException
import shuttle.fault.NotImplementedError
import shuttle.fault.NullPointerException
import shuttle.fault.NumberFormatException
import shuttle.fault.RuntimeException
import shuttle.fault.Throwable
import shuttle.fault.UnsupportedOperationException
import shuttle.model.ByteArrayByteModel
import shuttle.model.ByteArrayDecodeModel
import shuttle.model.ByteArrayIntModel
import shuttle.model.ByteArrayPairModel
import shuttle.model.ByteArrayRangeModel
import shuttle.model.CharIgnoreCaseModel
import shuttle.model.CharIndexModel
import shuttle.model.CharLastIndexModel
import shuttle.model.CharRadixModel
import shuttle.model.DoubleBoundsModel
import shuttle.model.DoubleDurationModel
import shuttle.model.DoubleIntModel
import shuttle.model.DoublePairModel
import shuttle.model.DoubleUntilModel
import shuttle.model.DurationBoundsModel
import shuttle.model.DurationDoubleModel
import shuttle.model.DurationIntModel
import shuttle.model.DurationPairModel
import shuttle.model.UBytePairModel
import shuttle.model.UShortPairModel
import shuttle.model.UIntPairModel
import shuttle.model.ULongPairModel
import shuttle.model.UIntShiftModel
import shuttle.model.ULongShiftModel
import shuttle.model.DurationUnitModel
import shuttle.model.FloatBoundsModel
import shuttle.model.FloatIntModel
import shuttle.model.FloatPairModel
import shuttle.model.IndexedCharModel
import shuttle.model.InstantDurationModel
import shuttle.model.InstantEpochModel
import shuttle.model.InstantPairModel
import shuttle.model.IntBoundsModel
import shuttle.model.IntDurationModel
import shuttle.model.IntPairModel
import shuttle.model.IntUntilModel
import shuttle.model.LongBoundsModel
import shuttle.model.LongDurationModel
import shuttle.model.LongIntModel
import shuttle.model.LongPairModel
import shuttle.model.LongUntilModel
import shuttle.model.NullableBooleanModel
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableDurationModel
import shuttle.model.NullableFloatModel
import shuttle.model.NullableInstantModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.model.NullableStringModel
import shuttle.model.NullableValue
import shuttle.model.StringCharReplaceModel
import shuttle.model.StringChunkModel
import shuttle.model.StringDelimiterModel
import shuttle.model.StringEncodeModel
import shuttle.model.StringIgnoreCaseModel
import shuttle.model.StringIndexModel
import shuttle.model.StringIntModel
import shuttle.model.StringLastIndexModel
import shuttle.model.StringLinesModel
import shuttle.model.StringPadModel
import shuttle.model.StringPairModel
import shuttle.model.StringRadixModel
import shuttle.model.StringRangeModel
import shuttle.model.StringReplaceModel
import shuttle.model.StringSplitModel
import shuttle.model.UuidParts
import kotlin.io.encoding.Base64
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid

public const val CORE_SERVICE: String = "shuttle.builtin.CoreService"

@Service(
    id = CORE_SERVICE,
    functions = [
        // kotlin.math, on Double
        Function("sqrt", Double::class, Double::class),
        Function("cbrt", Double::class, Double::class),
        Function("exp", Double::class, Double::class),
        Function("ln", Double::class, Double::class),
        Function("log10", Double::class, Double::class),
        Function("log2", Double::class, Double::class),
        Function("sin", Double::class, Double::class),
        Function("cos", Double::class, Double::class),
        Function("tan", Double::class, Double::class),
        Function("asin", Double::class, Double::class),
        Function("acos", Double::class, Double::class),
        Function("atan", Double::class, Double::class),
        Function("floor", Double::class, Double::class),
        Function("ceil", Double::class, Double::class),
        Function("round", Double::class, Double::class),
        Function("truncate", Double::class, Double::class),
        Function("log", DoublePairModel::class, Double::class),
        Function("atan2", DoublePairModel::class, Double::class),
        Function("hypot", DoublePairModel::class, Double::class),

        // kotlin.math, on Float
        Function("sqrt", Float::class, Float::class),
        Function("cbrt", Float::class, Float::class),
        Function("exp", Float::class, Float::class),
        Function("ln", Float::class, Float::class),
        Function("log10", Float::class, Float::class),
        Function("log2", Float::class, Float::class),
        Function("sin", Float::class, Float::class),
        Function("cos", Float::class, Float::class),
        Function("tan", Float::class, Float::class),
        Function("asin", Float::class, Float::class),
        Function("acos", Float::class, Float::class),
        Function("atan", Float::class, Float::class),
        Function("floor", Float::class, Float::class),
        Function("ceil", Float::class, Float::class),
        Function("round", Float::class, Float::class),
        Function("truncate", Float::class, Float::class),
        Function("log", FloatPairModel::class, Float::class),
        Function("atan2", FloatPairModel::class, Float::class),
        Function("hypot", FloatPairModel::class, Float::class),

        // kotlin.math, on every number
        Function("abs", Int::class, Int::class),
        Function("abs", Long::class, Long::class),
        Function("abs", Float::class, Float::class),
        Function("abs", Double::class, Double::class),
        Function("min", IntPairModel::class, Int::class),
        Function("max", IntPairModel::class, Int::class),
        Function("min", LongPairModel::class, Long::class),
        Function("max", LongPairModel::class, Long::class),
        Function("min", FloatPairModel::class, Float::class),
        Function("max", FloatPairModel::class, Float::class),
        Function("min", DoublePairModel::class, Double::class),
        Function("max", DoublePairModel::class, Double::class),

        // ByteArray(size), filled with zeros
        Function("ByteArray", Int::class, ByteArray::class)
    ],
    extensions = [
        // Int
        Function("countOneBits", Int::class, Int::class),
        Function("countLeadingZeroBits", Int::class, Int::class),
        Function("countTrailingZeroBits", Int::class, Int::class),
        Function("takeHighestOneBit", Int::class, Int::class),
        Function("takeLowestOneBit", Int::class, Int::class),
        Function("coerceAtLeast", IntPairModel::class, Int::class),
        Function("coerceAtMost", IntPairModel::class, Int::class),
        Function("coerceIn", IntBoundsModel::class, Int::class),
        Function("mod", IntPairModel::class, Int::class),
        Function("floorDiv", IntPairModel::class, Int::class),
        Function("rotateLeft", IntPairModel::class, Int::class),
        Function("rotateRight", IntPairModel::class, Int::class),
        Function("toString", IntPairModel::class, String::class),
        Function("toHexString", Int::class, String::class),
        Function("digitToChar", Int::class, Char::class),

        // Long
        Function("countOneBits", Long::class, Int::class),
        Function("countLeadingZeroBits", Long::class, Int::class),
        Function("countTrailingZeroBits", Long::class, Int::class),
        Function("takeHighestOneBit", Long::class, Long::class),
        Function("takeLowestOneBit", Long::class, Long::class),
        Function("coerceAtLeast", LongPairModel::class, Long::class),
        Function("coerceAtMost", LongPairModel::class, Long::class),
        Function("coerceIn", LongBoundsModel::class, Long::class),
        Function("mod", LongPairModel::class, Long::class),
        Function("floorDiv", LongPairModel::class, Long::class),
        Function("rotateLeft", LongIntModel::class, Long::class),
        Function("rotateRight", LongIntModel::class, Long::class),
        Function("toString", LongIntModel::class, String::class),
        Function("toHexString", Long::class, String::class),

        // Float
        Function("isNaN", Float::class, Boolean::class),
        Function("isInfinite", Float::class, Boolean::class),
        Function("isFinite", Float::class, Boolean::class),
        Function("roundToInt", Float::class, Int::class),
        Function("roundToLong", Float::class, Long::class),
        Function("pow", FloatPairModel::class, Float::class),
        Function("pow", FloatIntModel::class, Float::class),
        Function("withSign", FloatPairModel::class, Float::class),
        Function("withSign", FloatIntModel::class, Float::class),
        Function("coerceAtLeast", FloatPairModel::class, Float::class),
        Function("coerceAtMost", FloatPairModel::class, Float::class),
        Function("coerceIn", FloatBoundsModel::class, Float::class),

        // Double
        Function("isNaN", Double::class, Boolean::class),
        Function("isInfinite", Double::class, Boolean::class),
        Function("isFinite", Double::class, Boolean::class),
        Function("roundToInt", Double::class, Int::class),
        Function("roundToLong", Double::class, Long::class),
        Function("pow", DoublePairModel::class, Double::class),
        Function("pow", DoubleIntModel::class, Double::class),
        Function("withSign", DoublePairModel::class, Double::class),
        Function("withSign", DoubleIntModel::class, Double::class),
        Function("coerceAtLeast", DoublePairModel::class, Double::class),
        Function("coerceAtMost", DoublePairModel::class, Double::class),
        Function("coerceIn", DoubleBoundsModel::class, Double::class),

        // Char
        Function("isDigit", Char::class, Boolean::class),
        Function("isLetter", Char::class, Boolean::class),
        Function("isLetterOrDigit", Char::class, Boolean::class),
        Function("isWhitespace", Char::class, Boolean::class),
        Function("isUpperCase", Char::class, Boolean::class),
        Function("isLowerCase", Char::class, Boolean::class),
        Function("uppercaseChar", Char::class, Char::class),
        Function("lowercaseChar", Char::class, Char::class),
        Function("uppercase", Char::class, String::class),
        Function("lowercase", Char::class, String::class),
        Function("digitToInt", Char::class, Int::class),
        Function("digitToIntOrNull", Char::class, NullableIntModel::class),
        Function("digitToInt", CharRadixModel::class, Int::class),
        Function("digitToIntOrNull", CharRadixModel::class, NullableIntModel::class),
        Function("equals", CharIgnoreCaseModel::class, Boolean::class),
        Function("titlecase", Char::class, String::class),

        // String
        Function("lowercase", String::class, String::class),
        Function("uppercase", String::class, String::class),
        Function("trim", String::class, String::class),
        Function("trimStart", String::class, String::class),
        Function("trimEnd", String::class, String::class),
        Function("reversed", String::class, String::class),
        Function("isBlank", String::class, Boolean::class),
        Function("isNotBlank", String::class, Boolean::class),
        Function("first", String::class, Char::class),
        Function("last", String::class, Char::class),
        Function("firstOrNull", String::class, NullableCharModel::class),
        Function("lastOrNull", String::class, NullableCharModel::class),
        Function("substring", StringIntModel::class, String::class),
        Function("substring", StringRangeModel::class, String::class),
        Function("take", StringIntModel::class, String::class),
        Function("drop", StringIntModel::class, String::class),
        Function("takeLast", StringIntModel::class, String::class),
        Function("dropLast", StringIntModel::class, String::class),
        Function("repeat", StringIntModel::class, String::class),
        Function("indexOf", StringIndexModel::class, Int::class),
        Function("indexOf", CharIndexModel::class, Int::class),
        Function("lastIndexOf", StringLastIndexModel::class, Int::class),
        Function("lastIndexOf", CharLastIndexModel::class, Int::class),
        Function("removePrefix", StringPairModel::class, String::class),
        Function("removeSuffix", StringPairModel::class, String::class),
        Function("replace", StringReplaceModel::class, String::class),
        Function("padStart", StringPadModel::class, String::class),
        Function("padEnd", StringPadModel::class, String::class),
        Function("toIntOrNull", String::class, NullableIntModel::class),
        Function("toLongOrNull", String::class, NullableLongModel::class),
        Function("toDoubleOrNull", String::class, NullableDoubleModel::class),
        Function("encodeToByteArray", String::class, ByteArray::class),
        Function("encodeToByteArray", StringEncodeModel::class, ByteArray::class),
        Function("equals", StringIgnoreCaseModel::class, Boolean::class),
        Function("compareTo", StringIgnoreCaseModel::class, Int::class),
        Function("substringBefore", StringDelimiterModel::class, String::class),
        Function("substringAfter", StringDelimiterModel::class, String::class),
        Function("substringBeforeLast", StringDelimiterModel::class, String::class),
        Function("substringAfterLast", StringDelimiterModel::class, String::class),
        Function("removeSurrounding", StringDelimiterModel::class, String::class),
        Function("replace", StringCharReplaceModel::class, String::class),
        Function("replaceFirst", StringReplaceModel::class, String::class),
        Function("getOrNull", StringIntModel::class, NullableCharModel::class),
        Function("toInt", String::class, Int::class),
        Function("toLong", String::class, Long::class),
        Function("toFloat", String::class, Float::class),
        Function("toDouble", String::class, Double::class),
        Function("toFloatOrNull", String::class, NullableFloatModel::class),
        Function("toInt", StringRadixModel::class, Int::class),
        Function("toIntOrNull", StringRadixModel::class, NullableIntModel::class),
        Function("toLong", StringRadixModel::class, Long::class),
        Function("toLongOrNull", StringRadixModel::class, NullableLongModel::class),
        Function("toBoolean", String::class, Boolean::class),
        Function("toBooleanStrict", String::class, Boolean::class),
        Function("toBooleanStrictOrNull", String::class, NullableBooleanModel::class),
        Function("hexToInt", String::class, Int::class),
        Function("hexToLong", String::class, Long::class),
        Function("hexToByteArray", String::class, ByteArray::class),

        // String?
        Function("isNullOrEmpty", NullableStringModel::class, Boolean::class),
        Function("isNullOrBlank", NullableStringModel::class, Boolean::class),
        Function("orEmpty", NullableStringModel::class, String::class),

        // Emitted one by one, like Kotlin's sequences.
        Function(
            "splitToSequence",
            StringSplitModel::class,
            Unit::class,
            suspend = true,
            flow = true
        ),
        Function(
            "lineSequence",
            StringLinesModel::class,
            Unit::class,
            suspend = true,
            flow = true
        ),
        Function(
            "chunkedSequence",
            StringChunkModel::class,
            Unit::class,
            suspend = true,
            flow = true
        ),

        // ByteArray
        Function("copyOfRange", ByteArrayRangeModel::class, ByteArray::class),
        Function("contentEquals", ByteArrayPairModel::class, Boolean::class),
        Function("plus", ByteArrayPairModel::class, ByteArray::class),
        Function("decodeToString", ByteArray::class, String::class),
        Function("decodeToString", ByteArrayDecodeModel::class, String::class),
        Function("copyOf", ByteArray::class, ByteArray::class),
        Function("copyOf", ByteArrayIntModel::class, ByteArray::class),
        Function("indexOf", ByteArrayByteModel::class, Int::class),
        Function("contains", ByteArrayByteModel::class, Boolean::class, operator = true),
        Function("toHexString", ByteArray::class, String::class),
        Function("contentToString", ByteArray::class, String::class),

        // UByte and UShort arithmetic gives an UInt, like Kotlin.
        // UByte
        Function("plus", UBytePairModel::class, UInt::class, operator = true),
        Function("minus", UBytePairModel::class, UInt::class, operator = true),
        Function("times", UBytePairModel::class, UInt::class, operator = true),
        Function("div", UBytePairModel::class, UInt::class, operator = true),
        Function("rem", UBytePairModel::class, UInt::class, operator = true),
        Function("compareTo", UBytePairModel::class, Int::class, operator = true),
        Function("and", UBytePairModel::class, UByte::class),
        Function("or", UBytePairModel::class, UByte::class),
        Function("xor", UBytePairModel::class, UByte::class),
        Function("inv", UByte::class, UByte::class),
        Function("toByte", UByte::class, Byte::class),
        Function("toShort", UByte::class, Short::class),
        Function("toInt", UByte::class, Int::class),
        Function("toLong", UByte::class, Long::class),
        Function("toDouble", UByte::class, Double::class),

        // UShort
        Function("plus", UShortPairModel::class, UInt::class, operator = true),
        Function("minus", UShortPairModel::class, UInt::class, operator = true),
        Function("times", UShortPairModel::class, UInt::class, operator = true),
        Function("div", UShortPairModel::class, UInt::class, operator = true),
        Function("rem", UShortPairModel::class, UInt::class, operator = true),
        Function("compareTo", UShortPairModel::class, Int::class, operator = true),
        Function("and", UShortPairModel::class, UShort::class),
        Function("or", UShortPairModel::class, UShort::class),
        Function("xor", UShortPairModel::class, UShort::class),
        Function("inv", UShort::class, UShort::class),
        Function("toByte", UShort::class, Byte::class),
        Function("toShort", UShort::class, Short::class),
        Function("toInt", UShort::class, Int::class),
        Function("toLong", UShort::class, Long::class),
        Function("toDouble", UShort::class, Double::class),

        // UInt
        Function("plus", UIntPairModel::class, UInt::class, operator = true),
        Function("minus", UIntPairModel::class, UInt::class, operator = true),
        Function("times", UIntPairModel::class, UInt::class, operator = true),
        Function("div", UIntPairModel::class, UInt::class, operator = true),
        Function("rem", UIntPairModel::class, UInt::class, operator = true),
        Function("compareTo", UIntPairModel::class, Int::class, operator = true),
        Function("and", UIntPairModel::class, UInt::class),
        Function("or", UIntPairModel::class, UInt::class),
        Function("xor", UIntPairModel::class, UInt::class),
        Function("inv", UInt::class, UInt::class),
        Function("shl", UIntShiftModel::class, UInt::class),
        Function("shr", UIntShiftModel::class, UInt::class),
        Function("toByte", UInt::class, Byte::class),
        Function("toShort", UInt::class, Short::class),
        Function("toInt", UInt::class, Int::class),
        Function("toLong", UInt::class, Long::class),
        Function("toDouble", UInt::class, Double::class),

        // ULong
        Function("plus", ULongPairModel::class, ULong::class, operator = true),
        Function("minus", ULongPairModel::class, ULong::class, operator = true),
        Function("times", ULongPairModel::class, ULong::class, operator = true),
        Function("div", ULongPairModel::class, ULong::class, operator = true),
        Function("rem", ULongPairModel::class, ULong::class, operator = true),
        Function("compareTo", ULongPairModel::class, Int::class, operator = true),
        Function("and", ULongPairModel::class, ULong::class),
        Function("or", ULongPairModel::class, ULong::class),
        Function("xor", ULongPairModel::class, ULong::class),
        Function("inv", ULong::class, ULong::class),
        Function("shl", ULongShiftModel::class, ULong::class),
        Function("shr", ULongShiftModel::class, ULong::class),
        Function("toByte", ULong::class, Byte::class),
        Function("toShort", ULong::class, Short::class),
        Function("toInt", ULong::class, Int::class),
        Function("toLong", ULong::class, Long::class),
        Function("toDouble", ULong::class, Double::class),

        // Unsigned numbers from signed ones, like Kotlin's 5.toUInt().
        Function("toUByte", Int::class, UByte::class),
        Function("toUShort", Int::class, UShort::class),
        Function("toUInt", Int::class, UInt::class),
        Function("toULong", Int::class, ULong::class),
        Function("toUByte", Long::class, UByte::class),
        Function("toUShort", Long::class, UShort::class),
        Function("toUInt", Long::class, UInt::class),
        Function("toULong", Long::class, ULong::class),

        // Created like in Kotlin: 2.5.toDuration(DurationUnit.HOURS).
        Function("toDuration", IntDurationModel::class, Duration::class),
        Function("toDuration", LongDurationModel::class, Duration::class),
        Function("toDuration", DoubleDurationModel::class, Duration::class),

        // Duration
        Function("plus", DurationPairModel::class, Duration::class, operator = true),
        Function("minus", DurationPairModel::class, Duration::class, operator = true),
        Function("times", DurationIntModel::class, Duration::class, operator = true),
        Function("times", DurationDoubleModel::class, Duration::class, operator = true),
        Function("div", DurationIntModel::class, Duration::class, operator = true),
        Function("div", DurationDoubleModel::class, Duration::class, operator = true),
        Function("div", DurationPairModel::class, Double::class, operator = true),
        Function("unaryMinus", Duration::class, Duration::class, operator = true),
        Function("compareTo", DurationPairModel::class, Int::class, operator = true),
        Function("coerceAtLeast", DurationPairModel::class, Duration::class),
        Function("coerceAtMost", DurationPairModel::class, Duration::class),
        Function("coerceIn", DurationBoundsModel::class, Duration::class),
        Function("isNegative", Duration::class, Boolean::class),
        Function("isPositive", Duration::class, Boolean::class),
        Function("isInfinite", Duration::class, Boolean::class),
        Function("isFinite", Duration::class, Boolean::class),
        Function("toDouble", DurationUnitModel::class, Double::class),
        Function("toLong", DurationUnitModel::class, Long::class),
        Function("toIsoString", Duration::class, String::class),
        Function(
            "parseOrNull",
            String::class,
            NullableDurationModel::class,
            receiver = Duration.Companion::class
        ),
        Function(
            "parseIsoStringOrNull",
            String::class,
            NullableDurationModel::class,
            receiver = Duration.Companion::class
        ),

        // Instant
        Function("plus", InstantDurationModel::class, Instant::class, operator = true),
        Function("minus", InstantDurationModel::class, Instant::class, operator = true),
        Function("minus", InstantPairModel::class, Duration::class, operator = true),
        Function("compareTo", InstantPairModel::class, Int::class, operator = true),
        Function("toEpochMilliseconds", Instant::class, Long::class),
        Function(
            "parseOrNull",
            String::class,
            NullableInstantModel::class,
            receiver = Instant.Companion::class
        ),

        // Uuid
        Function("toHexString", Uuid::class, String::class),
        Function("toByteArray", Uuid::class, ByteArray::class),

        // Clock.System.now()
        Function("now", Clock.System::class, Instant::class),

        // Random.Default, like Random.nextInt(until)
        Function("nextInt", Random.Default::class, Int::class),
        Function("nextInt", Int::class, Int::class, receiver = Random.Default::class),
        Function("nextInt", IntUntilModel::class, Int::class, receiver = Random.Default::class),
        Function("nextLong", Random.Default::class, Long::class),
        Function("nextLong", Long::class, Long::class, receiver = Random.Default::class),
        Function("nextLong", LongUntilModel::class, Long::class, receiver = Random.Default::class),
        Function("nextDouble", Random.Default::class, Double::class),
        Function("nextDouble", Double::class, Double::class, receiver = Random.Default::class),
        Function(
            "nextDouble",
            DoubleUntilModel::class,
            Double::class,
            receiver = Random.Default::class
        ),
        Function("nextBoolean", Random.Default::class, Boolean::class),
        Function("nextBytes", Int::class, ByteArray::class, receiver = Random.Default::class),

        // Base64.Default
        Function("encode", ByteArray::class, String::class, receiver = Base64.Default::class),
        Function("decode", String::class, ByteArray::class, receiver = Base64.Default::class)
    ],
    properties = [
        // Int
        Property("absoluteValue", Int::class, Int::class),
        Property("sign", Int::class, Int::class),

        // Long
        Property("absoluteValue", Long::class, Long::class),
        Property("sign", Long::class, Int::class),

        // Float
        Property("absoluteValue", Float::class, Float::class),
        Property("sign", Float::class, Float::class),

        // Double
        Property("absoluteValue", Double::class, Double::class),
        Property("sign", Double::class, Double::class),

        // String
        Property("lastIndex", String::class, Int::class),

        // Duration
        Property("absoluteValue", Duration::class, Duration::class),
        Property("inWholeNanoseconds", Duration::class, Long::class),
        Property("inWholeMicroseconds", Duration::class, Long::class),
        Property("inWholeMilliseconds", Duration::class, Long::class),
        Property("inWholeSeconds", Duration::class, Long::class),
        Property("inWholeMinutes", Duration::class, Long::class),
        Property("inWholeHours", Duration::class, Long::class),
        Property("inWholeDays", Duration::class, Long::class),

        // Instant
        Property("epochSeconds", Instant::class, Long::class),
        Property("nanosecondsOfSecond", Instant::class, Int::class),
        Property("isDistantPast", Instant::class, Boolean::class),
        Property("isDistantFuture", Instant::class, Boolean::class),

        // Created like in Kotlin: 5.seconds.
        Property("nanoseconds", Int::class, Duration::class),
        Property("microseconds", Int::class, Duration::class),
        Property("milliseconds", Int::class, Duration::class),
        Property("seconds", Int::class, Duration::class),
        Property("minutes", Int::class, Duration::class),
        Property("hours", Int::class, Duration::class),
        Property("days", Int::class, Duration::class),
        Property("nanoseconds", Long::class, Duration::class),
        Property("microseconds", Long::class, Duration::class),
        Property("milliseconds", Long::class, Duration::class),
        Property("seconds", Long::class, Duration::class),
        Property("minutes", Long::class, Duration::class),
        Property("hours", Long::class, Duration::class),
        Property("days", Long::class, Duration::class),
        Property("nanoseconds", Double::class, Duration::class),
        Property("microseconds", Double::class, Duration::class),
        Property("milliseconds", Double::class, Duration::class),
        Property("seconds", Double::class, Duration::class),
        Property("minutes", Double::class, Duration::class),
        Property("hours", Double::class, Duration::class),
        Property("days", Double::class, Duration::class)
    ],
    inlines = [
        // Preconditions, throwing with Kotlin's messages.
        Inline("require", Boolean::class, Unit::class),
        Inline(
            "require",
            Boolean::class,
            Unit::class,
            [Lambda("lazyMessage", output = String::class)]
        ),
        Inline("check", Boolean::class, Unit::class),
        Inline(
            "check",
            Boolean::class,
            Unit::class,
            [Lambda("lazyMessage", output = String::class)]
        ),
        Inline("requireNotNull", NullableValue::class, AnyValue::class),
        Inline(
            "requireNotNull",
            NullableValue::class,
            AnyValue::class,
            [Lambda("lazyMessage", output = String::class)]
        ),
        Inline("checkNotNull", NullableValue::class, AnyValue::class),
        Inline(
            "checkNotNull",
            NullableValue::class,
            AnyValue::class,
            [Lambda("lazyMessage", output = String::class)]
        ),

        // Loops
        Inline(
            "repeat",
            Int::class,
            Unit::class,
            [Lambda("action", Int::class, Unit::class)]
        ),

        // String
        Inline(
            "any",
            String::class,
            Boolean::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "all",
            String::class,
            Boolean::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "none",
            String::class,
            Boolean::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "count",
            String::class,
            Int::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "indexOfFirst",
            String::class,
            Int::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "indexOfLast",
            String::class,
            Int::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "filter",
            String::class,
            String::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "filterNot",
            String::class,
            String::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "takeWhile",
            String::class,
            String::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "dropWhile",
            String::class,
            String::class,
            [Lambda("predicate", Char::class, Boolean::class)],
            extension = true
        ),
        Inline(
            "forEach",
            String::class,
            Unit::class,
            [Lambda("action", Char::class)],
            extension = true
        ),
        Inline(
            "forEachIndexed",
            String::class,
            Unit::class,
            [Lambda("action", IndexedCharModel::class)],
            extension = true
        )
    ],
    composites = [
        Composite(
            Duration::class,
            DurationMapper::class,
            factories = [
                Function("parse", String::class, Duration::class),
                Function("parseIsoString", String::class, Duration::class)
            ]
        ),
        Composite(DurationUnit::class, DurationUnitMapper::class),
        Composite(UByte::class, UByteMapper::class),
        Composite(UShort::class, UShortMapper::class),
        Composite(UInt::class, UIntMapper::class),
        Composite(ULong::class, ULongMapper::class),
        Composite(
            Instant::class,
            InstantMapper::class,
            factories = [
                Function("fromEpochSeconds", InstantEpochModel::class, Instant::class),
                Function("fromEpochMilliseconds", Long::class, Instant::class),
                Function("parse", String::class, Instant::class)
            ]
        ),
        Composite(
            Uuid::class,
            UuidMapper::class,
            factories = [
                Function("parse", String::class, Uuid::class),
                Function("fromLongs", UuidParts::class, Uuid::class),
                Function("random", Unit::class, Uuid::class),
                Function("parseHex", String::class, Uuid::class),
                Function("fromByteArray", ByteArray::class, Uuid::class)
            ]
        )
    ],
    faults = [
        Throwable::class,
        Error::class,
        AssertionError::class,
        NotImplementedError::class,
        Exception::class,
        CharacterCodingException::class,
        RuntimeException::class,
        ArithmeticException::class,
        ClassCastException::class,
        ConcurrentModificationException::class,
        IllegalArgumentException::class,
        NumberFormatException::class,
        IllegalStateException::class,
        IndexOutOfBoundsException::class,
        NoSuchElementException::class,
        NullPointerException::class,
        UnsupportedOperationException::class
    ]
)
public interface CoreService
