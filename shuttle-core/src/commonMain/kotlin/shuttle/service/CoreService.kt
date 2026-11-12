// The service mirrors members of the Kotlin types, like UByte.plus, as extensions programs call.
@file:Suppress("EXTENSION_SHADOWED_BY_MEMBER")

package shuttle.service

import shuttle.annotation.Composite
import shuttle.annotation.Inline
import shuttle.annotation.ProgramOnly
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
import kotlin.io.encoding.Base64
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow

public const val CORE_SERVICE: String = "shuttle.builtin.CoreService"

@Service(
    id = CORE_SERVICE,
    composites = [
        Composite(Duration::class, DurationMapper::class),
        Composite(DurationUnit::class, DurationUnitMapper::class),
        Composite(UByte::class, UByteMapper::class),
        Composite(UShort::class, UShortMapper::class),
        Composite(UInt::class, UIntMapper::class),
        Composite(ULong::class, ULongMapper::class),
        Composite(Instant::class, InstantMapper::class),
        Composite(Uuid::class, UuidMapper::class)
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
@ProgramOnly
public interface CoreService {

    // kotlin.math, on Double
    public fun sqrt(value: Double): Double

    public fun cbrt(value: Double): Double

    public fun exp(value: Double): Double

    public fun ln(value: Double): Double

    public fun log10(value: Double): Double

    public fun log2(value: Double): Double

    public fun sin(value: Double): Double

    public fun cos(value: Double): Double

    public fun tan(value: Double): Double

    public fun asin(value: Double): Double

    public fun acos(value: Double): Double

    public fun atan(value: Double): Double

    public fun floor(value: Double): Double

    public fun ceil(value: Double): Double

    public fun round(value: Double): Double

    public fun truncate(value: Double): Double

    public fun log(value: Double, other: Double): Double

    public fun atan2(value: Double, other: Double): Double

    public fun hypot(value: Double, other: Double): Double

    // kotlin.math, on Float
    public fun sqrt(value: Float): Float

    public fun cbrt(value: Float): Float

    public fun exp(value: Float): Float

    public fun ln(value: Float): Float

    public fun log10(value: Float): Float

    public fun log2(value: Float): Float

    public fun sin(value: Float): Float

    public fun cos(value: Float): Float

    public fun tan(value: Float): Float

    public fun asin(value: Float): Float

    public fun acos(value: Float): Float

    public fun atan(value: Float): Float

    public fun floor(value: Float): Float

    public fun ceil(value: Float): Float

    public fun round(value: Float): Float

    public fun truncate(value: Float): Float

    public fun log(value: Float, other: Float): Float

    public fun atan2(value: Float, other: Float): Float

    public fun hypot(value: Float, other: Float): Float

    // kotlin.math, on every number
    public fun abs(value: Int): Int

    public fun abs(value: Long): Long

    public fun abs(value: Float): Float

    public fun abs(value: Double): Double

    public fun min(value: Int, other: Int): Int

    public fun max(value: Int, other: Int): Int

    public fun min(value: Long, other: Long): Long

    public fun max(value: Long, other: Long): Long

    public fun min(value: Float, other: Float): Float

    public fun max(value: Float, other: Float): Float

    public fun min(value: Double, other: Double): Double

    public fun max(value: Double, other: Double): Double

    // ByteArray(size), filled with zeros
    public fun ByteArray(value: Int): ByteArray

    // Int
    public fun Int.countOneBits(): Int

    public fun Int.countLeadingZeroBits(): Int

    public fun Int.countTrailingZeroBits(): Int

    public fun Int.takeHighestOneBit(): Int

    public fun Int.takeLowestOneBit(): Int

    public fun Int.coerceAtLeast(other: Int): Int

    public fun Int.coerceAtMost(other: Int): Int

    public fun Int.coerceIn(minimumValue: Int, maximumValue: Int): Int

    public fun Int.mod(other: Int): Int

    public fun Int.floorDiv(other: Int): Int

    public fun Int.rotateLeft(other: Int): Int

    public fun Int.rotateRight(other: Int): Int

    public fun Int.toString(other: Int): String

    public fun Int.toHexString(): String

    public fun Int.digitToChar(): Char

    // Long
    public fun Long.countOneBits(): Int

    public fun Long.countLeadingZeroBits(): Int

    public fun Long.countTrailingZeroBits(): Int

    public fun Long.takeHighestOneBit(): Long

    public fun Long.takeLowestOneBit(): Long

    public fun Long.coerceAtLeast(other: Long): Long

    public fun Long.coerceAtMost(other: Long): Long

    public fun Long.coerceIn(minimumValue: Long, maximumValue: Long): Long

    public fun Long.mod(other: Long): Long

    public fun Long.floorDiv(other: Long): Long

    public fun Long.rotateLeft(other: Int): Long

    public fun Long.rotateRight(other: Int): Long

    public fun Long.toString(other: Int): String

    public fun Long.toHexString(): String

    // Float
    public fun Float.isNaN(): Boolean

    public fun Float.isInfinite(): Boolean

    public fun Float.isFinite(): Boolean

    public fun Float.roundToInt(): Int

    public fun Float.roundToLong(): Long

    public fun Float.pow(other: Float): Float

    public fun Float.pow(other: Int): Float

    public fun Float.withSign(other: Float): Float

    public fun Float.withSign(other: Int): Float

    public fun Float.coerceAtLeast(other: Float): Float

    public fun Float.coerceAtMost(other: Float): Float

    public fun Float.coerceIn(minimumValue: Float, maximumValue: Float): Float

    // Double
    public fun Double.isNaN(): Boolean

    public fun Double.isInfinite(): Boolean

    public fun Double.isFinite(): Boolean

    public fun Double.roundToInt(): Int

    public fun Double.roundToLong(): Long

    public fun Double.pow(other: Double): Double

    public fun Double.pow(other: Int): Double

    public fun Double.withSign(other: Double): Double

    public fun Double.withSign(other: Int): Double

    public fun Double.coerceAtLeast(other: Double): Double

    public fun Double.coerceAtMost(other: Double): Double

    public fun Double.coerceIn(minimumValue: Double, maximumValue: Double): Double

    // Char
    public fun Char.isDigit(): Boolean

    public fun Char.isLetter(): Boolean

    public fun Char.isLetterOrDigit(): Boolean

    public fun Char.isWhitespace(): Boolean

    public fun Char.isUpperCase(): Boolean

    public fun Char.isLowerCase(): Boolean

    public fun Char.uppercaseChar(): Char

    public fun Char.lowercaseChar(): Char

    public fun Char.uppercase(): String

    public fun Char.lowercase(): String

    public fun Char.digitToInt(): Int

    public fun Char.digitToIntOrNull(): Int?

    public fun Char.digitToInt(radix: Int): Int

    public fun Char.digitToIntOrNull(radix: Int): Int?

    public fun Char.equals(other: Char, ignoreCase: Boolean): Boolean

    public fun Char.titlecase(): String

    // String
    public fun String.lowercase(): String

    public fun String.uppercase(): String

    public fun String.trim(): String

    public fun String.trimStart(): String

    public fun String.trimEnd(): String

    public fun String.reversed(): String

    public fun String.isBlank(): Boolean

    public fun String.isNotBlank(): Boolean

    public fun String.first(): Char

    public fun String.last(): Char

    public fun String.firstOrNull(): Char?

    public fun String.lastOrNull(): Char?

    public fun String.substring(other: Int): String

    public fun String.substring(startIndex: Int, endIndex: Int): String

    public fun String.take(other: Int): String

    public fun String.drop(other: Int): String

    public fun String.takeLast(other: Int): String

    public fun String.dropLast(other: Int): String

    public fun String.repeat(other: Int): String

    public fun String.indexOf(string: String, startIndex: Int = 0, ignoreCase: Boolean = false): Int

    public fun String.indexOf(char: Char, startIndex: Int = 0, ignoreCase: Boolean = false): Int

    public fun String.lastIndexOf(
        string: String,
        startIndex: Int = length - 1,
        ignoreCase: Boolean = false
    ): Int

    public fun String.lastIndexOf(
        char: Char,
        startIndex: Int = length - 1,
        ignoreCase: Boolean = false
    ): Int

    public fun String.removePrefix(other: String): String

    public fun String.removeSuffix(other: String): String

    public fun String.replace(oldValue: String, newValue: String): String

    public fun String.padStart(length: Int, padChar: Char): String

    public fun String.padEnd(length: Int, padChar: Char): String

    public fun String.toIntOrNull(): Int?

    public fun String.toLongOrNull(): Long?

    public fun String.toDoubleOrNull(): Double?

    public fun String.encodeToByteArray(): ByteArray

    public fun String.encodeToByteArray(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray

    public fun String.equals(other: String, ignoreCase: Boolean): Boolean

    public fun String.compareTo(other: String, ignoreCase: Boolean): Int

    public fun String.substringBefore(delimiter: String): String

    public fun String.substringAfter(delimiter: String): String

    public fun String.substringBeforeLast(delimiter: String): String

    public fun String.substringAfterLast(delimiter: String): String

    public fun String.removeSurrounding(delimiter: String): String

    public fun String.replace(oldChar: Char, newChar: Char): String

    public fun String.replaceFirst(oldValue: String, newValue: String): String

    public fun String.getOrNull(other: Int): Char?

    public fun String.toInt(): Int

    public fun String.toLong(): Long

    public fun String.toFloat(): Float

    public fun String.toDouble(): Double

    public fun String.toFloatOrNull(): Float?

    public fun String.toInt(radix: Int): Int

    public fun String.toIntOrNull(radix: Int): Int?

    public fun String.toLong(radix: Int): Long

    public fun String.toLongOrNull(radix: Int): Long?

    public fun String.toBoolean(): Boolean

    public fun String.toBooleanStrict(): Boolean

    public fun String.toBooleanStrictOrNull(): Boolean?

    public fun String.hexToInt(): Int

    public fun String.hexToLong(): Long

    public fun String.hexToByteArray(): ByteArray

    // String?
    public fun String?.isNullOrEmpty(): Boolean

    public fun String?.isNullOrBlank(): Boolean

    public fun String?.orEmpty(): String

    // Emitted one by one, like Kotlin's sequences.
    public fun String.splitToSequence(delimiter: String): Flow<String>

    public fun String.lineSequence(): Flow<String>

    public fun String.chunkedSequence(size: Int): Flow<String>

    // ByteArray
    public fun ByteArray.copyOfRange(fromIndex: Int, toIndex: Int): ByteArray

    public fun ByteArray.contentEquals(other: ByteArray): Boolean

    public fun ByteArray.plus(other: ByteArray): ByteArray

    public fun ByteArray.decodeToString(): String

    public fun ByteArray.decodeToString(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String

    public fun ByteArray.copyOf(): ByteArray

    public fun ByteArray.copyOf(newSize: Int): ByteArray

    public fun ByteArray.indexOf(element: Byte): Int

    public operator fun ByteArray.contains(element: Byte): Boolean

    public fun ByteArray.toHexString(): String

    public fun ByteArray.contentToString(): String

    // UByte and UShort arithmetic gives an UInt, like Kotlin.
    // UByte
    public operator fun UByte.plus(other: UByte): UInt

    public operator fun UByte.minus(other: UByte): UInt

    public operator fun UByte.times(other: UByte): UInt

    public operator fun UByte.div(other: UByte): UInt

    public operator fun UByte.rem(other: UByte): UInt

    public operator fun UByte.compareTo(other: UByte): Int

    public fun UByte.and(other: UByte): UByte

    public fun UByte.or(other: UByte): UByte

    public fun UByte.xor(other: UByte): UByte

    public fun UByte.inv(): UByte

    public fun UByte.toByte(): Byte

    public fun UByte.toShort(): Short

    public fun UByte.toInt(): Int

    public fun UByte.toLong(): Long

    public fun UByte.toDouble(): Double

    // UShort
    public operator fun UShort.plus(other: UShort): UInt

    public operator fun UShort.minus(other: UShort): UInt

    public operator fun UShort.times(other: UShort): UInt

    public operator fun UShort.div(other: UShort): UInt

    public operator fun UShort.rem(other: UShort): UInt

    public operator fun UShort.compareTo(other: UShort): Int

    public fun UShort.and(other: UShort): UShort

    public fun UShort.or(other: UShort): UShort

    public fun UShort.xor(other: UShort): UShort

    public fun UShort.inv(): UShort

    public fun UShort.toByte(): Byte

    public fun UShort.toShort(): Short

    public fun UShort.toInt(): Int

    public fun UShort.toLong(): Long

    public fun UShort.toDouble(): Double

    // UInt
    public operator fun UInt.plus(other: UInt): UInt

    public operator fun UInt.minus(other: UInt): UInt

    public operator fun UInt.times(other: UInt): UInt

    public operator fun UInt.div(other: UInt): UInt

    public operator fun UInt.rem(other: UInt): UInt

    public operator fun UInt.compareTo(other: UInt): Int

    public fun UInt.and(other: UInt): UInt

    public fun UInt.or(other: UInt): UInt

    public fun UInt.xor(other: UInt): UInt

    public fun UInt.inv(): UInt

    public fun UInt.shl(bitCount: Int): UInt

    public fun UInt.shr(bitCount: Int): UInt

    public fun UInt.toByte(): Byte

    public fun UInt.toShort(): Short

    public fun UInt.toInt(): Int

    public fun UInt.toLong(): Long

    public fun UInt.toDouble(): Double

    // ULong
    public operator fun ULong.plus(other: ULong): ULong

    public operator fun ULong.minus(other: ULong): ULong

    public operator fun ULong.times(other: ULong): ULong

    public operator fun ULong.div(other: ULong): ULong

    public operator fun ULong.rem(other: ULong): ULong

    public operator fun ULong.compareTo(other: ULong): Int

    public fun ULong.and(other: ULong): ULong

    public fun ULong.or(other: ULong): ULong

    public fun ULong.xor(other: ULong): ULong

    public fun ULong.inv(): ULong

    public fun ULong.shl(bitCount: Int): ULong

    public fun ULong.shr(bitCount: Int): ULong

    public fun ULong.toByte(): Byte

    public fun ULong.toShort(): Short

    public fun ULong.toInt(): Int

    public fun ULong.toLong(): Long

    public fun ULong.toDouble(): Double

    // Unsigned numbers from signed ones, like Kotlin's 5.toUInt().
    public fun Int.toUByte(): UByte

    public fun Int.toUShort(): UShort

    public fun Int.toUInt(): UInt

    public fun Int.toULong(): ULong

    public fun Long.toUByte(): UByte

    public fun Long.toUShort(): UShort

    public fun Long.toUInt(): UInt

    public fun Long.toULong(): ULong

    // Created like in Kotlin: 2.5.toDuration(DurationUnit.HOURS).
    public fun Int.toDuration(unit: DurationUnit): Duration

    public fun Long.toDuration(unit: DurationUnit): Duration

    public fun Double.toDuration(unit: DurationUnit): Duration

    // Duration
    public operator fun Duration.plus(other: Duration): Duration

    public operator fun Duration.minus(other: Duration): Duration

    public operator fun Duration.times(other: Int): Duration

    public operator fun Duration.times(other: Double): Duration

    public operator fun Duration.div(other: Int): Duration

    public operator fun Duration.div(other: Double): Duration

    public operator fun Duration.div(other: Duration): Double

    public operator fun Duration.unaryMinus(): Duration

    public operator fun Duration.compareTo(other: Duration): Int

    public fun Duration.coerceAtLeast(other: Duration): Duration

    public fun Duration.coerceAtMost(other: Duration): Duration

    public fun Duration.coerceIn(minimumValue: Duration, maximumValue: Duration): Duration

    public fun Duration.isNegative(): Boolean

    public fun Duration.isPositive(): Boolean

    public fun Duration.isInfinite(): Boolean

    public fun Duration.isFinite(): Boolean

    public fun Duration.toDouble(unit: DurationUnit): Double

    public fun Duration.toLong(unit: DurationUnit): Long

    public fun Duration.toIsoString(): String

    public fun Duration.Companion.parseOrNull(value: String): Duration?

    public fun Duration.Companion.parseIsoStringOrNull(value: String): Duration?

    // Instant
    public operator fun Instant.plus(other: Duration): Instant

    public operator fun Instant.minus(other: Duration): Instant

    public operator fun Instant.minus(other: Instant): Duration

    public operator fun Instant.compareTo(other: Instant): Int

    public fun Instant.toEpochMilliseconds(): Long

    public fun Instant.Companion.parseOrNull(value: String): Instant?

    // Uuid
    public fun Uuid.toHexString(): String

    public fun Uuid.toByteArray(): ByteArray

    // Clock.System.now()
    public fun Clock.System.now(): Instant

    // Random.Default, like Random.nextInt(until)
    public fun Random.Default.nextInt(): Int

    public fun Random.Default.nextInt(value: Int): Int

    public fun Random.Default.nextInt(from: Int, until: Int): Int

    public fun Random.Default.nextLong(): Long

    public fun Random.Default.nextLong(value: Long): Long

    public fun Random.Default.nextLong(from: Long, until: Long): Long

    public fun Random.Default.nextDouble(): Double

    public fun Random.Default.nextDouble(value: Double): Double

    public fun Random.Default.nextDouble(from: Double, until: Double): Double

    public fun Random.Default.nextBoolean(): Boolean

    public fun Random.Default.nextBytes(value: Int): ByteArray

    // Base64.Default
    public fun Base64.Default.encode(value: ByteArray): String

    public fun Base64.Default.decode(value: String): ByteArray

    // Int
    public val Int.absoluteValue: Int

    public val Int.sign: Int

    // Long
    public val Long.absoluteValue: Long

    public val Long.sign: Int

    // Float
    public val Float.absoluteValue: Float

    public val Float.sign: Float

    // Double
    public val Double.absoluteValue: Double

    public val Double.sign: Double

    // String
    public val String.lastIndex: Int

    // Duration
    public val Duration.absoluteValue: Duration

    public val Duration.inWholeNanoseconds: Long

    public val Duration.inWholeMicroseconds: Long

    public val Duration.inWholeMilliseconds: Long

    public val Duration.inWholeSeconds: Long

    public val Duration.inWholeMinutes: Long

    public val Duration.inWholeHours: Long

    public val Duration.inWholeDays: Long

    // Instant
    public val Instant.epochSeconds: Long

    public val Instant.nanosecondsOfSecond: Int

    public val Instant.isDistantPast: Boolean

    public val Instant.isDistantFuture: Boolean

    // Created like in Kotlin: 5.seconds.
    public val Int.nanoseconds: Duration

    public val Int.microseconds: Duration

    public val Int.milliseconds: Duration

    public val Int.seconds: Duration

    public val Int.minutes: Duration

    public val Int.hours: Duration

    public val Int.days: Duration

    public val Long.nanoseconds: Duration

    public val Long.microseconds: Duration

    public val Long.milliseconds: Duration

    public val Long.seconds: Duration

    public val Long.minutes: Duration

    public val Long.hours: Duration

    public val Long.days: Duration

    public val Double.nanoseconds: Duration

    public val Double.microseconds: Duration

    public val Double.milliseconds: Duration

    public val Double.seconds: Duration

    public val Double.minutes: Duration

    public val Double.hours: Duration

    public val Double.days: Duration

    public fun Duration.Companion.parse(value: String): Duration

    public fun Duration.Companion.parseIsoString(value: String): Duration

    public fun Instant.Companion.fromEpochSeconds(
        epochSeconds: Long,
        nanosecondAdjustment: Int
    ): Instant

    public fun Instant.Companion.fromEpochMilliseconds(value: Long): Instant

    public fun Instant.Companion.parse(value: String): Instant

    public fun Uuid.Companion.parse(value: String): Uuid

    public fun Uuid.Companion.fromLongs(mostSignificantBits: Long, leastSignificantBits: Long): Uuid

    public fun Uuid.Companion.random(): Uuid

    public fun Uuid.Companion.parseHex(value: String): Uuid

    public fun Uuid.Companion.fromByteArray(value: ByteArray): Uuid

    // Preconditions, throwing with Kotlin's messages.
    @Inline
    public fun require(value: Boolean)

    @Inline
    public fun require(value: Boolean, lazyMessage: () -> String)

    @Inline
    public fun check(value: Boolean)

    @Inline
    public fun check(value: Boolean, lazyMessage: () -> String)

    @Inline
    public fun <T> requireNotNull(value: T?): T

    @Inline
    public fun <T> requireNotNull(value: T?, lazyMessage: () -> String): T

    @Inline
    public fun <T> checkNotNull(value: T?): T

    @Inline
    public fun <T> checkNotNull(value: T?, lazyMessage: () -> String): T

    // Loops
    @Inline
    public fun repeat(value: Int, action: (Int) -> Unit)

    // String
    @Inline
    public fun String.any(predicate: (Char) -> Boolean): Boolean

    @Inline
    public fun String.all(predicate: (Char) -> Boolean): Boolean

    @Inline
    public fun String.none(predicate: (Char) -> Boolean): Boolean

    @Inline
    public fun String.count(predicate: (Char) -> Boolean): Int

    @Inline
    public fun String.indexOfFirst(predicate: (Char) -> Boolean): Int

    @Inline
    public fun String.indexOfLast(predicate: (Char) -> Boolean): Int

    @Inline
    public fun String.filter(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.filterNot(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.takeWhile(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.dropWhile(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.forEach(action: (Char) -> Unit)

    @Inline
    public fun String.forEachIndexed(action: (Int, Char) -> Unit)
}