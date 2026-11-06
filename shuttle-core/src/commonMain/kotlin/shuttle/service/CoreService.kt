package shuttle.service

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid
import shuttle.annotation.Composite
import shuttle.annotation.Function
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
import shuttle.model.ByteArrayPairModel
import shuttle.model.ByteArrayRangeModel
import shuttle.model.DoubleBoundsModel
import shuttle.model.DoubleDurationModel
import shuttle.model.DoubleIntModel
import shuttle.model.DoublePairModel
import shuttle.model.FloatBoundsModel
import shuttle.model.FloatIntModel
import shuttle.model.FloatPairModel
import shuttle.model.InstantEpochModel
import shuttle.model.IntBoundsModel
import shuttle.model.IntDurationModel
import shuttle.model.IntPairModel
import shuttle.model.LongBoundsModel
import shuttle.model.LongDurationModel
import shuttle.model.LongIntModel
import shuttle.model.LongPairModel
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.model.StringCharModel
import shuttle.model.StringIntModel
import shuttle.model.StringPadModel
import shuttle.model.StringPairModel
import shuttle.model.StringRangeModel
import shuttle.model.StringReplaceModel
import shuttle.model.UuidParts

public const val CORE_SERVICE: String = "shuttle.builtin.CoreService"

@Service(
    id = CORE_SERVICE,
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
        Function("indexOf", StringPairModel::class, Int::class),
        Function("indexOf", StringCharModel::class, Int::class),
        Function("lastIndexOf", StringPairModel::class, Int::class),
        Function("lastIndexOf", StringCharModel::class, Int::class),
        Function("removePrefix", StringPairModel::class, String::class),
        Function("removeSuffix", StringPairModel::class, String::class),
        Function("replace", StringReplaceModel::class, String::class),
        Function("padStart", StringPadModel::class, String::class),
        Function("padEnd", StringPadModel::class, String::class),
        Function("toIntOrNull", String::class, NullableIntModel::class),
        Function("toLongOrNull", String::class, NullableLongModel::class),
        Function("toDoubleOrNull", String::class, NullableDoubleModel::class),
        Function("encodeToByteArray", String::class, ByteArray::class),

        // ByteArray
        Function("copyOfRange", ByteArrayRangeModel::class, ByteArray::class),
        Function("contentEquals", ByteArrayPairModel::class, Boolean::class),
        Function("plus", ByteArrayPairModel::class, ByteArray::class),
        Function("decodeToString", ByteArray::class, String::class),

        // Created like in Kotlin: 2.5.toDuration(DurationUnit.HOURS).
        Function("toDuration", IntDurationModel::class, Duration::class),
        Function("toDuration", LongDurationModel::class, Duration::class),
        Function("toDuration", DoubleDurationModel::class, Duration::class),

        // Clock.System.now()
        Function("now", Clock.System::class, Instant::class)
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
    composites = [
        Composite(Duration::class, DurationMapper::class),
        Composite(DurationUnit::class, DurationUnitMapper::class),
        Composite(
            Instant::class,
            InstantMapper::class,
            factories = [
                Function("fromEpochSeconds", InstantEpochModel::class, Instant::class),
                Function("fromEpochMilliseconds", Long::class, Instant::class)
            ]
        ),
        Composite(
            Uuid::class,
            UuidMapper::class,
            factories = [
                Function("parse", String::class, Uuid::class),
                Function("fromLongs", UuidParts::class, Uuid::class),
                Function("random", Unit::class, Uuid::class)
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
